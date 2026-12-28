package io.github.shady1545.ageofdoom.client.gameplay;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.shady1545.ageofdoom.client.model.DoomMesh;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import java.util.function.BiPredicate;
import mvhc.api.HeroApi;
import mvhc.client.ClientAnim;
import mvhc.client.core.body.ClassicHands;
import mvhc.client.core.body.CoreFirstPerson;
import mvhc.client.core.body.TrueFirstPerson;
import mvhc.client.gfx.Draw;
import mvhc.core.disguise.DisguiseState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * Shows Doom's ability clips on his own arms in first person. Core moves the arms, but only for heroes that register
 * here and say when they act. Without a clip the arm rests exactly where the vanilla hand would be.
 */
public final class DoomFirstPerson {
    private DoomFirstPerson() {
    }

    public static void register() {
        CoreFirstPerson.register(new CoreFirstPerson.Hero() {
            @Override
            public boolean active(AbstractClientPlayer player) {
                return isDoom(player) && !DisguiseState.of(player).active();
            }

            @Override
            public void draw(PoseStack poses, Draw draw, int light, AbstractClientPlayer player, TrueFirstPerson.Frame frame) {
                DoomMesh.submit(draw.collector(), poses, 0, light, OverlayTexture.NO_OVERLAY, -1, null, null,
                        shown(frame.model().rightArm), shown(frame.model().leftArm), null, null);
            }
        });
        BiPredicate<AbstractClientPlayer, TrueFirstPerson.Frame> others = ClassicHands.ACTION;
        ClassicHands.ACTION = (player, frame) -> isDoom(player) && acting(player) || others.test(player, frame);
    }

    private static boolean isDoom(AbstractClientPlayer player) {
        return DoomIds.HERO.equals(HeroApi.heroOf(player));
    }

    private static boolean acting(AbstractClientPlayer player) {
        return ClientAnim.shot(player.getId()).startsWith(DoomIds.PACK + ":");
    }

    private static ModelPart shown(ModelPart arm) {
        return arm.visible ? arm : null;
    }
}
