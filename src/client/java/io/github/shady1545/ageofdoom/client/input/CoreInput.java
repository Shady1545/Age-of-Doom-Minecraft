package io.github.shady1545.ageofdoom.client.input;

import com.google.gson.JsonObject;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import java.util.List;
import mvhc.client.core.PowerPlaylist;
import mvhc.net.Net;
import mvhc.runtime.HeroState;
import mvhc.runtime.Live;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;

/** Client side counterpart of {@code CoreBridge}: the only client class here that uses Core classes. */
final class CoreInput {
    /** Core addresses moves of the current set as 100 + position. */
    private static final int BY_POSITION = 100;

    private CoreInput() {
    }

    /** Sends the same request as Core's own power keys. Does nothing unless the player is Doom. */
    static void press(LocalPlayer player, String ability) {
        if (!CoreBridge.isDoom(player) || !ClientPlayNetworking.canSend(Net.Use.TYPE)) {
            return;
        }
        HeroState state = HeroState.live(player);
        List<JsonObject> moves = state.abilities(state.def());
        for (int k = 0; k < moves.size(); ++k) {
            if (ability.equals(moves.get(k).get("id").getAsString())) {
                ClientPlayNetworking.send(new Net.Use(BY_POSITION + k, true));
                ClientPlayNetworking.send(new Net.Use(BY_POSITION + k, false));
                return;
            }
        }
    }

    static boolean active(LocalPlayer player, String ability) {
        return Live.view(player).on(ability);
    }

    static int activeList() {
        String hero = PowerPlaylist.hero();
        return hero == null ? -1 : PowerPlaylist.activeIndex(hero);
    }
}
