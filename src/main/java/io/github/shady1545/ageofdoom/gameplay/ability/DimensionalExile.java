package io.github.shady1545.ageofdoom.gameplay.ability;

import static io.github.shady1545.ageofdoom.gameplay.DoomBalance.*;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.combat.Targeting;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import io.github.shady1545.ageofdoom.gameplay.event.DoomVisualListener.Visual;
import io.github.shady1545.ageofdoom.gameplay.event.DoomVisuals;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** 6. A portal opens under one enemy and leaves him 40 to 60 blocks away in the same dimension, on safe ground. */
public final class DimensionalExile implements Ability {
    private record Portal(long id, LivingEntity target, ServerLevel level, Vec3 entry, Vec3 exit, long closesAt) {
    }

    private final Map<UUID, Portal> portals = new HashMap<>();
    private final Map<UUID, Long> immune = new HashMap<>();

    @Override
    public String id() {
        return DoomIds.DIMENSIONAL_EXILE;
    }

    @Override
    public void use(ServerPlayer doom) {
        LivingEntity target = Targeting.aimed(doom, EXILE_RANGE, this.id());
        ServerLevel level = doom.level();
        long now = level.getGameTime();
        String problem = null;
        Vec3 exit = null;
        if (target == null || this.portals.containsKey(doom.getUUID())) {
            problem = "ageofdoom.message.no_target";
        } else if (!Targeting.canBind(target)) {
            problem = "ageofdoom.message.too_strong";
        } else if (this.immune.getOrDefault(target.getUUID(), 0L) > now || this.taken(target)) {
            problem = "ageofdoom.message.exile_immune";
        } else if ((exit = this.exit(level, doom, target)) == null) {
            problem = "ageofdoom.message.no_safe_place";
        }
        if (problem != null) {
            CoreBridge.refund(doom, this.id());
            DoomGameplay.tell(doom, problem);
            return;
        }
        Vec3 entry = target.position();
        Vec3 out = exit;
        Portal p = new Portal(UseIds.next(), target, level, entry, out, now + EXILE_WINDUP);
        this.portals.put(doom.getUUID(), p);
        CoreBridge.cooldown(doom, this.id(), EXILE_COOLDOWN);
        CoreBridge.animate(doom, this.id(), "exile_tear", false);
        CoreBridge.sfx(level, "exile_open", entry, 1.0f, 1.0f);
        DoomVisuals.send(l -> l.portalStarted(p.id(), doom, target, entry, out, EXILE_WINDUP));
    }

    /** Loaded, safe ground at the wanted distance from Doom, first behind the target as seen from him. */
    private Vec3 exit(ServerLevel level, ServerPlayer doom, LivingEntity target) {
        Vec3 away = target.position().subtract(doom.position()).multiply(1.0, 0.0, 1.0);
        double base = away.lengthSqr() < 1.0E-4 ? Math.toRadians(doom.getYRot() + 90.0) : Math.atan2(away.z, away.x);
        double[] distances = {50.0, 56.0, 44.0};
        for (int k = 0; k < 16; ++k) {
            double angle = base + (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * Math.PI / 8.0;
            for (double distance : distances) {
                double x = doom.getX() + Math.cos(angle) * distance;
                double z = doom.getZ() + Math.sin(angle) * distance;
                BlockPos column = BlockPos.containing(x, doom.getY(), z);
                if (!level.hasChunkAt(column)) {
                    continue;
                }
                // Same height first, so that caves and the Nether work. Then the surface.
                Vec3 spot = Targeting.safeSpot(level, target, new Vec3(x, target.getY(), z), 2, 6);
                if (spot == null) {
                    int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
                    spot = level.dimensionType().hasCeiling() ? null : Targeting.safeSpot(level, target, new Vec3(x, top, z), 2, 3);
                }
                if (spot != null && inRing(spot, doom)) {
                    return spot;
                }
            }
        }
        return null;
    }

    private static boolean inRing(Vec3 spot, ServerPlayer doom) {
        double distance = spot.distanceTo(doom.position());
        return distance >= EXILE_MIN_DISTANCE && distance <= EXILE_MAX_DISTANCE + 20.0
                && spot.multiply(1.0, 0.0, 1.0).distanceTo(doom.position().multiply(1.0, 0.0, 1.0)) <= EXILE_MAX_DISTANCE;
    }

    private boolean taken(LivingEntity target) {
        return this.portals.values().stream().anyMatch(p -> p.target() == target);
    }

    @Override
    public void tick(MinecraftServer server) {
        boolean pack = !DoomVisuals.drawnElsewhere(Visual.PORTAL);
        for (Map.Entry<UUID, Portal> e : List.copyOf(this.portals.entrySet())) {
            ServerPlayer doom = server.getPlayerList().getPlayer(e.getKey());
            if (doom != null && this.portals.get(e.getKey()) == e.getValue()) {
                this.pull(doom, e.getValue(), pack);
            }
        }
        if (!this.immune.isEmpty() && server.getTickCount() % 100 == 0) {
            long now = server.overworld().getGameTime();
            this.immune.values().removeIf(until -> until <= now);
        }
    }

    private void pull(ServerPlayer doom, Portal p, boolean pack) {
        LivingEntity target = p.target();
        long left = p.closesAt() - p.level().getGameTime();
        if (!target.isAlive() || target.isRemoved() || target.level() != p.level()
                || !CoreBridge.hostile(doom, target, this.id())) {
            this.cancel(doom, CancelReason.FAILED);
            return;
        }
        if (left > 0) {
            if (left % 10 == 0 || left == EXILE_WINDUP - 1) {
                CoreBridge.hold(target, 0.75, doom);
            }
            Vec3 back = p.entry().subtract(target.position()).multiply(1.0, 0.0, 1.0).scale(0.4);
            target.setDeltaMovement(back.x, Math.min(0.0, target.getDeltaMovement().y), back.z);
            target.syncVelocity = true;
            if (pack && left % 4 == 0) {
                float grown = 0.4f + 0.6f * (1.0f - (float) left / EXILE_WINDUP);
                CoreBridge.fx(doom, "exile_portal", p.entry().add(0.0, 0.05, 0.0), null, grown * Math.max(1.0f, target.getBbWidth()));
            }
            if (left == EXILE_WINDUP / 2) {
                CoreBridge.animate(doom, this.id(), "exile_press", false);
            }
            return;
        }
        Vec3 exit = p.level().noCollision(target, target.getDimensions(target.getPose()).makeBoundingBox(p.exit()))
                ? p.exit() : this.exit(p.level(), doom, target);
        if (exit == null) {
            CoreBridge.refund(doom, this.id());
            this.cancel(doom, CancelReason.FAILED);
            return;
        }
        this.portals.remove(doom.getUUID());
        CoreBridge.fx(doom, "exile_close", p.entry().add(0.0, 0.05, 0.0), null, Math.max(1.0f, target.getBbWidth()));
        CoreBridge.sfx(p.level(), "exile_close", p.entry(), 1.0f, 1.0f);
        target.ejectPassengers();
        target.stopRiding();
        target.teleportTo(p.level(), exit.x, exit.y, exit.z, Set.of(), target.getYRot(), target.getXRot(), false);
        target.setDeltaMovement(Vec3.ZERO);
        target.resetFallDistance();
        this.immune.put(target.getUUID(), p.level().getServer().overworld().getGameTime() + EXILE_IMMUNITY);
        CoreBridge.fx(target, "exile_exit", exit.add(0.0, 0.05, 0.0), null, Math.max(1.0f, target.getBbWidth()));
        CoreBridge.sfx(p.level(), "exile_close", exit, 0.9f, 1.2f);
        DoomVisuals.send(l -> l.portalEnded(p.id(), doom, exit, null));
    }

    @Override
    public void cancel(ServerPlayer doom, CancelReason reason) {
        Portal p = this.portals.remove(doom.getUUID());
        if (p == null) {
            return;
        }
        CoreBridge.stopAnimation(doom, this.id(), "exile_tear");
        DoomVisuals.send(l -> l.portalEnded(p.id(), doom, p.exit(), reason));
    }

    @Override
    public void clear() {
        this.portals.clear();
        this.immune.clear();
    }
}
