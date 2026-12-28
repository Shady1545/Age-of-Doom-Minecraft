package io.github.shady1545.ageofdoom.gameplay.ability;

/** Unique id for every single use of an ability. */
final class UseIds {
    private static long next = 1L;

    private UseIds() {
    }

    static long next() {
        return next++;
    }
}
