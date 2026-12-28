package io.github.shady1545.ageofdoom.mixin.gameplay;

import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import mvhc.core.combat.Combat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Core's general guard runs before everything else. It must not pay for a hit one of Doom's defenses will take. */
@Mixin(value = Combat.class, remap = false)
public abstract class CoreGuardMixin {
    @Inject(method = "intercept", at = @At("HEAD"), cancellable = true)
    private static void ageofdoom$standBack(ServerPlayer p, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (DoomGameplay.DEFENSE.claims(p, source, amount)) {
            cir.setReturnValue(false);
        }
    }
}
