package io.github.shady1545.ageofdoom.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.shady1545.ageofdoom.AgeOfDoom;
import io.github.shady1545.ageofdoom.gameplay.DoomIds;
import io.github.shady1545.ageofdoom.gameplay.net.CancelHoldPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * J9. Energy Counter and Absolute Guard get their own keys, so they work whatever power list is active. The keys only
 * ask Core to use the ability. Suit, energy, cooldown and repeats are checked on the server, exactly as for the list.
 */
public final class DoomKeys {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(AgeOfDoom.MOD_ID, "doom"));
    public static final KeyMapping ENERGY_COUNTER = key(DoomIds.ENERGY_COUNTER, InputConstants.KEY_Z);
    public static final KeyMapping ABSOLUTE_GUARD = key(DoomIds.ABSOLUTE_GUARD, InputConstants.KEY_LALT);

    /** Runs before Core reads its keys at the end of the client tick, so a cancel arrives before the key release. */
    private static final Identifier BEFORE_CORE = Identifier.fromNamespaceAndPath(AgeOfDoom.MOD_ID, "before_core");

    private static int list = -1;

    private DoomKeys() {
    }

    private static KeyMapping key(String ability, int code) {
        return new KeyMapping("key." + AgeOfDoom.MOD_ID + "." + ability, InputConstants.Type.KEYBOARD, code, CATEGORY);
    }

    public static void register() {
        KeyMappingHelper.registerKeyMapping(ENERGY_COUNTER);
        KeyMappingHelper.registerKeyMapping(ABSOLUTE_GUARD);
        ClientTickEvents.END_CLIENT_TICK.addPhaseOrdering(BEFORE_CORE, Event.DEFAULT_PHASE);
        ClientTickEvents.END_CLIENT_TICK.register(BEFORE_CORE, DoomKeys::tick);
    }

    private static void tick(Minecraft mc) {
        boolean free = mc.player != null && mc.gui.screen() == null;
        poll(mc, ENERGY_COUNTER, DoomIds.ENERGY_COUNTER, free);
        poll(mc, ABSOLUTE_GUARD, DoomIds.ABSOLUTE_GUARD, free);
        if (mc.player == null) {
            list = -1;
            return;
        }
        int now = CoreInput.activeList();
        boolean switched = list >= 0 && now != list;
        list = now;
        if ((switched || !free) && (CoreInput.active(mc.player, DoomIds.MYSTIC_BOLT) || CoreInput.active(mc.player, DoomIds.DOOMS_GRASP))
                && ClientPlayNetworking.canSend(CancelHoldPayload.TYPE)) {
            ClientPlayNetworking.send(CancelHoldPayload.INSTANCE);
        }
    }

    private static void poll(Minecraft mc, KeyMapping key, String ability, boolean free) {
        boolean pressed = false;
        while (key.consumeClick()) {
            pressed = true;
        }
        if (pressed && free) {
            CoreInput.press(mc.player, ability);
        }
    }
}
