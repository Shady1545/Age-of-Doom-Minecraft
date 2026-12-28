package io.github.shady1545.ageofdoom.gameplay.event;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Server side moments of Doom's abilities, for drawing, sounds or tests. Every use has its own id, so a late end of an
 * old use never closes a new one. A start is always followed by exactly one end with the same id. A
 * {@link CancelReason} of null means that the ability did what it should.
 */
public interface DoomMomentListener {
    record BoltFlight(long id, UUID owner, ServerLevel level, Vec3 origin, Vec3 velocity, float charge, double radius,
                      int lifeTicks) {
    }

    enum BoltEnd {
        TARGET, BLOCK, EXPIRED, CANCELLED
    }

    default void boltChargeStarted(long id, ServerPlayer owner, int fullChargeTicks) {
    }

    /** When the bolt was fired, {@link #boltLaunched} with the same id follows at once. */
    default void boltChargeEnded(long id, ServerPlayer owner, float charge, CancelReason reason) {
    }

    default void boltLaunched(ServerPlayer owner, BoltFlight flight) {
    }

    default void boltEnded(BoltFlight flight, BoltEnd end, Vec3 at) {
    }

    /** Doom fades out in black mist, is invisible for a moment and appears at {@code to}. */
    default void teleportStarted(long id, ServerPlayer owner, Vec3 from, Vec3 to, int vanishTicks) {
    }

    default void teleportEnded(long id, ServerPlayer owner, CancelReason reason) {
    }

    default void portalStarted(long id, ServerPlayer owner, LivingEntity target, Vec3 entry, int windupTicks) {
    }

    /** {@code exit} is where the target came out, or null if the portal closed without taking it. */
    default void portalEnded(long id, ServerPlayer owner, LivingEntity target, Vec3 exit, CancelReason reason) {
    }

    default void soulStarted(long id, ServerPlayer owner, LivingEntity target, Vec3 from, int travelTicks) {
    }

    default void soulBound(long id, ServerPlayer owner, LivingEntity target, int bindTicks) {
    }

    default void soulEnded(long id, UUID owner, Vec3 at, CancelReason reason) {
    }
}
