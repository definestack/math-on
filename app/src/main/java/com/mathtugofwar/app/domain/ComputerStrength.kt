package com.mathtugofwar.app.domain

/**
 * The three computer opponent strength levels in Play vs Computer mode.
 */
enum class ComputerStrength(
    val emoji: String,
    val displayName: String,
    val description: String,
) {
    BEGINNER(
        emoji = "🐢",
        displayName = "Beginner",
        description = "A slow, forgiving opponent to help you learn the ropes.",
    ),
    INTERMEDIATE(
        emoji = "🦊",
        displayName = "Intermediate",
        description = "A steady opponent that picks up the pace as the match goes on.",
    ),
    HARD(
        emoji = "🐆",
        displayName = "Hard",
        description = "The full-speed computer — tightens fast, no mercy.",
    ),
}
