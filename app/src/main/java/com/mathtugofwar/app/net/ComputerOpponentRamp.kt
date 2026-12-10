package com.mathtugofwar.app.net

import com.mathtugofwar.app.domain.ComputerStrength

/**
 * The computer opponent's pull pacing: starts fair, shortens toward a hard floor as the match
 * progresses, and resets to fair at the start of every fresh match.
 */
class ComputerOpponentRamp(
    private val baselineMs: Long = DEFAULT_BASELINE_MS,
    private val floorMs: Long = DEFAULT_FLOOR_MS,
    private val factor: Double = DEFAULT_FACTOR,
) {
    var currentIntervalMs: Long = baselineMs
        private set

    /** Shortens the interval by [factor], never below [floorMs]. */
    fun onPull() {
        currentIntervalMs = (currentIntervalMs * factor).toLong().coerceAtLeast(floorMs)
    }

    /** Returns the interval to [baselineMs]. */
    fun reset() {
        currentIntervalMs = baselineMs
    }

    companion object {
        // Review finding: the original defaults (2500/700/0.92) reached their floor after ~16
        // combined pulls and then fired roughly every 0.7s indefinitely -- provably faster than a
        // child can answer a math question and tap a keypad, making solo mode unwinnable rather
        // than merely "hard." These are retuned so the floor sits at a pace a motivated kid can
        // still beat (one pull every 2s, sustained), while still visibly tightening from the
        // baseline over a match; the exact numbers remain a playtesting target (see the plan's
        // "What's left to the builder"), not a value derived from first principles.
        const val DEFAULT_BASELINE_MS: Long = 4000
        const val DEFAULT_FLOOR_MS: Long = 2000
        const val DEFAULT_FACTOR: Double = 0.95

        /**
         * Maps the given [ComputerStrength] to that strength's pacing. [ComputerStrength.HARD]
         * returns the same ramp as the no-arg default constructor. The [ComputerStrength.BEGINNER]
         * and [ComputerStrength.INTERMEDIATE] numeric values represent a first playtesting pass,
         * not yet validated with real kids.
         */
        fun forStrength(strength: ComputerStrength): ComputerOpponentRamp = when (strength) {
            ComputerStrength.BEGINNER -> ComputerOpponentRamp(baselineMs = 9000, floorMs = 5000, factor = 0.97)
            ComputerStrength.INTERMEDIATE -> ComputerOpponentRamp(baselineMs = 6000, floorMs = 3000, factor = 0.96)
            ComputerStrength.HARD -> ComputerOpponentRamp()
        }
    }
}
