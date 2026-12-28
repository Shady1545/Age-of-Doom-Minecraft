package io.github.shady1545.ageofdoom.gameplay;

/**
 * Every gameplay number that is not in the hero pack. First test values, not approved balance.
 * Times are ticks, distances are blocks, damage is before armor. Energy costs, bars and drains live in
 * {@code heroes/doom_v1.json}.
 */
public final class DoomBalance {
    public static final int BOLT_FULL_CHARGE = 30;
    public static final float BOLT_DAMAGE_MIN = 14.0f;
    public static final float BOLT_DAMAGE_MAX = 42.0f;
    public static final double BOLT_RADIUS_MIN = 0.3;
    public static final double BOLT_RADIUS_MAX = 0.8;
    public static final double BOLT_SPEED = 1.4;
    public static final int BOLT_LIFE = 60;
    public static final int BOLT_COOLDOWN = 14;

    public static final double TELEPORT_RANGE = 32.0;
    public static final int TELEPORT_VANISH = 10;
    public static final int TELEPORT_COOLDOWN = 120;

    public static final int BARRIER_COOLDOWN = 40;
    public static final int BARRIER_BREAK_COOLDOWN = 300;

    public static final double GRASP_RANGE = 16.0;
    public static final double GRASP_BREAK_RANGE = 24.0;
    public static final double GRASP_HOLD_DISTANCE = 4.5;
    public static final double GRASP_LIFT = 2.0;
    public static final int GRASP_MAX_HOLD = 80;
    public static final int GRASP_LOST_SIGHT = 10;
    public static final double GRASP_THROW_SPEED = 1.9;
    public static final float GRASP_THROW_DAMAGE = 16.0f;
    public static final float GRASP_IMPACT_DAMAGE = 14.0f;
    public static final int GRASP_COOLDOWN = 200;

    public static final int BLAST_WINDUP = 8;
    public static final double BLAST_RADIUS = 8.0;
    public static final float BLAST_DAMAGE_CENTER = 46.0f;
    public static final float BLAST_DAMAGE_EDGE = 23.0f;
    public static final double BLAST_PUSH = 1.4;
    public static final int BLAST_COOLDOWN = 240;

    public static final double EXILE_RANGE = 20.0;
    public static final int EXILE_WINDUP = 24;
    public static final double EXILE_MIN_DISTANCE = 40.0;
    public static final double EXILE_MAX_DISTANCE = 60.0;
    public static final int EXILE_IMMUNITY = 400;
    public static final int EXILE_COOLDOWN = 600;

    public static final int COUNTER_WINDOW = 40;
    public static final float COUNTER_MAX_PER_USE = 120.0f;
    public static final int COUNTER_MERGE = 5;
    public static final double COUNTER_RETURN_SPEED = 2.5;
    public static final int COUNTER_COOLDOWN = 240;

    public static final double SHROUD_RADIUS = 9.0;
    public static final int SHROUD_DURATION = 160;
    public static final double SHROUD_SIGHT = 2.5;
    public static final int SHROUD_BLINDNESS = 40;
    public static final int SHROUD_COOLDOWN = 400;

    public static final int GUARD_WINDOW = 10;
    public static final double GUARD_ARC = 75.0;
    public static final int GUARD_SUCCESS_COOLDOWN = 30;
    public static final int GUARD_MISS_COOLDOWN = 100;

    public static final int SOULS_WINDUP = 14;
    public static final double SOULS_RADIUS = 12.0;
    public static final int SOULS_MAX_TARGETS = 6;
    public static final double SOULS_SPEED = 0.9;
    public static final int SOULS_BIND = 60;
    public static final int SOULS_DAMAGE_EVERY = 10;
    public static final float SOULS_DAMAGE = 5.0f;
    public static final int SOULS_COOLDOWN = 900;

    private DoomBalance() {
    }

    public static double lerp(double from, double to, double t) {
        return from + (to - from) * Math.clamp(t, 0.0, 1.0);
    }
}
