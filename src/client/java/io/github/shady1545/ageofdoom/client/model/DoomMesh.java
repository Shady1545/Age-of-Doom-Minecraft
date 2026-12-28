package io.github.shady1545.ageofdoom.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.shady1545.ageofdoom.AgeOfDoom;
import java.io.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public final class DoomMesh {
    private record Batch(int bone, Identifier texture, float[] data) {
        void render(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int color) {
            // Entity render types expect quads. Repeat the last corner of each triangle.
            for (int i = 0; i < data.length; i += 24) {
                for (int k = 0; k < 4; k++) {
                    int v = i + 8 * Math.min(k, 2);
                    out.addVertex(pose, data[v], data[v+1], data[v+2]).setColor(color)
                        .setUv(data[v+3], data[v+4]).setOverlay(overlay).setLight(light)
                        .setNormal(pose, data[v+5], data[v+6], data[v+7]);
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
                if (in.readInt() != 0x414f4431) throw new IOException("Unsupported mesh");
                int count = in.readInt();
                if (count < 1 || count > 32) throw new IOException("Invalid batches");
                Batch[] batches = new Batch[count];
                for (int i = 0; i < count; i++) {
                    int bone = in.readUnsignedByte(), tex = in.readUnsignedByte(), size = in.readInt();
                    if (bone > 5 || tex > 3 || size < 3 || size > 150000 || size % 3 != 0)
                        throw new IOException("Invalid mesh group");
                    float[] data = new float[size * 8];
                    for (int n = 0; n < data.length; n++) data[n] = in.readFloat();
                    batches[i] = new Batch(bone, Identifier.fromNamespaceAndPath("ageofdoom",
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
                          int overlay, int color, ModelPart... parts) {
        if (LEVELS[lod].length == 0) return false;
        for (Batch batch : LEVELS[lod]) {
            ModelPart part = parts[batch.bone];
            if (part == null) continue;
            pose.pushPose();
            part.translateAndRotate(pose);
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(batch.texture),
                (p, buffer) -> batch.render(p, buffer, light, overlay, color));
            pose.popPose();
        }
        return true;
    }
}
