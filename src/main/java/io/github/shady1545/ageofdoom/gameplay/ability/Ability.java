package io.github.shady1545.ageofdoom.gameplay.ability;

import io.github.shady1545.ageofdoom.gameplay.CancelReason;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** One of Doom's ten abilities. State is kept per player on the server and never outlives the use it belongs to. */
public interface Ability {
    String id();

    /** Press abilities: called once per accepted key press. Core has already taken the energy. */
    default void use(ServerPlayer doom) {
    }

    /** Hold and toggle abilities: the move switched on. */
    default void start(ServerPlayer doom) {
    }

    /** Hold and toggle abilities: the player let go or switched it off. Interruptions arrive in {@link #cancel}. */
    default void finish(ServerPlayer doom) {
    }

    /** Runs every server tick after all players and entities. */
    default void tick(MinecraftServer server) {
    }

    /**
     * Closes everything this player has open here, without launching or striking. Safe to call at any time and more
     * than once. The player may be dead, disconnecting or already in another dimension.
     */
    void cancel(ServerPlayer doom, CancelReason reason);

    /** The server stopped: drop all state without effects. */
    void clear();
}
