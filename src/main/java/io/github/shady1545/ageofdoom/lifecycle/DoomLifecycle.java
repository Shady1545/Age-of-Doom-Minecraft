package io.github.shady1545.ageofdoom.lifecycle;

import io.github.shady1545.ageofdoom.AgeOfDoom;
import java.util.ArrayList;
import java.util.List;
import mvhc.api.HeroApi;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;

/** Server-thread cancellation only. Never dispatch a key release or clear other heroes' effects. */
public final class DoomLifecycle {
    public static final String HERO = "ageofdoom:doom_v1";
    public enum Reason { UNEQUIPPED, DEATH, DISCONNECT, LEVEL_CHANGE }
    @FunctionalInterface public interface Cleanup {
        void cancel(ServerPlayer owner, Reason reason);
    }
    private static final List<Cleanup> listeners = new ArrayList<>();
    private DoomLifecycle() {}

    /** Register at startup. Handlers must only cancel their own active records and be idempotent. */
    public static void register(Cleanup handler) {
        listeners.add(handler);
    }

    private static void cancel(ServerPlayer owner, Reason reason) {
        for (Cleanup listener : listeners) {
            try {
                listener.cancel(owner, reason);
            } catch (RuntimeException e) {
                AgeOfDoom.LOGGER.error("Failed Doom cleanup for {} on {}", owner.getUUID(), reason, e);
            }
        }
    }

    public static void init() {
        HeroApi.onHeroChanged((player, oldId, newId) -> {
            if (HERO.equals(oldId) && !HERO.equals(newId)) cancel(player, Reason.UNEQUIPPED);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) cancel(player, Reason.DEATH);
        });
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(
            (player, from, to) -> cancel(player, Reason.LEVEL_CHANGE));
        ServerPlayConnectionEvents.DISCONNECT.register(
            (handler, server) -> cancel(handler.player, Reason.DISCONNECT));
    }
}
