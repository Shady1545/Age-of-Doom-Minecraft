package io.github.shady1545.ageofdoom.gameplay;

/** Names shared by the hero pack JSON and the Java code. They must match {@code heroes/doom_v1.json}. */
public final class DoomIds {
    public static final String PACK = "ageofdoom";
    public static final String HERO = "ageofdoom:doom_v1";

    public static final String MYSTIC_BOLT = "mystic_bolt";
    public static final String DARK_TELEPORTATION = "dark_teleportation";
    public static final String MYSTIC_BARRIER = "mystic_barrier";
    public static final String DOOMS_GRASP = "dooms_grasp";
    public static final String MYSTIC_BLAST = "mystic_blast";
    public static final String DIMENSIONAL_EXILE = "dimensional_exile";
    public static final String ENERGY_COUNTER = "energy_counter";
    public static final String DARK_SHROUD = "dark_shroud";
    public static final String ABSOLUTE_GUARD = "absolute_guard";
    public static final String SOULS_OF_THE_DAMNED = "souls_of_the_damned";

    public static final String BAR_ENERGY = "energy";
    public static final String BAR_BARRIER = "barrier";

    private DoomIds() {
    }

    /** Id of the native action a press ability calls from its graph, e.g. {@code ageofdoom:mystic_blast}. */
    public static String action(String ability) {
        return PACK + ":" + ability;
    }
}
