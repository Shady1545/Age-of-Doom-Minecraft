package io.github.shady1545.ageofdoom.gameplay.net;

import io.github.shady1545.ageofdoom.AgeOfDoom;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.core.CoreBridge;
import mvhc.api.HeroApi;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * The player opened a screen or switched the power list while holding a key. For Core that looks like letting go, which
 * would throw the orb. The client sends this just before, and the server drops the held move instead.
 */
public record CancelHoldPayload() implements CustomPacketPayload {
    public static final CancelHoldPayload INSTANCE = new CancelHoldPayload();
    public static final CustomPacketPayload.Type<CancelHoldPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(AgeOfDoom.MOD_ID, "cancel_hold"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CancelHoldPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<CancelHoldPayload> type() {
        return TYPE;
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> {
            if (!CoreBridge.isDoom(context.player())) return;
            HeroApi.cancel(context.player(), DoomIds.MYSTIC_BOLT, "cancelled");
            HeroApi.cancel(context.player(), DoomIds.DOOMS_GRASP, "cancelled");
        });
    }
}
