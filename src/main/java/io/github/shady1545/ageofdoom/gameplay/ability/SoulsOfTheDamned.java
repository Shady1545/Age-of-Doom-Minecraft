package io.github.shady1545.ageofdoom.gameplay.ability;

import static io.github.shady1545.ageofdoom.gameplay.DoomBalance.*;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.combat.DoomDamage;
import io.github.shady1545.ageofdoom.gameplay.combat.Targeting;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import io.github.shady1545.ageofdoom.gameplay.event.DoomVisualListener.Visual;
import io.github.shady1545.ageofdoom.gameplay.event.DoomVisuals;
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

/** 10. Damned souls rise around Doom. Each one flies to its own enemy, holds him and drains him. No real entities. */
public final class SoulsOfTheDamned implements Ability {
    private static final class Soul {
        final long id;
        final ServerPlayer owner;
        final LivingEntity target;
        final ServerLevel level;
        final Vec3 from;
        final long startedAt;
        final long arrivesAt;
        final long leavesAt;
        Vec3 anchor;

        Soul(ServerPlayer owner, LivingEntity target, Vec3 from, int travel) {
            this.id = UseIds.next();
            this.owner = owner;
            this.target = target;
            this.level = owner.level();
            this.from = from;
            this.startedAt = this.level.getGameTime();
            this.arrivesAt = this.startedAt + travel;
            this.leavesAt = this.arrivesAt + SOULS_BIND;
        }
    }

    private final Map<UUID, Long> rituals = new HashMap<>();
    private final List<Soul> souls = new ArrayList<>();

    @Override
    public String id() {
        return DoomIds.SOULS_OF_THE_DAMNED;
    }

    @Override
    public void use(ServerPlayer doom) {
        if (Targeting.around(doom, Targeting.center(doom), SOULS_RADIUS, this.id()).isEmpty()) {
            CoreBridge.refund(doom, this.id());
            DoomGameplay.tell(doom, "ageofdoom.message.no_target");
            return;
        }
        this.rituals.put(doom.getUUID(), doom.level().getGameTime() + SOULS_WINDUP);
        CoreBridge.cooldown(doom, this.id(), SOULS_COOLDOWN);
        CoreBridge.animate(doom, this.id(), "souls_call", false);
        CoreBridge.fx(doom, "souls_call", doom.position(), null, 1.0f);
        CoreBridge.sfx(doom.level(), "souls_call", doom.position(), 1.2f, 1.0f);
    }

    @Override
    public void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Long> e : List.copyOf(this.rituals.entrySet())) {
            ServerPlayer doom = server.getPlayerList().getPlayer(e.getKey());
            if (doom != null && doom.level().getGameTime() >= e.getValue()) {
                this.rituals.remove(e.getKey());
                this.release(doom);
            }
        }
        boolean pack = !DoomVisuals.drawnElsewhere(Visual.SOULS);
        for (Soul s : List.copyOf(this.souls)) {
            if (this.souls.contains(s)) {
                this.haunt(s, pack);
            }
        }
    }

    private void release(ServerPlayer doom) {
        List<LivingEntity> targets = Targeting.around(doom, Targeting.center(doom), SOULS_RADIUS, this.id());
        int count = Math.min(SOULS_MAX_TARGETS, targets.size());
        for (int k = 0; k < count; ++k) {
            LivingEntity target = targets.get(k);
            double angle = Math.PI * 2.0 * k / count;
            Vec3 from = doom.position().add(Math.cos(angle) * 1.4, 0.2, Math.sin(angle) * 1.4);
            int travel = 6 + (int) Math.ceil(from.distanceTo(Targeting.center(target)) / SOULS_SPEED);
            Soul s = new Soul(doom, target, from, travel);
            this.souls.add(s);
            DoomVisuals.send(l -> l.soulStarted(s.id, doom, target, from, travel, SOULS_BIND));
        }
        if (count > 0) {
            CoreBridge.animate(doom, this.id(), "souls_command", true);
        }
    }

    private void haunt(Soul s, boolean pack) {
        long now = s.level.getGameTime();
        if (!s.target.isAlive() || s.target.isRemoved() || s.target.level() != s.level
                || !CoreBridge.hostile(s.owner, s.target, this.id())) {
            this.end(s, CancelReason.FAILED);
            return;
        }
        Vec3 body = Targeting.center(s.target);
        if (now < s.arrivesAt) {
            if (pack) {
                double way = (double) (now - s.startedAt) / (s.arrivesAt - s.startedAt);
                Vec3 at = s.from.lerp(body, way).add(0.0, Math.sin(Math.PI * way) * 1.6, 0.0);
                CoreBridge.fx(s.owner, "soul_flight", at, null, 1.0f);
            }
            return;
        }
        if (now == s.arrivesAt) {
            s.anchor = s.target.position();
            CoreBridge.fx(s.owner, "soul_seize", body, null, Math.max(0.8f, s.target.getBbWidth()));
            CoreBridge.sfx(s.level, "soul_seize", body, 0.8f, 1.0f);
            DoomVisuals.send(l -> l.soulBound(s.id, s.owner, s.target));
        }
        if (now >= s.leavesAt) {
            this.end(s, null);
            return;
        }
        long age = now - s.arrivesAt;
        if (Targeting.canBind(s.target)) {
            if (age % 10 == 0) {
                CoreBridge.hold(s.target, 0.75, s.owner);
            }
            Vec3 back = s.anchor.subtract(s.target.position()).multiply(1.0, 0.0, 1.0);
            // Pull back someone who slips away, but let go of the anchor if something stronger moved him.
            if (back.lengthSqr() > 9.0) {
                s.anchor = s.target.position();
            } else if (back.lengthSqr() > 0.01) {
                s.target.setDeltaMovement(back.x * 0.4, Math.min(0.0, s.target.getDeltaMovement().y), back.z * 0.4);
                s.target.syncVelocity = true;
            }
        }
        if (age > 0 && age % SOULS_DAMAGE_EVERY == 0) {
            DoomDamage.soul(s.owner, s.target, SOULS_DAMAGE);
        }
        if (pack && age % 5 == 0) {
            CoreBridge.fx(s.owner, "soul_hold", body, null, Math.max(0.8f, s.target.getBbWidth()));
        }
    }

    private void end(Soul s, CancelReason reason) {
        if (!this.souls.remove(s)) {
            return;
        }
        Vec3 at = Targeting.center(s.target);
        DoomVisuals.send(l -> l.soulEnded(s.id, s.owner.getUUID(), at, reason));
        if (reason == null) {
            CoreBridge.fx(s.owner, "soul_leave", at, null, 1.0f);
        }
        if (this.souls.stream().noneMatch(o -> o.owner == s.owner) && !s.owner.hasDisconnected()) {
            CoreBridge.stopAnimation(s.owner, this.id(), "souls_command");
            if (reason == null) {
                CoreBridge.animate(s.owner, this.id(), "souls_close", false);
            }
        }
    }

    public long bound(UUID player) {
        return this.souls.stream().filter(s -> s.owner.getUUID().equals(player)).count();
    }

    @Override
    public void cancel(ServerPlayer doom, CancelReason reason) {
        if (this.rituals.remove(doom.getUUID()) != null) {
            CoreBridge.stopAnimation(doom, this.id(), "souls_call");
        }
        if (reason == CancelReason.INTERRUPTED || reason == CancelReason.FAILED) {
            return; // souls that already left keep their prey
        }
        for (Soul s : List.copyOf(this.souls)) {
            if (s.owner.getUUID().equals(doom.getUUID())) {
                this.end(s, reason);
            }
        }
    }

    @Override
    public void clear() {
        this.rituals.clear();
        this.souls.clear();
    }
}
