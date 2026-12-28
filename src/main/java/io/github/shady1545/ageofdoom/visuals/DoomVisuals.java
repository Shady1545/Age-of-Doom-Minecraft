package io.github.shady1545.ageofdoom.visuals;

import io.github.shady1545.ageofdoom.lifecycle.DoomLifecycle;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Server thread only. Gameplay owns collision and calls stop on impact or cancellation. */
public final class DoomVisuals {
    private record Active(UUID owner, ServerLevel level, DoomEffect fx, Set<UUID> viewers) {
        void sync(boolean stopping) {
            long age = level.getGameTime() - fx.start();
            var target = fx.targetId() < 0 ? null : level.getEntity(fx.targetId());
            Vec3 position = target == null ? fx.at(age) : target.position();
            for (ServerPlayer player : level.players()) {
                UUID id = player.getUUID();
                boolean near = !stopping && player.distanceToSqr(position) <= 96 * 96;
                if (near && !viewers.contains(id) && ServerPlayNetworking.canSend(player, DoomEffect.TYPE)) {
                    ServerPlayNetworking.send(player, fx);
                    viewers.add(id);
                } else if (!near && viewers.remove(id) && !player.hasDisconnected()) {
                    ServerPlayNetworking.send(player, fx.stop());
                }
            }
        }
    }
    private static final Map<UUID, Active> ACTIVE = new LinkedHashMap<>();
    private DoomVisuals() {}

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(DoomEffect.TYPE, DoomEffect.CODEC);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
        DoomLifecycle.register((player, reason) -> ACTIVE.values().removeIf(active -> {
            if (active.owner.equals(player.getUUID())) {
                active.sync(true);
                return true;
            }
            if (reason == DoomLifecycle.Reason.DISCONNECT || reason == DoomLifecycle.Reason.LEVEL_CHANGE)
                active.viewers.remove(player.getUUID());
            return false;
        }));
        ServerTickEvents.END_SERVER_TICK.register(server -> ACTIVE.values().removeIf(active -> {
            long age = active.level.getGameTime() - active.fx.start();
            if (age >= active.fx.ticks()) return true;
            if (age % 5 == 0) active.sync(false);
            return false;
        }));
    }

    public static UUID start(ServerPlayer owner, DoomEffect.Kind kind, Vec3 origin, Vec3 velocity,
                             float scale, int ticks, int targetId) {
        if (kind == DoomEffect.Kind.STOP) throw new IllegalArgumentException("Use stop(id)");
        var level = owner.level();
        UUID id = UUID.randomUUID();
        var fx = new DoomEffect(id, kind, level.getGameTime(), ticks, origin, velocity, scale, targetId);
        if (ACTIVE.size() >= 512) stop(ACTIVE.keySet().iterator().next());
        var active = new Active(owner.getUUID(), level, fx, new HashSet<>());
        ACTIVE.put(id, active);
        active.sync(false);
        return id;
    }

    public static void stop(UUID id) {
        Active active = ACTIVE.remove(id);
        if (active != null) active.sync(true);
    }
}
