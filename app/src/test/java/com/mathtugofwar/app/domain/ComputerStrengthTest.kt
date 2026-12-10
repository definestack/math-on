package com.mathtugofwar.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ComputerStrengthTest {

    @Test
    fun `three strengths exist with correct emoji and name, in Beginner-Intermediate-Hard order`() {
        assertEquals("🐢", ComputerStrength.BEGINNER.emoji)
        assertEquals("Beginner", ComputerStrength.BEGINNER.displayName)
        assertEquals("🦊", ComputerStrength.INTERMEDIATE.emoji)
        assertEquals("Intermediate", ComputerStrength.INTERMEDIATE.displayName)
        assertEquals("🐆", ComputerStrength.HARD.emoji)
        assertEquals("Hard", ComputerStrength.HARD.displayName)
        assertEquals(
            listOf(ComputerStrength.BEGINNER, ComputerStrength.INTERMEDIATE, ComputerStrength.HARD),
            ComputerStrength.entries,
        )
    }
}
