package io.github.shady1545.ageofdoom.gameplay.ability;

import static io.github.shady1545.ageofdoom.gameplay.DoomBalance.*;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.combat.DoomDamage;
import io.github.shady1545.ageofdoom.gameplay.combat.Targeting;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** 5. Energy bursts out of Doom in every direction, on the ground and in the air. Walls stop it. */
public final class MysticBlast implements Ability {
    private final Map<UUID, Long> pending = new HashMap<>();

    @Override
    public String id() {
        return DoomIds.MYSTIC_BLAST;
    }

    @Override
    public void use(ServerPlayer doom) {
        this.pending.put(doom.getUUID(), doom.level().getGameTime() + BLAST_WINDUP);
        CoreBridge.cooldown(doom, this.id(), BLAST_COOLDOWN);
        CoreBridge.animate(doom, this.id(), "blast_burst", false);
        CoreBridge.fx(doom, "blast_gather", Targeting.center(doom), null, 1.0f);
        CoreBridge.sfx(doom.level(), "blast_gather", doom.position(), 0.9f, 1.0f);
    }

    @Override
    public void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Long> e : List.copyOf(this.pending.entrySet())) {
            ServerPlayer doom = server.getPlayerList().getPlayer(e.getKey());
            if (doom != null && doom.level().getGameTime() >= e.getValue()) {
                this.pending.remove(e.getKey());
                this.burst(doom);
            }
        }
    }

    private void burst(ServerPlayer doom) {
        Vec3 center = Targeting.center(doom);
        CoreBridge.fx(doom, "blast_burst", center, null, 1.0f);
        CoreBridge.sfx(doom.level(), "blast_burst", center, 1.2f, 1.0f);
        for (LivingEntity target : Targeting.around(doom, center, BLAST_RADIUS, this.id())) {
            double near = Targeting.distanceToBox(center, target.getBoundingBox()) / BLAST_RADIUS;
            boolean struck = DoomDamage.spell(doom, target,
                    (float) lerp(BLAST_DAMAGE_CENTER, BLAST_DAMAGE_EDGE, near), mvhc.api.HitKind.AREA);
            // Someone who blocked the blast is not thrown by it either.
            if (!struck || !target.isAlive() || !Targeting.canBind(target)) {
                continue;
            }
            Vec3 away = Targeting.center(target).subtract(center);
            Vec3 flat = new Vec3(away.x, 0.0, away.z);
            flat = flat.lengthSqr() < 1.0E-4 ? doom.getLookAngle().multiply(1.0, 0.0, 1.0) : flat;
            double force = BLAST_PUSH * (1.0 - 0.5 * Math.min(1.0, near));
            target.push(flat.normalize().scale(force).add(0.0, 0.35, 0.0));
            target.syncVelocity = true;
        }
    }

    @Override
    public void cancel(ServerPlayer doom, CancelReason reason) {
        if (this.pending.remove(doom.getUUID()) != null) {
            CoreBridge.stopAnimation(doom, this.id(), "blast_burst");
        }
    }

    @Override
    public void clear() {
        this.pending.clear();
    }
}
