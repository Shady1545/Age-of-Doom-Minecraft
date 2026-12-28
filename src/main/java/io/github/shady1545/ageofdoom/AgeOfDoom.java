package io.github.shady1545.ageofdoom;

import io.github.shady1545.ageofdoom.gameplay.DoomGameplay;
import io.github.shady1545.ageofdoom.lifecycle.DoomLifecycle;
import io.github.shady1545.ageofdoom.visuals.DoomVisuals;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AgeOfDoom implements ModInitializer {
    public static final String MOD_ID = "ageofdoom";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        DoomLifecycle.init();
        DoomVisuals.init();
        DoomGameplay.init();
        LOGGER.info("Age of Doom initialized");
    }
}
