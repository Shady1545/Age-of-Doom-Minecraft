package io.github.shady1545.ageofdoom.gameplay;

import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import mvhc.api.HeroApi;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Core raises Doom's maximum health but not his health, so a healthy player would stand there with 20 of 100. This
 * keeps the share of health when the suit goes on or off: 50% stays 50%. Changing the suit therefore never heals.
 */
final class SuitHealth {
    /** Joining players get their saved health back from Core during the first seconds. */
    private static final int JOINING = 60;
    private static final int GIVE_UP = 40;

    private record Pending(float share, float oldMax, int until) {
    }

    private static final Map<UUID, Float> SHARE = new HashMap<>();
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private SuitHealth() {
    }

    static void register() {
        HeroApi.onHeroChanged((p, before, now) -> {
            if (DoomIds.HERO.equals(now) && p.tickCount > JOINING) {
                PENDING.put(p.getUUID(), new Pending(share(p), p.getMaxHealth(), p.tickCount + GIVE_UP));
            } else if (DoomIds.HERO.equals(before)) {
                PENDING.remove(p.getUUID());
                Float share = SHARE.remove(p.getUUID());
                if (share != null && p.isAlive()) {
                    p.setHealth(Math.min(p.getHealth(), Math.max(1.0f, share * p.getMaxHealth())));
                }
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((before, now, alive) -> {
            if (!alive && CoreBridge.isDoom(now)) {
                PENDING.put(now.getUUID(), new Pending(1.0f, now.getMaxHealth(), now.tickCount + GIVE_UP));
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SHARE.clear();
            PENDING.clear();
        });
    }

    private static float share(ServerPlayer p) {
        return p.getHealth() / Math.max(1.0f, p.getMaxHealth());
    }

    static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Pending wait = PENDING.get(p.getUUID());
            if (wait != null && (p.getMaxHealth() > wait.oldMax() + 0.5f || p.tickCount > wait.until() || !p.isAlive())) {
                PENDING.remove(p.getUUID());
                if (p.isAlive() && p.getMaxHealth() > wait.oldMax() + 0.5f) {
                    p.setHealth(Math.max(p.getHealth(), wait.share() * p.getMaxHealth()));
                }
                wait = null;
            }
            if (wait == null && CoreBridge.isDoom(p) && p.isAlive()) {
                SHARE.put(p.getUUID(), share(p));
            }
        }
        SHARE.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        PENDING.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
    }
}
