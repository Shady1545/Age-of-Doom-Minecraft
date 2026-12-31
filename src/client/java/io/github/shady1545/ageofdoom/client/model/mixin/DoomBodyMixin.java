package io.github.shady1545.ageofdoom.client.model.mixin;

import io.github.shady1545.ageofdoom.client.model.DoomMesh;
import io.github.shady1545.ageofdoom.client.model.DoomMovement;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import mvhc.api.HeroApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class DoomBodyMixin {
    @WrapWithCondition(method = "submit", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"))
    private boolean ageofdoom$body(SubmitNodeCollector out, Model<?> raw, Object state,
            PoseStack pose, RenderType type, int light, int overlay, int color, UvMapping uv, int outline) {
        if (!(state instanceof AvatarRenderState s) || !(raw instanceof PlayerModel model)
                || s.isInvisible || s.isSpectator) return true;
        var level = Minecraft.getInstance().level;
        var player = level == null ? null : level.getEntity(s.id);
        if (player == null || !"ageofdoom:doom_v1".equals(HeroApi.heroOf(player))) return true;
        model.setupAnim(s);
        return !DoomMesh.submit(out, pose, s.distanceToCameraSq > 256 ? 1 : 0, light, overlay, color, s, DoomMovement.sample(s, player),
            model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg);
    }
}
