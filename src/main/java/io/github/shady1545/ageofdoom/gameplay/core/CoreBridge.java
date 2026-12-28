package io.github.shady1545.ageofdoom.gameplay.core;

import com.google.gson.JsonObject;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import mvhc.api.HeroApi;
import mvhc.combat.DamageFlow;
import mvhc.config.ServerPolicy;
import mvhc.core.HeroCombat;
import mvhc.core.anim.ClipPlayback;
import mvhc.core.combat.Combat;
import mvhc.core.gore.HitZones;
import mvhc.logic.Moves;
import mvhc.logic.Session;
import mvhc.net.Net;
import mvhc.runtime.HeroRuntime;
import mvhc.runtime.Live;
import mvhc.runtime.Sockets;
import mvhc.status.Status;
import mvhc.status.Statuses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The only class, together with the mixins, that touches Multiverse Heroes Core classes outside {@code mvhc.api}.
 * They can change with any Core update, so a new Core version is checked here first.
 */
public final class CoreBridge {
    private static final Set<String> PHYSICAL = Set.of("physical", "slash");
    private static final Set<String> ENERGY = Set.of("energy", "electric", "magic");
    private static final int NO_COLOR = -1;

    private static final float FOLLOW_LEAD = 3.0f;

    private CoreBridge() {
    }

    public static boolean isDoom(Entity e) {
        return DoomIds.HERO.equals(HeroApi.heroOf(e));
    }

    // --- targets -----------------------------------------------------------------------------------------------

    /** False for Doom, teammates, own pets, creative and spectating players and players PvP rules protect. */
    public static boolean hostile(ServerPlayer doom, LivingEntity target, String ability) {
        if (!HeroCombat.hostile(doom, target)) {
            return false;
        }
        return !(target instanceof Player) || !ServerPolicy.moveBlockedInPvp(DoomIds.HERO, ability);
    }

    public static Vec3 mainHand(ServerPlayer p) {
        return Sockets.point(p, "main_hand");
    }

    // --- damage ------------------------------------------------------------------------------------------------

    public static String damageType(DamageSource source) {
        return DamageFlow.typeOf(source);
    }

    public static boolean isPhysical(String type) {
        return PHYSICAL.contains(type);
    }

    public static boolean isEnergy(String type) {
        return ENERGY.contains(type);
    }

    /** Core multiplies hits by body zone from where the attacker looks. Area damage must not depend on that. */
    public static <T> T withoutHitZones(LivingEntity target, Supplier<T> hit) {
        return HitZones.exactly(target.getBoundingBox().getCenter(), hit);
    }

    public static boolean hurt(LivingEntity target, DamageSource source, float amount, String type) {
        return DamageFlow.hurt(target, source, amount, type);
    }

    public static boolean dodging(ServerPlayer p) {
        return Combat.dodging(p);
    }

    // --- status ------------------------------------------------------------------------------------------------

    /** Holds the target still for a short time. Refresh it while the hold lasts, so it ends soon after a cancel. */
    public static void hold(LivingEntity target, double seconds, ServerPlayer by) {
        Statuses.apply(target, target instanceof Player ? Status.ROOT : Status.STUN, seconds, 1, by);
    }

    public static void stun(LivingEntity target, double seconds, ServerPlayer by) {
        Statuses.apply(target, Status.STUN, seconds, 1, by);
    }

    public static boolean movesLocked(ServerPlayer p) {
        return Statuses.movesLocked(p);
    }

    public static void onInterrupted(Consumer<ServerPlayer> hook) {
        Statuses.INTERRUPTS.add(hook);
    }

    // --- moves, bars and cooldowns -----------------------------------------------------------------------------

    public static boolean moveActive(ServerPlayer p, String ability) {
        Session s = Live.session(p);
        return s != null && s.active.on(ability);
    }

    /** Ends a toggle or hold move. Core then reports it through {@code HeroApi.onMoveToggled} with this reason. */
    public static void stopMove(ServerPlayer p, String ability, String reason) {
        Session s = Live.peek(p);
        if (s != null) {
            Live.stop(p, s, ability, reason);
        }
    }

    public static double bar(ServerPlayer p, String bar) {
        return HeroApi.bar(p, bar);
    }

    public static void spend(ServerPlayer p, String bar, double amount) {
        Session s = Live.session(p);
        if (s != null) {
            Live.bar(p, s, bar, m -> m.spend(Math.min(amount, m.value()), Live.now(p)));
        }
    }

    /** Gives back the energy cost of an ability that could not happen. */
    public static void refund(ServerPlayer p, String ability) {
        Session s = Live.session(p);
        JsonObject move = Live.ability(DoomIds.HERO, ability);
        Moves.Cost cost = move == null ? null : Moves.cost(move);
        if (s != null && cost != null) {
            Live.bar(p, s, cost.bar(), m -> m.gain(cost.amount()));
        }
    }

    public static void cooldown(ServerPlayer p, String ability, int ticks) {
        HeroRuntime.cooldown(p, ability, ticks);
    }

    public static long cooldownLeft(ServerPlayer p, String ability) {
        return HeroRuntime.cooldownLeft(p, ability);
    }

    // --- show --------------------------------------------------------------------------------------------------

    public static void animate(ServerPlayer p, String ability, String clip, boolean loop) {
        HeroRuntime.cue(p, "anim", DoomIds.PACK + ":" + clip, loop ? 1.0f : 0.0f);
        ClipPlayback.start(p, DoomIds.PACK, clip, ability, 1.0);
    }

    /**
     * Goes on from the clip that is playing. Core blends every new clip up from the rest pose, which would drop the arm
     * for a moment, so the clip starts a few ticks in. The pack's follow-up clips hold their first pose that long.
     */
    public static void follow(ServerPlayer p, String ability, String clip, boolean loop) {
        ClipPlayback.start(p, DoomIds.PACK, clip, ability, 1.0);
        HeroRuntime.cue(p, "anim_at", DoomIds.PACK + ":" + clip, loop ? -FOLLOW_LEAD - 1.0f : FOLLOW_LEAD);
    }

    public static void stopAnimation(ServerPlayer p, String ability, String clip) {
        ClipPlayback.cancelAbility(p.getUUID(), ability, "release", p.level().getGameTime());
        HeroRuntime.cue(p, "anim_stop", DoomIds.PACK + ":" + clip, 0.0f);
    }

    /** Plays a pack effect for everyone near {@code at}. {@code owner} supplies the body anchors. */
    public static void fx(LivingEntity owner, String effect, Vec3 at, Vec3 target, float scale) {
        Net.sendEffect(owner, DoomIds.PACK + ":" + effect, at, target, scale, NO_COLOR);
    }

    public static void sfx(ServerLevel level, String sound, Vec3 at, float volume, float pitch) {
        Net.sendSfx(level, DoomIds.PACK, sound, at.x, at.y, at.z, volume, pitch, -1, false);
    }

    public static void hitstop(ServerPlayer p, int ticks, float strength) {
        HeroRuntime.cueSelf(p, "hitstop", ticks + "," + strength, 0.0f);
    }
}
