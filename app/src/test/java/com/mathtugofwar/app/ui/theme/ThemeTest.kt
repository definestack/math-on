package com.mathtugofwar.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeTest {

    @Test
    fun `color scheme uses the approved forest-wood palette`() {
        assertEquals(HostTeamColor, MathTugOfWarColorScheme.primary)
        assertEquals(PlankDark, MathTugOfWarColorScheme.secondary)
        assertEquals(GuestTeamColor, MathTugOfWarColorScheme.tertiary)
        assertEquals(FlagColor, MathTugOfWarColorScheme.error)
        assertEquals(Parchment, MathTugOfWarColorScheme.background)
    }
}
