package io.github.shady1545.ageofdoom.gameplay.ability;

import static io.github.shady1545.ageofdoom.gameplay.DoomBalance.*;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.combat.DoomDamage;
import io.github.shady1545.ageofdoom.gameplay.combat.Targeting;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 4. Hold to grip an enemy with magic and lift him, let go to throw him where Doom looks. */
public final class DoomsGrasp implements Ability {
    private static final class Grip {
        final LivingEntity target;
        final ServerLevel level;
        final long until;
        int unseen;

        Grip(LivingEntity target, ServerLevel level, long until) {
            this.target = target;
            this.level = level;
            this.until = until;
        }
    }

    /** A thrown target can hurt itself once on the first wall it meets. */
    private record Thrown(ServerPlayer doom, LivingEntity target, ServerLevel level, long until, Vec3 way) {
    }

    private final Map<UUID, Grip> grips = new HashMap<>();
    private final List<Thrown> thrown = new ArrayList<>();

    @Override
    public String id() {
        return DoomIds.DOOMS_GRASP;
    }

    @Override
    public void start(ServerPlayer doom) {
        LivingEntity target = Targeting.aimed(doom, GRASP_RANGE, this.id());
        boolean boss = target != null && !Targeting.canBind(target);
        if (target == null || boss || this.gripped(target)) {
            CoreBridge.refund(doom, this.id());
            DoomGameplay.tell(doom, boss ? "ageofdoom.message.too_strong" : "ageofdoom.message.no_target");
            CoreBridge.stopMove(doom, this.id(), "no_target");
            return;
        }
        ServerLevel level = doom.level();
        target.stopRiding();
        this.grips.put(doom.getUUID(), new Grip(target, level, level.getGameTime() + GRASP_MAX_HOLD));
        CoreBridge.animate(doom, this.id(), "grasp_reach", false);
        CoreBridge.fx(doom, "grasp_grip", Targeting.center(target), CoreBridge.mainHand(doom), 1.0f);
        CoreBridge.sfx(level, "grasp_grip", target.position(), 1.0f, 1.0f);
    }

    @Override
    public void finish(ServerPlayer doom) {
        Grip g = this.grips.remove(doom.getUUID());
        if (g == null) {
            return;
        }
        CoreBridge.cooldown(doom, this.id(), GRASP_COOLDOWN);
        if (!g.target.isAlive() || g.target.level() != doom.level() || !CoreBridge.hostile(doom, g.target, this.id())) {
            CoreBridge.stopAnimation(doom, this.id(), "grasp_hold");
            return;
        }
        Vec3 way = doom.getLookAngle();
        CoreBridge.animate(doom, this.id(), "grasp_throw", false);
        CoreBridge.fx(doom, "grasp_throw", Targeting.center(g.target), null, 1.0f);
        CoreBridge.sfx(g.level, "grasp_throw", g.target.position(), 1.0f, 1.0f);
        DoomDamage.plain(doom, g.target, GRASP_THROW_DAMAGE, "magic");
        // After the damage, because its knockback would replace the throw.
        g.target.setDeltaMovement(way.scale(GRASP_THROW_SPEED).add(0.0, 0.15, 0.0));
        g.target.resetFallDistance();
        g.target.syncVelocity = true;
        g.target.needsSync = true;
        this.thrown.add(new Thrown(doom, g.target, g.level, g.level.getGameTime() + 25, way));
    }

    @Override
    public void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Grip> e : List.copyOf(this.grips.entrySet())) {
            ServerPlayer doom = server.getPlayerList().getPlayer(e.getKey());
            if (doom != null) {
                this.carry(doom, e.getValue());
            }
        }
        for (Thrown t : List.copyOf(this.thrown)) {
            this.fly(t);
        }
    }

    private void carry(ServerPlayer doom, Grip g) {
        LivingEntity target = g.target;
        long now = g.level.getGameTime();
        boolean gone = !target.isAlive() || target.isRemoved() || target.level() != g.level
                || !CoreBridge.hostile(doom, target, this.id())
                || target.distanceTo(doom) > GRASP_BREAK_RANGE;
        g.unseen = gone || Targeting.sees(g.level, doom.getEyePosition(), target, doom) ? 0 : g.unseen + 1;
        if (gone || g.unseen > GRASP_LOST_SIGHT || now >= g.until) {
            this.drop(doom, CancelReason.FAILED);
            CoreBridge.stopMove(doom, this.id(), "ended");
            return;
        }
        if (now % 10 == 0) {
            CoreBridge.stun(target, 0.75, doom);
        }
        if (now == g.until - GRASP_MAX_HOLD + 7) {
            CoreBridge.animate(doom, this.id(), "grasp_hold", true);
        }
        Vec3 want = this.holdPoint(doom, target);
        Vec3 delta = want.subtract(target.position()).scale(0.3);
        double speed = delta.length();
        target.setDeltaMovement(speed > 1.2 ? delta.scale(1.2 / speed) : delta);
        target.resetFallDistance();
        target.syncVelocity = true;
        target.needsSync = true;
        if (now % 3 == 0) {
            CoreBridge.fx(doom, "grasp_hold", Targeting.center(target), CoreBridge.mainHand(doom), Math.max(0.6f, target.getBbWidth()));
        }
    }

    /** In front of Doom, lifted off his feet level, but never into a ceiling. */
    private Vec3 holdPoint(ServerPlayer doom, LivingEntity target) {
        Vec3 look = doom.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0f, doom.getYRot()) : flat.normalize();
        double distance = GRASP_HOLD_DISTANCE + target.getBbWidth() * 0.5;
        double rise = Math.max(GRASP_LIFT, doom.getEyeHeight() + look.y * distance - target.getBbHeight() * 0.5);
        Vec3 point = doom.position().add(flat.scale(distance)).add(0.0, rise, 0.0);
        for (int k = 0; k < 8 && rise > 0.0; ++k) {
            AABB body = target.getDimensions(target.getPose()).makeBoundingBox(point);
            if (doom.level().noCollision(target, body)) {
                break;
            }
            point = point.add(0.0, -0.35, 0.0);
            rise -= 0.35;
        }
        return point;
    }

    private void fly(Thrown t) {
        boolean over = !t.target().isAlive() || t.target().level() != t.level() || t.level().getGameTime() >= t.until()
                || t.doom().hasDisconnected();
        if (over) {
            this.thrown.remove(t);
            return;
        }
        boolean wall = t.target().horizontalCollision
                || !t.level().noCollision(t.target(), t.target().getBoundingBox().inflate(0.05, 0.0, 0.05).move(t.way().multiply(0.3, 0.0, 0.3)));
        if (wall && t.level().getGameTime() > t.until() - 24) {
            this.thrown.remove(t);
            CoreBridge.fx(t.doom(), "grasp_impact", Targeting.center(t.target()), null, 1.0f);
            CoreBridge.sfx(t.level(), "grasp_impact", t.target().position(), 1.0f, 1.0f);
            if (CoreBridge.hostile(t.doom(), t.target(), this.id())) {
                DoomDamage.plain(t.doom(), t.target(), GRASP_IMPACT_DAMAGE, "physical");
            }
        }
    }

    public LivingEntity held(UUID player) {
        Grip g = this.grips.get(player);
        return g == null ? null : g.target;
    }

    private boolean gripped(LivingEntity target) {
        return this.grips.values().stream().anyMatch(g -> g.target == target);
    }

    /** Lets the target down gently: no throw, no fall damage. */
    private void drop(ServerPlayer doom, CancelReason reason) {
        Grip g = this.grips.remove(doom.getUUID());
        if (g == null) {
            return;
        }
        if (reason != CancelReason.DISCONNECT) {
            CoreBridge.stopAnimation(doom, this.id(), "grasp_hold");
            CoreBridge.stopAnimation(doom, this.id(), "grasp_reach");
        }
        CoreBridge.cooldown(doom, this.id(), GRASP_COOLDOWN);
        if (g.target.isAlive() && !g.target.isRemoved()) {
            g.target.setDeltaMovement(0.0, 0.0, 0.0);
            g.target.resetFallDistance();
            g.target.syncVelocity = true;
            g.target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false, false), doom);
        }
    }

    @Override
    public void cancel(ServerPlayer doom, CancelReason reason) {
        this.drop(doom, reason);
        if (reason != CancelReason.INTERRUPTED && reason != CancelReason.FAILED) {
            this.thrown.removeIf(t -> t.doom().getUUID().equals(doom.getUUID()));
        }
    }

    @Override
    public void clear() {
        this.grips.clear();
        this.thrown.clear();
    }
}
