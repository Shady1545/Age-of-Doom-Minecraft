package io.github.shady1545.ageofdoom.mixin.gameplay;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import mvhc.combat.DamageFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The point in Core's damage flow where type, resistances, PvP scale and body zone are known, but no parry, shield or
 * absorber has been spent yet.
 */
@Mixin(value = DamageFlow.class, remap = false)
public abstract class CoreDamageMixin {
    @WrapOperation(method = "modify", at = @At(value = "INVOKE",
            target = "Lmvhc/runtime/CombatTempo;incoming(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private static float ageofdoom$defend(ServerPlayer victim, DamageSource source, float amount, Operation<Float> core) {
        float left = DoomGameplay.DEFENSE.resolve(victim, source, amount);
        return left > 0.0f ? core.call(victim, source, left) : 0.0f;
    }
}
