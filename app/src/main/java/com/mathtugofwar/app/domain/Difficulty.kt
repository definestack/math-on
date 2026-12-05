package com.mathtugofwar.app.domain

/**
 * The four selectable difficulty tiers. Each player picks their own tier
 * independently before a match; there is no single shared/host-chosen
 * difficulty.
 */
enum class DifficultyTier(
    val emoji: String,
    val displayName: String,
    val ageHint: String,
) {
    SPROUT(emoji = "🌱", displayName = "Sprout", ageHint = "Ages 5–6"),
    SAPLING(emoji = "🌿", displayName = "Sapling", ageHint = "Ages 7–8"),
    TIMBER(emoji = "🌳", displayName = "Timber", ageHint = "Ages 9–10"),
    FOREST(emoji = "🌲", displayName = "Forest", ageHint = "Ages 11+"),
}
