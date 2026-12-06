package com.mathtugofwar.app.domain

/** The two sides in a match. */
enum class Side { HOST, GUEST }

/** Winning threshold: first to reach +10 or -10. */
const val WIN_THRESHOLD = 10

/**
 * The state of an ongoing or completed match.
 *
 * [pullCount] represents the tug-of-war position: positive favors HOST, negative favors GUEST.
 * [winner] is null while the match is ongoing, and set to the winning [Side] when one reaches WIN_THRESHOLD.
 */
data class MatchState(val pullCount: Int = 0, val winner: Side? = null)

/**
 * Apply a correct answer to the match state.
 *
 * If a winner is already set, this is a no-op and returns the same state unchanged.
 * Otherwise, moves [pullCount] by +1 for HOST or -1 for GUEST, clamped to [-WIN_THRESHOLD, WIN_THRESHOLD].
 * When the magnitude reaches WIN_THRESHOLD, sets the [winner].
 */
fun MatchState.applyCorrectAnswer(side: Side): MatchState {
    // No-op if a winner is already set
    if (winner != null) {
        return this
    }

    // Calculate the new pull count
    val newPullCount = when (side) {
        Side.HOST -> pullCount + 1
        Side.GUEST -> pullCount - 1
    }

    // Clamp to [-WIN_THRESHOLD, WIN_THRESHOLD]
    val clampedPullCount = newPullCount.coerceIn(-WIN_THRESHOLD, WIN_THRESHOLD)

    // Determine if there's a winner
    val newWinner = when (clampedPullCount) {
        WIN_THRESHOLD -> Side.HOST
        -WIN_THRESHOLD -> Side.GUEST
        else -> null
    }

    return MatchState(pullCount = clampedPullCount, winner = newWinner)
}
