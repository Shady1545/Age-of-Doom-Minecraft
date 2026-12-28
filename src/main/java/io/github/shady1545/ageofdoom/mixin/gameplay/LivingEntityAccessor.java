package io.github.shady1545.ageofdoom.mixin.gameplay;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Hit immunity after a recent hit. A hit vanilla is about to ignore must not use up a defense. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("damageCooldownTime")
    int ageofdoom$damageCooldownTime();

    @Accessor("lastHurt")
    float ageofdoom$lastHurt();
}
