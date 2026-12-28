package io.github.shady1545.ageofdoom.client;

import io.github.shady1545.ageofdoom.AgeOfDoom;
import io.github.shady1545.ageofdoom.client.gameplay.DoomFirstPerson;
import io.github.shady1545.ageofdoom.client.input.DoomKeys;
import io.github.shady1545.ageofdoom.client.render.DoomRenderer;
import net.fabricmc.api.ClientModInitializer;

public final class AgeOfDoomClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        DoomRenderer.init();
        DoomKeys.register();
        DoomFirstPerson.register();
        AgeOfDoom.LOGGER.info("Age of Doom client initialized");
    }
}
