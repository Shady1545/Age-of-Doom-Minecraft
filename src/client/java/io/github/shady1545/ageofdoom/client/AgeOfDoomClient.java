package io.github.shady1545.ageofdoom.client;

import io.github.shady1545.ageofdoom.AgeOfDoom;
import net.fabricmc.api.ClientModInitializer;

public final class AgeOfDoomClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        io.github.shady1545.ageofdoom.client.render.DoomRenderer.init();
        AgeOfDoom.LOGGER.info("Age of Doom client initialized");
    }
}
