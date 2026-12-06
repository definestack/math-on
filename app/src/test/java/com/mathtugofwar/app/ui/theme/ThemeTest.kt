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

    // Regression for a review finding: AlertDialog (e.g. "Connection lost", the incoming-connection
    // confirm) reads surfaceContainerHigh/onSurfaceVariant, which were left at M3's lavender/grey
    // defaults -- so default-styled dialogs never actually picked up the wood/forest theme.
    @Test
    fun `color scheme themes default dialog surfaces, not just the custom wood components`() {
        assertEquals(Parchment, MathTugOfWarColorScheme.surfaceContainerHigh)
        assertEquals(Parchment, MathTugOfWarColorScheme.surfaceVariant)
        assertEquals(WoodText, MathTugOfWarColorScheme.onSurfaceVariant)
        assertEquals(PoleColor, MathTugOfWarColorScheme.outline)
    }
}
