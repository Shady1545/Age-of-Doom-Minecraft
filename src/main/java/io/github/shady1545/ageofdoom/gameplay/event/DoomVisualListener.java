package io.github.shady1545.ageofdoom.gameplay.event;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Server side moments that custom rendering (J7) and the HD model need. Every use has its own id, so a late end of an
 * old use never closes a new one. A start is always followed by exactly one end or cancel with the same id.
 */
public interface DoomVisualListener {
    /** What a listener draws itself. The matching pack effects are then not sent, so nothing is drawn twice. */
    enum Visual {
        /** Orb in the hand and in flight. Hand flash and impact effects stay with the pack. */
        BOLT_ORB,
        /** Surface and depth of the exile portals. */
        PORTAL,
        /** The souls themselves, from Doom to the target and around it. */
        SOULS
    }

    record BoltFlight(long id, UUID owner, ServerLevel level, Vec3 origin, Vec3 velocity, float charge, double radius,
                      long startTick, int lifeTicks) {
        public Vec3 at(long gameTime, float partial) {
            return this.origin.add(this.velocity.scale(Math.max(0.0, gameTime - this.startTick + partial)));
        }
    }

    enum BoltEnd {
        TARGET, BLOCK, EXPIRED, CANCELLED
    }

    default List<Visual> draws() {
        return List.of();
    }

    default void boltChargeStarted(long id, ServerPlayer owner, int fullChargeTicks) {
    }

    /** The hold ended. {@code reason} is null when the bolt was fired, and {@link #boltLaunched} follows at once. */
    default void boltChargeEnded(long id, ServerPlayer owner, float charge, CancelReason reason) {
    }

    default void boltLaunched(BoltFlight flight) {
    }

    default void boltEnded(BoltFlight flight, BoltEnd end, Vec3 at) {
    }

    /** Doom fades out in black mist, is gone for a moment and appears at {@code to}. */
    default void teleportStarted(long id, ServerPlayer owner, Vec3 from, Vec3 to, int vanishTicks) {
    }

    /** {@code reason} is null when Doom arrived. Otherwise he stays where he is and must be visible again. */
    default void teleportEnded(long id, ServerPlayer owner, CancelReason reason) {
    }

    /** {@code exit} may still move slightly if the place gets blocked. {@link #portalEnded} has the final point. */
    default void portalStarted(long id, ServerPlayer owner, LivingEntity target, Vec3 entry, Vec3 exit, int windupTicks) {
    }

    default void portalEnded(long id, ServerPlayer owner, Vec3 exit, CancelReason reason) {
    }

    default void soulStarted(long id, ServerPlayer owner, LivingEntity target, Vec3 from, int travelTicks, int bindTicks) {
    }

    default void soulBound(long id, ServerPlayer owner, LivingEntity target) {
    }

    /** {@code reason} is null when the soul finished its time. */
    default void soulEnded(long id, UUID owner, Vec3 at, CancelReason reason) {
    }
}
