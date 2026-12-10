package com.mathtugofwar.app.net

import com.mathtugofwar.app.domain.ComputerStrength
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

    @Test
    fun `forStrength HARD matches today's existing default ramp exactly`() {
        val hard = ComputerOpponentRamp.forStrength(ComputerStrength.HARD)
        assertEquals(ComputerOpponentRamp.DEFAULT_BASELINE_MS, hard.currentIntervalMs)
        hard.onPull()
        val default = ComputerOpponentRamp()
        default.onPull()
        assertEquals(default.currentIntervalMs, hard.currentIntervalMs)
    }

    @Test
    fun `forStrength BEGINNER starts slower than INTERMEDIATE, which starts slower than HARD`() {
        val beginner = ComputerOpponentRamp.forStrength(ComputerStrength.BEGINNER)
        val intermediate = ComputerOpponentRamp.forStrength(ComputerStrength.INTERMEDIATE)
        val hard = ComputerOpponentRamp.forStrength(ComputerStrength.HARD)
        assertEquals(9000L, beginner.currentIntervalMs)
        assertEquals(6000L, intermediate.currentIntervalMs)
        assertEquals(4000L, hard.currentIntervalMs)
    }

    @Test
    fun `forStrength BEGINNER floors at a slower pace than HARD after many pulls`() {
        val beginner = ComputerOpponentRamp.forStrength(ComputerStrength.BEGINNER)
        repeat(200) { beginner.onPull() }
        assertEquals(5000L, beginner.currentIntervalMs)
    }
}
