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
import io.github.shady1545.ageofdoom.gameplay.event.DoomMoments;
import io.github.shady1545.ageofdoom.gameplay.event.RenderedVisuals;
import io.github.shady1545.ageofdoom.gameplay.net.CancelHoldPayload;
import io.github.shady1545.ageofdoom.lifecycle.DoomLifecycle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mvhc.action.ActionDescriptor;
import mvhc.api.HeroApi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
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

    private DoomGameplay() {
    }

    public static void init() {
        for (Ability a : ABILITIES) {
            BY_ID.put(a.id(), a);
            HeroApi.registerAction(ActionDescriptor.of(DoomIds.action(a.id()), ctx -> use(ctx.player(), a)));
        }
        HeroApi.onMoveToggled(DoomGameplay::toggled);
        CoreBridge.onInterrupted(p -> cancelAll(p, CancelReason.INTERRUPTED));
        DoomLifecycle.register((p, reason) -> cancelAll(p, switch (reason) {
            case UNEQUIPPED -> CancelReason.SUIT_LOST;
            case DEATH -> CancelReason.DEATH;
            case DISCONNECT -> CancelReason.DISCONNECT;
            case LEVEL_CHANGE -> CancelReason.DIMENSION;
        }));
        DoomMoments.register(new RenderedVisuals());
        CancelHoldPayload.register();
        DEFENSE.register();
        SuitHealth.register();
        ServerTickEvents.END_SERVER_TICK.register(DoomGameplay::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ABILITIES.forEach(Ability::clear));
    }

    private static void use(ServerPlayer p, Ability ability) {
        if (p == null || !CoreBridge.isDoom(p) || CoreBridge.movesLocked(p)) {
            return;
        }
        ability.use(p);
    }

    /** Core tells here why a hold or toggle move ended. Only letting go of the key uses the ability. */
    private static void toggled(ServerPlayer p, String hero, String move, boolean on, String reason) {
        Ability ability = DoomIds.HERO.equals(hero) ? BY_ID.get(move) : null;
        if (ability == null) {
            return;
        }
        if (on) {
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
     * Closes everything a player has open. Never launches, throws or strikes. Safe to call more than once.
     * {@link DoomLifecycle} (J8) reports suit loss, death, leaving and world change, Core reports interruptions.
     */
    public static void cancelAll(ServerPlayer p, CancelReason reason) {
        for (Ability a : ABILITIES) {
            a.cancel(p, reason);
        }
    }

    private static void tick(MinecraftServer server) {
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
