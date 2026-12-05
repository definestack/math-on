package com.mathtugofwar.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DifficultyTest {

    @Test
    fun `four tiers exist with correct emoji and name`() {
        assertEquals("🌱", DifficultyTier.SPROUT.emoji)
        assertEquals("Sprout", DifficultyTier.SPROUT.displayName)
        assertEquals("🌿", DifficultyTier.SAPLING.emoji)
        assertEquals("🌳", DifficultyTier.TIMBER.emoji)
        assertEquals("🌲", DifficultyTier.FOREST.emoji)
        assertEquals(4, DifficultyTier.entries.size)
    }
}
