package io.github.shady1545.ageofdoom.gameplay.event;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.visuals.DoomEffect;
import io.github.shady1545.ageofdoom.visuals.DoomVisuals;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Hands the orb in flight, the exile portals and the bound souls to the custom renderer (J7). The pack effects do not
 * draw these three, only what is around them: hand glow, impact, mist and the flight of a soul to its target.
 */
public final class RenderedVisuals implements DoomMomentListener {
    private static final int EXIT_PORTAL_TICKS = 18;
    /** The renderer fades every visual out over its last ticks. The portal must be fully open when it takes someone. */
    private static final int FADE = 5;

    private final Map<Long, UUID> shown = new HashMap<>();

    private void show(long id, ServerPlayer owner, DoomEffect.Kind kind, Vec3 at, Vec3 velocity, double scale, int ticks, int target) {
        this.shown.put(id, DoomVisuals.start(owner, kind, at, velocity, (float) Math.clamp(scale, 0.05, 8.0), ticks, target));
    }

    private void hide(long id) {
        UUID visual = this.shown.remove(id);
        if (visual != null) {
            DoomVisuals.stop(visual);
        }
    }

    private static double portalRadius(LivingEntity target) {
        return Math.max(1.1, target.getBbWidth() * 1.1);
    }

    @Override
    public void boltLaunched(ServerPlayer owner, BoltFlight f) {
        this.show(f.id(), owner, DoomEffect.Kind.BOLT, f.origin(), f.velocity(), f.radius(), f.lifeTicks(), -1);
    }

    @Override
    public void boltEnded(BoltFlight f, BoltEnd end, Vec3 at) {
        this.hide(f.id());
    }

    @Override
    public void portalStarted(long id, ServerPlayer owner, LivingEntity target, Vec3 entry, int windupTicks) {
        this.show(id, owner, DoomEffect.Kind.PORTAL, entry, Vec3.ZERO, portalRadius(target), windupTicks + FADE, -1);
    }

    @Override
    public void portalEnded(long id, ServerPlayer owner, LivingEntity target, Vec3 exit, CancelReason reason) {
        if (exit == null) {
            this.hide(id);
            return;
        }
        this.shown.remove(id); // fades out by itself
        DoomVisuals.start(owner, DoomEffect.Kind.PORTAL, exit, Vec3.ZERO, (float) portalRadius(target), EXIT_PORTAL_TICKS, -1);
    }

    @Override
    public void soulBound(long id, ServerPlayer owner, LivingEntity target, int bindTicks) {
        double scale = Math.clamp(target.getBbHeight() / 1.9, 0.6, 3.0);
        this.show(id, owner, DoomEffect.Kind.SOUL, target.position(), Vec3.ZERO, scale, bindTicks, target.getId());
    }

    @Override
    public void soulEnded(long id, UUID owner, Vec3 at, CancelReason reason) {
        this.hide(id);
    }
}
