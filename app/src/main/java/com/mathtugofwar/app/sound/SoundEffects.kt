package com.mathtugofwar.app.sound

/**
 * Audio/haptic feedback hooks for in-match events.
 *
 * [GameScreen][com.mathtugofwar.app.ui.game.GameScreen] calls these on submit (correct/wrong
 * answer) and once when the match ends (won/lost), decoupling the UI from any particular sound
 * implementation so tests can record events via a fake instead of touching real platform APIs.
 */
interface SoundEffects {
    fun onCorrectAnswer()
    fun onWrongAnswer()
    fun onMatchWon()
    fun onMatchLost()
}

/** A [SoundEffects] that does nothing; the default for previews, tests, and non-Android hosts. */
object NoOpSoundEffects : SoundEffects {
    override fun onCorrectAnswer() {}
    override fun onWrongAnswer() {}
    override fun onMatchWon() {}
    override fun onMatchLost() {}
}
