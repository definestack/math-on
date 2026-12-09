package com.mathtugofwar.app.domain

/**
 * The four selectable difficulty tiers. In a human-vs-human match, only the host picks: both
 * sides play that one shared tier, and the guest is only notified of the host's choice (see
 * `Screen.GuestDifficultyNotice` in `Navigation.kt`). In Play vs Computer, the human (always
 * host) picks for themself as before.
 */
enum class DifficultyTier(
    val emoji: String,
    val displayName: String,
    val ageHint: String,
    val description: String,
) {
    SPROUT(
        emoji = "🌱",
        displayName = "Sprout",
        ageHint = "Ages 5–6",
        description = "Build number sense with simple addition and subtraction.",
    ),
    SAPLING(
        emoji = "🌿",
        displayName = "Sapling",
        ageHint = "Ages 7–8",
        description = "Practice with bigger numbers, multiplication and division.",
    ),
    TIMBER(
        emoji = "🌳",
        displayName = "Timber",
        ageHint = "Ages 9–10",
        description = "Tackle multi-step problems and mixed operations.",
    ),
    FOREST(
        emoji = "🌲",
        displayName = "Forest",
        ageHint = "Ages 11+",
        description = "Take on advanced challenges with larger numbers and logic.",
    ),
}
