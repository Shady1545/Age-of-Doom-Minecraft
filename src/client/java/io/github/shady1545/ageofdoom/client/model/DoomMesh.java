package io.github.shady1545.ageofdoom.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.shady1545.ageofdoom.AgeOfDoom;
import java.io.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public final class DoomMesh {
    // ModelPart is shared across players. Capture joint angles at submission time.
    private record Joint(float pivot, float depth, float sin, float cosMinusOne, float upperPitch, boolean twist) {
        static final Joint REST = new Joint(0, 0, 0, 0, 0, false);

        static Joint of(int bone, AvatarRenderState s) {
            if (bone == 0 || s == null || s.isPassenger || s.isVisuallySwimming || s.isFallFlying
                    || s.isAutoSpinAttack || s.deathTime > 0) return REST;
            float speed = Math.clamp(s.walkAnimationSpeed, 0f, 1f);
            float phase = s.walkAnimationPos * .6662f;
            float swing = (float) Math.sin(phase);
            float side = bone == 2 || bone == 4 ? 1 : -1;
            // In Minecraft local space positive X rotation sends the shin backward.
            float angle;
            float pivot;
            float depth = 0;
            switch (bone) {
                case 1 -> {
                    angle = .075f * speed * (float) Math.cos(phase);
                    pivot = 0;
                }
                case 2, 3 -> {
                    if (s.isUsingItem || s.swingAnimation > 0 ||
                            !(bone == 2 ? s.rightHandItemStack : s.leftHandItemStack).isEmpty()) return REST;
                    angle = -.12f - .26f * speed * (.5f + .5f * side * (float) Math.cos(phase));
                    pivot = 4.05f;
                    depth = .34f;
                }
                case 4, 5 -> {
                    float lift = Math.max(0, side * swing);
                    angle = .55f * speed * lift * lift + (s.isCrouching ? .24f : 0f);
                    pivot = 5.5f;
                }
                case 6 -> {
                    angle = Math.clamp(.012f * s.capeLean + speed * (.19f + .045f * swing)
                            + .015f * (float) Math.sin(s.ageInTicks * .105f), 0f, .65f);
                    pivot = 1;
                    depth = 3;
                }
                default -> throw new IllegalArgumentException("Doom bone " + bone);
            }
            return angle == 0 ? REST : new Joint(pivot/16, depth/16,
                    (float) Math.sin(angle), (float) Math.cos(angle)-1, bone == 4 || bone == 5 ? -.48f * angle : 0f, bone == 1);
        }
    }

    private record Batch(int bone, boolean steel, Identifier texture, float[] data) {
        // Camera-relative view in the part's local frame. The highlight moves with
        // the head, while the regular entity shader still handles world light.
        private static org.joml.Vector3f viewDirection(PoseStack.Pose pose) {
            var view = pose.pose().getTranslation(new org.joml.Vector3f()).negate();
            pose.normal().transformTranspose(view);
            return view.lengthSquared() > 1e-6f ? view.normalize() : view.set(0, 0, -1);
        }

        private static int shade(int color, float nx, float ny, float nz, org.joml.Vector3f view) {
            float facing = Math.clamp(nx * view.x + ny * view.y + nz * view.z, 0f, 1f);
            float edge = 1 - facing;
            float reflection = 2 * facing * (ny + .22f * nx) - (view.y + .22f * view.x);
            float stripe = reflection + .28f;
            float gloss = 1f / (1f + 27f * stripe * stripe);
            float level = Math.clamp(.69f - .14f * ny + .31f * gloss + .21f * edge * edge, .38f, 1f);
            int r = (int) (((color >>> 16) & 255) * level);
            int g = (int) (((color >>> 8) & 255) * level);
            int b = (int) ((color & 255) * level);
            return (color & 0xff000000) | (r << 16) | (g << 8) | b;
        }
        void render(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int color, Joint joint) {
            var view = steel ? viewDirection(pose) : null;
            for (int i = 0; i < data.length; i += 27) {
                for (int k = 0; k < 3; k++) {
                    int v = i + 9*k;
                    float x = data[v], y = data[v+1], z = data[v+2];
                    float nx = data[v+5], ny = data[v+6], nz = data[v+7];
                    float weight = data[v+8];
                    if (joint != Joint.REST && weight > 0) {
                        // Blend the parent and child transforms at the shared cutting rings.
                        float a = weight * joint.cosMinusOne, b = weight * joint.sin;
                        if (joint.twist) {
                            float dx = a*x + b*z, dnx = a*nx + b*nz;
                            z += a*z - b*x;
                            nz += a*nz - b*nx;
                            x += dx;
                            nx += dnx;
                        } else {
                            float dy = y-joint.pivot, dz = z-joint.depth;
                            y += a*dy - b*dz;
                            z += b*dy + a*dz;
                            float dny = a*ny - b*nz;
                            nz += b*ny + a*nz;
                            ny += dny;
                        }
                        if (weight < 1) {
                            float inv = org.joml.Math.invsqrt(nx*nx + ny*ny + nz*nz);
                            nx *= inv;
                            ny *= inv;
                            nz *= inv;
                        }
                    }
                    int tint = steel ? shade(color, nx, ny, nz, view) : color;
                    // Entity shaders expect quads, so duplicate the last triangle corner.
                    for (int copy = 0; copy < (k == 2 ? 2 : 1); copy++) {
                        out.addVertex(pose, x, y, z).setColor(tint)
                            .setUv(data[v+3], data[v+4]).setOverlay(overlay).setLight(light)
                            .setNormal(pose, nx, ny, nz);
                    }
                }
            }
        }
    }

    private static final Batch[][] LEVELS = {read(0), read(1)};

    private static Batch[] read(int level) {
        String path = "/assets/ageofdoom/doom_" + level + ".mesh.gz";
        try (var raw = DoomMesh.class.getResourceAsStream(path)) {
            if (raw == null) throw new IOException(path);
            try (var in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw)))) {
                if (in.readInt() != 0x414f4432) throw new IOException("Unsupported mesh");
                int count = in.readInt();
                if (count < 1 || count > 32) throw new IOException("Invalid batches");
                Batch[] batches = new Batch[count];
                for (int i = 0; i < count; i++) {
                    int bone = in.readUnsignedByte(), tex = in.readUnsignedByte(), size = in.readInt();
                    if (bone > 6 || tex > 3 || size < 3 || size > 150000 || size % 3 != 0)
                        throw new IOException("Invalid mesh group");
                    float[] data = new float[size * 9];
                    for (int n = 0; n < data.length; n++) data[n] = in.readFloat();
                    batches[i] = new Batch(bone, tex == 1, Identifier.fromNamespaceAndPath("ageofdoom",
                        "textures/entity/doom_" + tex + ".png"), data);
                }
                if (in.read() != -1) throw new IOException("Trailing mesh data");
                return batches;
            }
        } catch (IOException ex) {
            AgeOfDoom.LOGGER.error("Using standard player model for {}", path, ex);
            return new Batch[0];
        }
    }

    public static boolean submit(SubmitNodeCollector out, PoseStack pose, int lod, int light,
                          int overlay, int color, AvatarRenderState state, ModelPart... parts) {
        if (LEVELS[lod].length == 0) return false;
        for (Batch batch : LEVELS[lod]) {
            ModelPart part = parts[batch.bone == 6 ? 1 : batch.bone];
            if (part == null) continue;
            Joint joint = Joint.of(batch.bone, state);
            pose.pushPose();
            part.translateAndRotate(pose);
            // Split the bend around the vanilla stride so the boot doesn't trail the knee.
            if (joint.upperPitch != 0) pose.rotate(com.mojang.math.Axis.XP, joint.upperPitch);
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(batch.texture),
                (p, buffer) -> batch.render(p, buffer, light, overlay, color, joint));
            pose.popPose();
        }
        return true;
    }
}
