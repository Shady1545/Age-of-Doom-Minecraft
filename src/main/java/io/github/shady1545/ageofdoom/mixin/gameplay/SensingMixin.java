package io.github.shady1545.ageofdoom.mixin.gameplay;

import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.sensing.Sensing;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dark Shroud: enemy mobs do not see through the mist. */
@Mixin(Sensing.class)
public abstract class SensingMixin {
    @Shadow
    @Final
    private Mob mob;

    @Inject(method = "hasLineOfSight", at = @At("HEAD"), cancellable = true)
    private void ageofdoom$mist(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (DoomGameplay.DARK_SHROUD.hides(this.mob, target)) {
            cir.setReturnValue(false);
        }
    }
}
