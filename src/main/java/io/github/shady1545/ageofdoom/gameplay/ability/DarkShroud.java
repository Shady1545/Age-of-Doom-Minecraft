package io.github.shady1545.ageofdoom.gameplay.ability;

import static io.github.shady1545.ageofdoom.gameplay.DoomBalance.*;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.combat.Targeting;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 8. A dark mist that stays where Doom cast it. Enemy players inside are blinded by an effect, so turning particles
 * down does not help. Enemy mobs cannot see through it: not into it, not out of it, and inside only at arm's length.
 */
public final class DarkShroud implements Ability {
    private record Mist(long id, ServerPlayer owner, ServerLevel level, Vec3 center, long until) {
        boolean covers(Entity e) {
            return Targeting.center(e).distanceToSqr(this.center) <= SHROUD_RADIUS * SHROUD_RADIUS;
        }
    }

    private final List<Mist> mists = new ArrayList<>();

    @Override
    public String id() {
        return DoomIds.DARK_SHROUD;
    }

    @Override
    public void use(ServerPlayer doom) {
        ServerLevel level = doom.level();
        this.mists.add(new Mist(UseIds.next(), doom, level, doom.position().add(0.0, 1.0, 0.0), level.getGameTime() + SHROUD_DURATION));
        CoreBridge.cooldown(doom, this.id(), SHROUD_COOLDOWN);
        CoreBridge.animate(doom, this.id(), "shroud_sweep", false);
        CoreBridge.fx(doom, "shroud_cast", doom.position(), null, 1.0f);
        CoreBridge.sfx(level, "shroud_cast", doom.position(), 1.0f, 1.0f);
    }

    @Override
    public void tick(MinecraftServer server) {
        for (Mist m : List.copyOf(this.mists)) {
            long left = m.until() - m.level().getGameTime();
            if (left <= 0) {
                this.mists.remove(m);
                continue;
            }
            if (left % 10 != 0) {
                continue;
            }
            // The last puffs are left out, so the mist thins out together with its effect.
            if (left > 20) {
                CoreBridge.fx(m.owner(), "shroud_mist", m.center(), null, 1.0f);
            }
            for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class,
                    new AABB(m.center(), m.center()).inflate(SHROUD_RADIUS + 1.0),
                    e -> m.covers(e) && CoreBridge.hostile(m.owner(), e, this.id()))) {
                if (e instanceof Player) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, SHROUD_BLINDNESS, 0, false, false, true), m.owner());
                } else if (e instanceof Mob mob && Targeting.canBind(mob)) {
                    forget(mob);
                }
            }
        }
    }

    /** A mob in the mist loses a target it can no longer see. It may find it again up close or after being hit. */
    private static void forget(Mob mob) {
        LivingEntity target = mob.getTarget();
        if (target == null || mob.getSensing().hasLineOfSight(target)) {
            return;
        }
        mob.setTarget(null);
        if (mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
        mob.getNavigation().stop();
    }

    /** Asked for every sight check of a mob, so it returns at once while there is no mist. */
    public boolean hides(Mob viewer, Entity seen) {
        if (this.mists.isEmpty()) {
            return false;
        }
        for (Mist m : this.mists) {
            if (m.level() == viewer.level() && viewer.distanceToSqr(seen) > SHROUD_SIGHT * SHROUD_SIGHT
                    && (m.covers(viewer) || m.covers(seen)) && CoreBridge.hostile(m.owner(), viewer, this.id())) {
                return true;
            }
        }
        return false;
    }

    public boolean open(ServerPlayer doom) {
        return this.mists.stream().anyMatch(m -> m.owner().getUUID().equals(doom.getUUID()));
    }

    @Override
    public void cancel(ServerPlayer doom, CancelReason reason) {
        if (reason != CancelReason.INTERRUPTED && reason != CancelReason.FAILED) {
            this.mists.removeIf(m -> m.owner().getUUID().equals(doom.getUUID()));
        }
    }

    @Override
    public void clear() {
        this.mists.clear();
    }
}
