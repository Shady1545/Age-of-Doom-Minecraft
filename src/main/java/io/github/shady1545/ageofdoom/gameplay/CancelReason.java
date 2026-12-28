package io.github.shady1545.ageofdoom.gameplay;

/** Why an open ability was closed without being used. None of these may launch, throw or strike anything. */
public enum CancelReason {
    /** The Doom suit is no longer complete. */
    SUIT_LOST,
    DEATH,
    DISCONNECT,
    DIMENSION,
    /** Stun, silence or a similar combat status interrupted Doom. */
    INTERRUPTED,
    /** The ability itself could not go on: target lost, no safe place, energy ran out. */
    FAILED
}
