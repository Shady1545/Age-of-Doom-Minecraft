package io.github.shady1545.ageofdoom.gameplay.event;

import io.github.shady1545.ageofdoom.AgeOfDoom;
import io.github.shady1545.ageofdoom.gameplay.event.DoomVisualListener.Visual;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Where rendering code registers. Gameplay never waits for a listener and a broken one cannot stop it. */
public final class DoomVisuals {
    private static final List<DoomVisualListener> LISTENERS = new CopyOnWriteArrayList<>();

    private DoomVisuals() {
    }

    public static void register(DoomVisualListener listener) {
        LISTENERS.add(listener);
    }

    public static void unregister(DoomVisualListener listener) {
        LISTENERS.remove(listener);
    }

    public static boolean drawnElsewhere(Visual visual) {
        for (DoomVisualListener l : LISTENERS) {
            if (l.draws().contains(visual)) {
                return true;
            }
        }
        return false;
    }

    public static void send(Consumer<DoomVisualListener> moment) {
        for (DoomVisualListener l : LISTENERS) {
            try {
                moment.accept(l);
            } catch (RuntimeException e) {
                AgeOfDoom.LOGGER.warn("Doom visual listener {} failed", l.getClass().getName(), e);
            }
        }
    }
}
