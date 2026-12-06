package com.mathtugofwar.app.sound

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * Placeholder audio/haptic feedback backed by [ToneGenerator] and [Vibrator].
 *
 * Composed audio assets are out of scope for this task; [ToneGenerator]'s built-in DTMF/supervisory
 * tones are the shipped placeholder, with a distinct tone per event. A light haptic tick fires only
 * on [onCorrectAnswer] -- per the spec's "wrong answers cost time, not standing" anti-goal, a wrong
 * answer gets no haptic punishment, only its (silent, standing-neutral) tone.
 */
class AndroidSoundEffects(context: Context) : SoundEffects {

    private val toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, MAX_TONE_VOLUME)
    private val vibrator = context.getSystemService(Vibrator::class.java)

    override fun onCorrectAnswer() {
        play(ToneGenerator.TONE_PROP_ACK, SHORT_TONE_MS)
        // VIBRATE is declared in the manifest; runCatching is only a safety net so a missing
        // permission or a misbehaving vibrator service can never crash a match over a haptic tick.
        runCatching {
            vibrator?.vibrate(VibrationEffect.createOneShot(HAPTIC_TICK_MS, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    override fun onWrongAnswer() {
        play(ToneGenerator.TONE_PROP_NACK, SHORT_TONE_MS)
    }

    override fun onMatchWon() {
        play(ToneGenerator.TONE_PROP_PROMPT, LONG_TONE_MS)
    }

    override fun onMatchLost() {
        play(ToneGenerator.TONE_PROP_BEEP2, LONG_TONE_MS)
    }

    private var released = false

    private fun play(tone: Int, durationMs: Int) {
        if (!released) toneGenerator.startTone(tone, durationMs)
    }

    /**
     * Frees the native [ToneGenerator]; called when the owning activity is destroyed. Later
     * events are silently ignored rather than touching the released generator.
     */
    fun release() {
        if (released) return
        released = true
        toneGenerator.release()
    }

    private companion object {
        const val MAX_TONE_VOLUME = 100
        const val SHORT_TONE_MS = 150
        const val LONG_TONE_MS = 400
        const val HAPTIC_TICK_MS = 40L
    }
}
