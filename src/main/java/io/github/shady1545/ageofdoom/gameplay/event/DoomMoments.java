package io.github.shady1545.ageofdoom.gameplay.event;

import io.github.shady1545.ageofdoom.AgeOfDoom;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Gameplay never waits for a listener, and a broken one cannot stop it. */
public final class DoomMoments {
    private static final List<DoomMomentListener> LISTENERS = new CopyOnWriteArrayList<>();

    private DoomMoments() {
    }

    public static void register(DoomMomentListener listener) {
        LISTENERS.add(listener);
    }

    public static void unregister(DoomMomentListener listener) {
        LISTENERS.remove(listener);
    }

    public static void send(Consumer<DoomMomentListener> moment) {
        for (DoomMomentListener l : LISTENERS) {
            try {
                moment.accept(l);
            } catch (RuntimeException e) {
                AgeOfDoom.LOGGER.warn("Doom moment listener {} failed", l.getClass().getName(), e);
            }
        }
    }
}
