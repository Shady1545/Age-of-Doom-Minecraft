package io.github.shady1545.ageofdoom.gameplay;

import io.github.shady1545.ageofdoom.gameplay.ability.Ability;
import io.github.shady1545.ageofdoom.gameplay.ability.AbsoluteGuard;
import io.github.shady1545.ageofdoom.gameplay.ability.DarkShroud;
import io.github.shady1545.ageofdoom.gameplay.ability.DarkTeleportation;
import io.github.shady1545.ageofdoom.gameplay.ability.DimensionalExile;
import io.github.shady1545.ageofdoom.gameplay.ability.DoomsGrasp;
import io.github.shady1545.ageofdoom.gameplay.ability.EnergyCounter;
import io.github.shady1545.ageofdoom.gameplay.ability.MysticBarrier;
import io.github.shady1545.ageofdoom.gameplay.ability.MysticBlast;
import io.github.shady1545.ageofdoom.gameplay.ability.MysticBolt;
import io.github.shady1545.ageofdoom.gameplay.ability.SoulsOfTheDamned;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import io.github.shady1545.ageofdoom.gameplay.defense.DefenseController;
import io.github.shady1545.ageofdoom.gameplay.net.CancelHoldPayload;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import mvhc.action.ActionDescriptor;
import mvhc.api.HeroApi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Entry point of Doom's gameplay: connects the hero file, Core events and the ten abilities. */
public final class DoomGameplay {
    public static final MysticBolt MYSTIC_BOLT = new MysticBolt();
    public static final DarkTeleportation DARK_TELEPORTATION = new DarkTeleportation();
    public static final MysticBarrier MYSTIC_BARRIER = new MysticBarrier();
    public static final DoomsGrasp DOOMS_GRASP = new DoomsGrasp();
    public static final MysticBlast MYSTIC_BLAST = new MysticBlast();
    public static final DimensionalExile DIMENSIONAL_EXILE = new DimensionalExile();
    public static final EnergyCounter ENERGY_COUNTER = new EnergyCounter();
    public static final DarkShroud DARK_SHROUD = new DarkShroud();
    public static final AbsoluteGuard ABSOLUTE_GUARD = new AbsoluteGuard();
    public static final SoulsOfTheDamned SOULS_OF_THE_DAMNED = new SoulsOfTheDamned();

    public static final DefenseController DEFENSE = new DefenseController(ABSOLUTE_GUARD, ENERGY_COUNTER, MYSTIC_BARRIER);

    private static final List<Ability> ABILITIES = List.of(MYSTIC_BOLT, DARK_TELEPORTATION, MYSTIC_BARRIER, DOOMS_GRASP,
            MYSTIC_BLAST, DIMENSIONAL_EXILE, ENERGY_COUNTER, DARK_SHROUD, ABSOLUTE_GUARD, SOULS_OF_THE_DAMNED);
    private static final Map<String, Ability> BY_ID = new LinkedHashMap<>();

    /** Players who used something, with the body and world they used it in. */
    private static final Map<UUID, Seat> SEATS = new HashMap<>();

    private record Seat(ServerPlayer player, ServerLevel level) {
        CancelReason lost() {
            if (this.player.hasDisconnected()) {
                return CancelReason.DISCONNECT;
            }
            if (!this.player.isAlive() || this.player.isRemoved()) {
                return CancelReason.DEATH;
            }
            if (this.player.level() != this.level) {
                return CancelReason.DIMENSION;
            }
            return CoreBridge.isDoom(this.player) ? null : CancelReason.SUIT_LOST;
        }
    }

    private DoomGameplay() {
    }

    public static void init() {
        for (Ability a : ABILITIES) {
            BY_ID.put(a.id(), a);
            HeroApi.registerAction(ActionDescriptor.of(DoomIds.action(a.id()), ctx -> use(ctx.player(), a)));
        }
        HeroApi.onMoveToggled(DoomGameplay::toggled);
        CoreBridge.onInterrupted(p -> cancelAll(p, CancelReason.INTERRUPTED));
        CancelHoldPayload.register();
        DEFENSE.register();
        SuitHealth.register();
        ServerTickEvents.END_SERVER_TICK.register(DoomGameplay::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ABILITIES.forEach(Ability::clear);
            SEATS.clear();
        });
    }

    private static void use(ServerPlayer p, Ability ability) {
        if (p == null || !CoreBridge.isDoom(p) || CoreBridge.movesLocked(p)) {
            return;
        }
        SEATS.put(p.getUUID(), new Seat(p, p.level()));
        ability.use(p);
    }

    /** Core tells here why a hold or toggle move ended. Only letting go of the key uses the ability. */
    private static void toggled(ServerPlayer p, String hero, String move, boolean on, String reason) {
        Ability ability = DoomIds.HERO.equals(hero) ? BY_ID.get(move) : null;
        if (ability == null) {
            return;
        }
        if (on) {
            SEATS.put(p.getUUID(), new Seat(p, p.level()));
            ability.start(p);
            return;
        }
        switch (reason) {
            case "release", "toggle" -> ability.finish(p);
            case "hero" -> ability.cancel(p, CancelReason.SUIT_LOST);
            case "death", "respawn" -> ability.cancel(p, CancelReason.DEATH);
            case "status" -> ability.cancel(p, CancelReason.INTERRUPTED);
            default -> ability.cancel(p, CancelReason.FAILED);
        }
    }

    /**
     * Closes everything a player has open. Never launches, throws or strikes. Safe to call more than once and from
     * any lifecycle event (J8). {@link #tick} also calls it by itself for players who are no longer able to go on.
     */
    public static void cancelAll(ServerPlayer p, CancelReason reason) {
        for (Ability a : ABILITIES) {
            a.cancel(p, reason);
        }
        if (reason != CancelReason.INTERRUPTED && reason != CancelReason.FAILED) {
            SEATS.remove(p.getUUID());
        }
    }

    private static void tick(MinecraftServer server) {
        for (Seat seat : List.copyOf(SEATS.values())) {
            CancelReason lost = seat.lost();
            if (lost != null) {
                cancelAll(seat.player(), lost);
            }
        }
        for (Ability a : ABILITIES) {
            a.tick(server);
        }
        SuitHealth.tick(server);
    }

    /** Short line above the hotbar, translated by the client. */
    public static void tell(ServerPlayer p, String key) {
        p.sendOverlayMessage(Component.translatable(key));
    }
}
