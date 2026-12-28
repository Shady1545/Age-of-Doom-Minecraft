package io.github.shady1545.ageofdoom.gameplay.ability;

import static io.github.shady1545.ageofdoom.gameplay.DoomBalance.*;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.combat.DoomDamage;
import io.github.shady1545.ageofdoom.gameplay.combat.Targeting;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import io.github.shady1545.ageofdoom.gameplay.defense.Defense;
import io.github.shady1545.ageofdoom.gameplay.defense.Hit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * 7. For a short time Doom's palm drinks energy attacks and sends the same amount back to whoever made them. Energy
 * without an attacker is only absorbed. Energy that was already sent back once is absorbed but never returned again.
 */
public final class EnergyCounter implements Ability, Defense {
    private static final class Stance {
        final long until;
        float returned;

        Stance(long until) {
            this.until = until;
        }
    }

    /** Hits of one attacker within a few ticks travel back together, so a fast beam does not become a flood. */
    private static final class Return {
        final ServerPlayer doom;
        final LivingEntity attacker;
        final ServerLevel level;
        final long firesAt;
        long landsAt = -1L;
        float amount;

        Return(ServerPlayer doom, LivingEntity attacker, long firesAt) {
            this.doom = doom;
            this.attacker = attacker;
            this.level = doom.level();
            this.firesAt = firesAt;
        }
    }

    private final Map<UUID, Stance> stances = new HashMap<>();
    private final List<Return> returns = new ArrayList<>();

    @Override
    public String id() {
        return DoomIds.ENERGY_COUNTER;
    }

    @Override
    public void use(ServerPlayer doom) {
        this.stances.put(doom.getUUID(), new Stance(doom.level().getGameTime() + COUNTER_WINDOW));
        CoreBridge.cooldown(doom, this.id(), COUNTER_COOLDOWN);
        CoreBridge.animate(doom, this.id(), "counter_wait", true);
        CoreBridge.fx(doom, "counter_ready", CoreBridge.mainHand(doom), null, 1.0f);
        CoreBridge.sfx(doom.level(), "counter_ready", doom.position(), 0.8f, 1.0f);
    }

    public boolean open(ServerPlayer doom) {
        Stance s = this.stances.get(doom.getUUID());
        return s != null && doom.level().getGameTime() <= s.until;
    }

    @Override
    public boolean accepts(ServerPlayer doom, Hit hit) {
        return this.open(doom) && CoreBridge.isEnergy(hit.type());
    }

    @Override
    public float take(ServerPlayer doom, Hit hit) {
        Stance stance = this.stances.get(doom.getUUID());
        Vec3 palm = CoreBridge.mainHand(doom);
        Vec3 origin = hit.origin();
        CoreBridge.animate(doom, this.id(), "counter_absorb", false);
        CoreBridge.fx(doom, "counter_absorb", palm, origin, 1.0f);
        CoreBridge.sfx(doom.level(), "counter_absorb", palm, 1.0f, 1.0f);
        if (hit.source().getEntity() instanceof LivingEntity attacker && attacker != doom && !DoomDamage.isReflecting()) {
            float amount = Math.min(hit.amount(), COUNTER_MAX_PER_USE - stance.returned);
            if (amount > 0.0f) {
                stance.returned += amount;
                this.queue(doom, attacker).amount += amount;
            }
        }
        return 0.0f;
    }

    private Return queue(ServerPlayer doom, LivingEntity attacker) {
        for (Return r : this.returns) {
            if (r.doom == doom && r.attacker == attacker && r.landsAt < 0L) {
                return r;
            }
        }
        Return r = new Return(doom, attacker, doom.level().getGameTime() + COUNTER_MERGE);
        this.returns.add(r);
        return r;
    }

    @Override
    public void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Stance> e : List.copyOf(this.stances.entrySet())) {
            ServerPlayer doom = server.getPlayerList().getPlayer(e.getKey());
            if (doom == null) {
                continue;
            }
            long left = e.getValue().until - doom.level().getGameTime();
            if (left < 0) {
                this.stances.remove(e.getKey());
                CoreBridge.stopAnimation(doom, this.id(), "counter_wait");
            } else if (left % 5 == 0) {
                CoreBridge.fx(doom, "counter_palm", CoreBridge.mainHand(doom), null, 1.0f);
            }
        }
        for (Return r : List.copyOf(this.returns)) {
            if (this.returns.contains(r)) {
                this.send(r);
            }
        }
    }

    private void send(Return r) {
        long now = r.level.getGameTime();
        if (now < r.firesAt) {
            return;
        }
        boolean lost = !r.attacker.isAlive() || r.attacker.isRemoved() || r.attacker.level() != r.level
                || !CoreBridge.hostile(r.doom, r.attacker, this.id());
        if (lost) {
            this.returns.remove(r);
            return;
        }
        Vec3 palm = CoreBridge.mainHand(r.doom);
        Vec3 goal = Targeting.center(r.attacker);
        if (r.landsAt < 0L) {
            r.landsAt = now + Math.max(1L, Math.round(palm.distanceTo(goal) / COUNTER_RETURN_SPEED));
            CoreBridge.animate(r.doom, this.id(), "counter_return", false);
            CoreBridge.fx(r.doom, "counter_beam", palm, goal, 1.0f);
            CoreBridge.sfx(r.level, "counter_return", palm, 1.0f, 1.0f);
        }
        if (now >= r.landsAt) {
            this.returns.remove(r);
            CoreBridge.fx(r.doom, "counter_hit", goal, null, 1.0f);
            DoomDamage.reflected(r.doom, r.attacker, r.amount);
        }
    }

    @Override
    public void cancel(ServerPlayer doom, CancelReason reason) {
        if (this.stances.remove(doom.getUUID()) != null) {
            CoreBridge.stopAnimation(doom, this.id(), "counter_wait");
        }
        this.returns.removeIf(r -> r.doom.getUUID().equals(doom.getUUID()));
    }

    @Override
    public void clear() {
        this.stances.clear();
        this.returns.clear();
    }
}
