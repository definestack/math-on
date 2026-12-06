package com.mathtugofwar.app.net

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
        const val DEFAULT_BASELINE_MS: Long = 2500
        const val DEFAULT_FLOOR_MS: Long = 700
        const val DEFAULT_FACTOR: Double = 0.92
    }
}
