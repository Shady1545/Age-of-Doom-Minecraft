package io.github.shady1545.ageofdoom.client.model;

import io.github.shady1545.ageofdoom.AgeOfDoom;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import mvhc.client.ClientAnim;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;

/** Playback only. FK samples come from the CC0 Quaternius Standard clips. */
public final class DoomMovement {
    private static final int STRIDE = 13;
    private static final float[][] CLIPS = load();

    private static float[][] load() {
        try (var raw = DoomMovement.class.getResourceAsStream("/assets/ageofdoom/doom_rg.clips")) {
            if (raw == null) throw new IOException("Missing movement data");
            var in = new DataInputStream(new BufferedInputStream(raw));
            if (in.readInt() != 0x52473031) throw new IOException("Unknown movement format");
            float[][] result = new float[3][];
            for (int i = 0; i < result.length; i++) {
                int count = in.readInt();
                if (count < 2 || count > 600) throw new IOException("Invalid clip length");
                float[] clip = result[i] = new float[count * STRIDE];
                for (int j = 0; j < clip.length; j++) {
                    clip[j] = in.readFloat();
                    if (!Float.isFinite(clip[j]) || Math.abs(clip[j]) > Math.PI)
                        throw new IOException("Invalid clip sample");
                }
            }
            if (in.read() != -1) throw new IOException("Trailing movement data");
            return result;
        } catch (IOException e) {
            AgeOfDoom.LOGGER.error("Using standard player movement", e);
            return null;
        }
    }

    private static void mix(float[] pose, float[] clip, double cycles, float weight) {
        double frame = (cycles - Math.floor(cycles)) * (clip.length / STRIDE);
        int a = (int) frame * STRIDE;
        int b = (a + STRIDE) % clip.length;
        float t = (float) (frame - Math.floor(frame));
        for (int i = 0; i < STRIDE; i++) {
            float value = clip[a+i] + t * (clip[b+i] - clip[a+i]);
            pose[i] += weight * (value - pose[i]);
        }
    }

    public static float[] sample(AvatarRenderState s, Entity player) {
        if (CLIPS == null || !player.onGround() || !s.hasPose(Pose.STANDING)
                || s.isPassenger || s.isVisuallySwimming || s.isFallFlying || s.isInWater
                || s.isAutoSpinAttack || s.deathTime > 0 || s.isUsingItem || s.swingAnimation > 0
                || !ClientAnim.shot(s.id).isEmpty()) return null;
        float[] pose = new float[STRIDE];
        mix(pose, CLIPS[0], s.ageInTicks * 1.5 / (CLIPS[0].length / STRIDE), 1);
        // Follow the engine's distance clock for both moving clips.
        double phase = s.walkAnimationPos * .6662 / (2 * Math.PI);
        mix(pose, CLIPS[player.isSprinting() ? 2 : 1], phase,
                Math.clamp(s.walkAnimationSpeed / .55f, 0f, 1f));
        if (!s.rightHandItemStack.isEmpty()) pose[0] = Float.NaN;
        if (!s.leftHandItemStack.isEmpty()) pose[3] = Float.NaN;
        return pose;
    }

    private DoomMovement() {}
}
