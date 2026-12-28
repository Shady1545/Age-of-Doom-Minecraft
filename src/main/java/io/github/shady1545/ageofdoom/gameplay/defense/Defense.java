package io.github.shady1545.ageofdoom.gameplay.defense;

import net.minecraft.server.level.ServerPlayer;

/** A defensive ability. {@link DefenseController} asks them in order and only the first that fits is used up. */
public interface Defense {
    /** Would this defense take the hit right now? Must not change anything. */
    boolean accepts(ServerPlayer doom, Hit hit);

    /** Takes the hit and pays for it. Returns the damage that still gets through. */
    float take(ServerPlayer doom, Hit hit);
}
