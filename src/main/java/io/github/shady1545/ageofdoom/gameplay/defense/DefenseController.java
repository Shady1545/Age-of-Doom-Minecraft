package io.github.shady1545.ageofdoom.gameplay.defense;

import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import io.github.shady1545.ageofdoom.mixin.gameplay.LivingEntityAccessor;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * J1. The one decision about every hit on Doom: Absolute Guard, then Energy Counter, then Mystic Barrier.
 *
 * <p>Order inside one damage call:
 * <ol>
 * <li>Core's general guard asks {@link #claims} first and stands back if one of ours will take the hit.</li>
 * <li>Vanilla checks invulnerability, PvP rules and difficulty.</li>
 * <li>Core works out damage type, resistances and body zone, then calls {@link #resolve} right before its own parry,
 * shield and absorb systems. This is the only place where a defense pays.</li>
 * <li>If nothing is left, Fabric's {@code ALLOW_DAMAGE} drops the call, so there is no flinch, knockback or sound.</li>
 * </ol>
 */
public final class DefenseController {
    private final List<Defense> order;
    private DamageSource stopped;
    private LivingEntity stoppedFor;

    public DefenseController(Defense guard, Defense counter, Defense barrier) {
        this.order = List.of(guard, counter, barrier);
    }

    public void register() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            boolean stop = this.stoppedFor == entity && this.stopped == source;
            this.stopped = null;
            this.stoppedFor = null;
            return !stop;
        });
    }

    /** True if one of Doom's defenses will take this hit, so nothing else should spend stamina or timing on it. */
    public boolean claims(ServerPlayer doom, DamageSource source, float amount) {
        return !CoreBridge.dodging(doom) && this.pick(doom, source, amount) != null;
    }

    /** Returns the damage that remains for Core's normal flow. */
    public float resolve(ServerPlayer doom, DamageSource source, float amount) {
        this.stopped = null;
        this.stoppedFor = null;
        Defense chosen = this.pick(doom, source, amount);
        if (chosen == null) {
            return amount;
        }
        float left = Math.max(0.0f, chosen.take(doom, hit(source, amount)));
        if (left <= 0.0f) {
            this.stopped = source;
            this.stoppedFor = doom;
        }
        return left;
    }

    private static Hit hit(DamageSource source, float amount) {
        return new Hit(source, CoreBridge.damageType(source), amount);
    }

    private Defense pick(ServerPlayer doom, DamageSource source, float amount) {
        if (!(amount > 0.0f) || !doom.isAlive() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || harmless(doom, source, amount)) {
            return null;
        }
        Hit hit = null;
        for (Defense d : this.order) {
            hit = hit == null ? hit(source, amount) : hit;
            if (d.accepts(doom, hit)) {
                return CoreBridge.isDoom(doom) ? d : null;
            }
        }
        return null;
    }

    /** Vanilla ignores a weaker hit shortly after a stronger one. Such a hit must not use up a defense. */
    private static boolean harmless(ServerPlayer doom, DamageSource source, float amount) {
        LivingEntityAccessor timing = (LivingEntityAccessor) doom;
        return timing.ageofdoom$damageCooldownTime() > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)
                && amount <= timing.ageofdoom$lastHurt();
    }
}
