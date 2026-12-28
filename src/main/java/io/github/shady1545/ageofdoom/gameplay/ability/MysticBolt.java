package io.github.shady1545.ageofdoom.gameplay.ability;

import static io.github.shady1545.ageofdoom.gameplay.DoomBalance.*;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.combat.DoomDamage;
import io.github.shady1545.ageofdoom.gameplay.combat.Targeting;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import io.github.shady1545.ageofdoom.gameplay.event.DoomVisualListener.BoltEnd;
import io.github.shady1545.ageofdoom.gameplay.event.DoomVisualListener.BoltFlight;
import io.github.shady1545.ageofdoom.gameplay.event.DoomVisualListener.Visual;
import io.github.shady1545.ageofdoom.gameplay.event.DoomVisuals;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 1. Hold to charge a green and black orb, let go to throw it. The server owns path, collision and damage. */
public final class MysticBolt implements Ability {
    private record Charge(long id, long startTick) {
        float amount(long now) {
            return Math.clamp((float) (now - this.startTick) / BOLT_FULL_CHARGE, 0.0f, 1.0f);
        }
    }

    private static final class Bolt {
        final ServerPlayer owner;
        final BoltFlight flight;
        final float damage;
        Vec3 pos;
        int age;

        Bolt(ServerPlayer owner, BoltFlight flight, float damage) {
            this.owner = owner;
            this.flight = flight;
            this.damage = damage;
            this.pos = flight.origin();
        }
    }

    private final Map<UUID, Charge> charges = new HashMap<>();
    private final List<Bolt> bolts = new ArrayList<>();

    @Override
    public String id() {
        return DoomIds.MYSTIC_BOLT;
    }

    @Override
    public void start(ServerPlayer doom) {
        Charge c = new Charge(UseIds.next(), doom.level().getGameTime());
        this.charges.put(doom.getUUID(), c);
        CoreBridge.animate(doom, this.id(), "bolt_charge", true);
        CoreBridge.sfx(doom.level(), "bolt_charge", doom.position(), 0.7f, 1.0f);
        DoomVisuals.send(l -> l.boltChargeStarted(c.id(), doom, BOLT_FULL_CHARGE));
    }

    @Override
    public void finish(ServerPlayer doom) {
        Charge c = this.charges.remove(doom.getUUID());
        if (c == null) {
            return;
        }
        ServerLevel level = doom.level();
        long now = level.getGameTime();
        float charge = c.amount(now);
        CoreBridge.animate(doom, this.id(), "bolt_throw", false);
        CoreBridge.cooldown(doom, this.id(), BOLT_COOLDOWN);
        DoomVisuals.send(l -> l.boltChargeEnded(c.id(), doom, charge, null));

        Vec3 eye = doom.getEyePosition();
        Vec3 hand = CoreBridge.mainHand(doom);
        // The hand may be inside a wall Doom leans against. Then the orb leaves from the eyes.
        Vec3 origin = Targeting.clear(level, eye, hand, doom) ? hand : eye;
        Vec3 goal = eye.add(doom.getLookAngle().scale(BOLT_SPEED * BOLT_LIFE));
        LivingEntity seen = Targeting.aimed(doom, 48.0, this.id());
        BlockHitResult wall = Targeting.aimedBlock(doom, BOLT_SPEED * BOLT_LIFE);
        if (seen != null && seen.getBoundingBox().inflate(0.3).clip(eye, goal).isPresent()) {
            goal = seen.getBoundingBox().inflate(0.3).clip(eye, goal).get();
        } else if (wall.getType() != HitResult.Type.MISS) {
            goal = wall.getLocation();
        }
        Vec3 way = goal.subtract(origin);
        if (way.lengthSqr() < 1.0 || way.normalize().dot(doom.getLookAngle()) < 0.5) {
            way = doom.getLookAngle();
        }
        BoltFlight flight = new BoltFlight(c.id(), doom.getUUID(), level, origin, way.normalize().scale(BOLT_SPEED), charge,
                lerp(BOLT_RADIUS_MIN, BOLT_RADIUS_MAX, charge), now, BOLT_LIFE);
        this.bolts.add(new Bolt(doom, flight, (float) lerp(BOLT_DAMAGE_MIN, BOLT_DAMAGE_MAX, charge)));
        CoreBridge.fx(doom, "bolt_muzzle", origin, null, 0.7f + 0.6f * charge);
        CoreBridge.sfx(level, "bolt_throw", origin, 1.0f, 1.15f - 0.3f * charge);
        DoomVisuals.send(l -> l.boltLaunched(flight));
    }

    @Override
    public void tick(MinecraftServer server) {
        boolean packOrb = !DoomVisuals.drawnElsewhere(Visual.BOLT_ORB);
        for (Map.Entry<UUID, Charge> e : this.charges.entrySet()) {
            ServerPlayer doom = server.getPlayerList().getPlayer(e.getKey());
            if (doom == null) {
                continue;
            }
            long age = doom.level().getGameTime() - e.getValue().startTick();
            float amount = e.getValue().amount(doom.level().getGameTime());
            if (packOrb && age % 2 == 0) {
                CoreBridge.fx(doom, "bolt_hand", doom.position(), null, 0.4f + 0.9f * amount);
            }
            if (age == BOLT_FULL_CHARGE) {
                CoreBridge.fx(doom, "bolt_full", doom.position(), null, 1.0f);
                CoreBridge.sfx(doom.level(), "bolt_full", doom.position(), 0.8f, 1.0f);
            }
        }
        for (Bolt b : List.copyOf(this.bolts)) {
            if (this.bolts.contains(b)) {
                this.advance(b, packOrb);
            }
        }
    }

    private void advance(Bolt b, boolean packOrb) {
        ServerLevel level = b.flight.level();
        Vec3 from = b.pos;
        Vec3 to = from.add(b.flight.velocity());
        if (!level.isLoaded(BlockPos.containing(to))) {
            this.end(b, BoltEnd.EXPIRED, from);
            return;
        }
        BlockHitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, b.owner));
        Vec3 reach = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        double radius = b.flight.radius();
        LivingEntity struck = null;
        Vec3 at = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, reach).inflate(radius + 0.5),
                e -> CoreBridge.hostile(b.owner, e, this.id()))) {
            AABB box = e.getBoundingBox().inflate(radius);
            Vec3 hit = box.contains(from) ? from : box.clip(from, reach).orElse(null);
            // A thick orb must not strike someone standing behind the corner it passes.
            if (hit == null || hit.distanceToSqr(from) >= best || !Targeting.sees(level, hit, e, b.owner)) {
                continue;
            }
            best = hit.distanceToSqr(from);
            struck = e;
            at = hit;
        }
        if (struck != null) {
            Vec3 point = at;
            this.end(b, BoltEnd.TARGET, point);
            DoomDamage.plain(b.owner, struck, b.damage, "magic");
            return;
        }
        if (wall.getType() != HitResult.Type.MISS) {
            this.end(b, BoltEnd.BLOCK, wall.getLocation());
            return;
        }
        b.pos = to;
        if (++b.age >= b.flight.lifeTicks()) {
            this.end(b, BoltEnd.EXPIRED, to);
            return;
        }
        if (packOrb) {
            CoreBridge.fx(b.owner, "bolt_orb", to, from, (float) (b.flight.radius() / BOLT_RADIUS_MAX));
        }
    }

    private void end(Bolt b, BoltEnd end, Vec3 at) {
        if (!this.bolts.remove(b)) {
            return;
        }
        if (end == BoltEnd.TARGET || end == BoltEnd.BLOCK) {
            CoreBridge.fx(b.owner, "bolt_hit", at, null, 0.7f + 0.7f * b.flight.charge());
            CoreBridge.sfx(b.flight.level(), "bolt_hit", at, 1.0f, 1.1f - 0.3f * b.flight.charge());
        }
        DoomVisuals.send(l -> l.boltEnded(b.flight, end, at));
    }

    /** Bolts in the air right now, for players who start watching late. */
    public List<BoltFlight> flying(ServerLevel level) {
        return this.bolts.stream().map(b -> b.flight).filter(f -> f.level() == level).toList();
    }

    public boolean charging(UUID player) {
        return this.charges.containsKey(player);
    }

    @Override
    public void cancel(ServerPlayer doom, CancelReason reason) {
        Charge c = this.charges.remove(doom.getUUID());
        if (c != null) {
            CoreBridge.stopAnimation(doom, this.id(), "bolt_charge");
            float charge = c.amount(doom.level().getGameTime());
            DoomVisuals.send(l -> l.boltChargeEnded(c.id(), doom, charge, reason));
        }
        if (reason == CancelReason.INTERRUPTED || reason == CancelReason.FAILED) {
            return; // an orb that already left the hand flies on
        }
        for (Bolt b : List.copyOf(this.bolts)) {
            if (b.owner.getUUID().equals(doom.getUUID())) {
                this.end(b, BoltEnd.CANCELLED, b.pos);
            }
        }
    }

    @Override
    public void clear() {
        this.charges.clear();
        this.bolts.clear();
    }
}
