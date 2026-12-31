package io.github.shady1545.ageofdoom.client.model.mixin;

import io.github.shady1545.ageofdoom.client.model.DoomMesh;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import mvhc.api.HeroApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AvatarRenderer.class)
abstract class DoomHandMixin {
    @WrapWithCondition(method = "renderHand", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModelPart(Lnet/minecraft/client/model/geom/ModelPart;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IILnet/minecraft/client/renderer/texture/UvMapping;)V"))
    private boolean ageofdoom$hand(SubmitNodeCollector out, ModelPart arm, PoseStack pose,
            RenderType type, int light, int overlay, UvMapping uv) {
        var player = Minecraft.getInstance().player;
        if (player == null || !"ageofdoom:doom_v1".equals(HeroApi.heroOf(player))) return true;
        PlayerModel model = (PlayerModel) ((AvatarRenderer<?>)(Object)this).getModel();
        return !DoomMesh.submit(out, pose, 0, light, overlay, -1, null, null, null, null,
            arm == model.rightArm ? arm : null, arm == model.leftArm ? arm : null, null, null);
    }
}
