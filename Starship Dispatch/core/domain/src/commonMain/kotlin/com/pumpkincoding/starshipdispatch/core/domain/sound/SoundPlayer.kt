package com.pumpkincoding.starshipdispatch.core.domain.sound

/** The game's sound effects: one per moment the player should hear (GDD v1.5 2.3, sound). */
enum class SoundEffect {
    /** A small confirmation: Recall, Rest, New run. */
    CLICK,
    LAUNCH,
    SHUTTLE_HOME,
    HAZARD_PASSED,
    HAZARD_FAILED,
    CREW_KILLED,
    STORM_WARNING,
    JUMP,
    /** A ship upgrade fitted (2.12). */
    UPGRADE,
    WIN,
    LOSS,
}

/** Plays a sound effect, or nothing when sound is off. Fire and forget: it never fails and never blocks. */
fun interface SoundPlayer {
    fun play(effect: SoundEffect)

    companion object {
        /** No sound: the default in tests and on platforms without a player. */
        val Silent: SoundPlayer = SoundPlayer { }
    }
}
