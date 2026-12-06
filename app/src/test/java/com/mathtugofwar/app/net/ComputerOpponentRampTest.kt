package com.mathtugofwar.app.net

import org.junit.Assert.assertEquals
import org.junit.Test

class ComputerOpponentRampTest {

    @Test
    fun `starts at the baseline interval`() {
        val ramp = ComputerOpponentRamp(baselineMs = 2500, floorMs = 700, factor = 0.9)
        assertEquals(2500L, ramp.currentIntervalMs)
    }

    @Test
    fun `each pull shortens the interval, never below the floor`() {
        val ramp = ComputerOpponentRamp(baselineMs = 2500, floorMs = 700, factor = 0.9)
        ramp.onPull()
        assertEquals(2250L, ramp.currentIntervalMs)
        repeat(50) { ramp.onPull() }
        assertEquals(700L, ramp.currentIntervalMs)
    }

    @Test
    fun `reset returns the interval to baseline after pulls`() {
        val ramp = ComputerOpponentRamp(baselineMs = 2500, floorMs = 700, factor = 0.9)
        ramp.onPull()
        ramp.reset()
        assertEquals(2500L, ramp.currentIntervalMs)
    }
}
