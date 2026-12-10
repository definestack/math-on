package com.mathtugofwar.app.net

import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.ComputerStrength
import com.mathtugofwar.app.domain.Side
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [ComputerOpponentTransport]'s ramp timer is a `while (true) { delay(...) }` loop that never
 * completes, so it always has a next tick scheduled. `runTest` tries to drain all *foreground*
 * scheduled virtual-time work at the end of the test body, regardless of job parentage -- unlike
 * `GameEngine`'s listeners (which only ever suspend on a channel, with nothing scheduled once
 * idle), a live delay() loop never satisfies that drain, so running it on `this + Job()` (as
 * `GameEngineTest` does for `GameEngine`) hangs/OOMs at the end of every test here. Running it on
 * `backgroundScope` instead exempts it from that end-of-test drain while *still* letting the
 * test's own explicit `advanceTimeBy`/`runCurrent` calls fire its ticks on demand -- `GameEngine`
 * itself stays on `this + Job()`, matching the existing `GameEngineTest` pattern.
 */
class ComputerOpponentTransportTest {

    @Test
    fun `connects instantly and announces a roster pick and ready-to-start for GUEST`() = runTest {
        val computer = ComputerOpponentTransport(scope = backgroundScope)
        assertEquals(ConnectionStatus.CONNECTED, computer.connectionStatus().first())

        val messages = mutableListOf<GameMessage>()
        val job = launch { computer.incomingMessages().collect { messages += decodeGameMessage(it) } }
        runCurrent()
        job.cancel()

        val pick = messages.filterIsInstance<GameMessage.RosterPick>().single()
        assertEquals(Side.GUEST, pick.side)
        assertTrue(pick.animal in Animal.entries)
        assertTrue(messages.contains(GameMessage.ReadyToStart(Side.GUEST)))
    }

    @Test
    fun `scores its own pulls on a timer once wired to a host engine`() = runTest {
        val ramp = ComputerOpponentRamp(baselineMs = 100, floorMs = 20, factor = 0.9)
        val computer = ComputerOpponentTransport(scope = backgroundScope, ramp = ramp)
        val engine = GameEngine(computer, isHost = true, scope = this + Job())
        runCurrent()

        advanceTimeBy(150)
        runCurrent()

        assertEquals(-1, engine.matchState.value.pullCount) // GUEST pulls move the count negative
    }

    @Test
    fun `the ramp shortens after either side's pull, not just the computer's`() = runTest {
        val ramp = ComputerOpponentRamp(baselineMs = 2500, floorMs = 700, factor = 0.9)
        val computer = ComputerOpponentTransport(scope = backgroundScope, ramp = ramp)
        val engine = GameEngine(computer, isHost = true, scope = this + Job())
        runCurrent()

        val before = computer.currentRampIntervalMsForTest()
        engine.submitCorrectAnswer() // the HOST's own pull
        runCurrent()

        assertTrue(computer.currentRampIntervalMsForTest() < before)
    }

    @Test
    fun `resetRamp returns the interval to baseline`() = runTest {
        val ramp = ComputerOpponentRamp(baselineMs = 2500, floorMs = 700, factor = 0.9)
        val computer = ComputerOpponentTransport(scope = backgroundScope, ramp = ramp)
        val engine = GameEngine(computer, isHost = true, scope = this + Job())
        runCurrent()
        engine.submitCorrectAnswer()
        runCurrent()

        computer.resetRamp()
        assertEquals(2500L, computer.currentRampIntervalMsForTest())
    }

    // Regression for a review finding: Choose New Team sends GameMessage.NewTeamRequest, clearing
    // guestReady in Navigation.kt. Without a fresh RosterPick/ReadyToStart, the next
    // DifficultyPickScreen -> WaitingForOpponentScreen transition hangs forever, since nothing
    // would ever set guestReady back to true for a solo session.
    @Test
    fun `re-announces a roster pick and ready-to-start after a NewTeamRequest`() = runTest {
        val computer = ComputerOpponentTransport(scope = backgroundScope)
        // Drain and discard the RosterPick/ReadyToStart that init {} already sent, with a
        // throwaway collector, before listening for the NewTeamRequest's own re-announcement.
        val initial = mutableListOf<GameMessage>()
        val initialJob = launch { computer.incomingMessages().collect { initial += decodeGameMessage(it) } }
        runCurrent()
        initialJob.cancel()

        val messages = mutableListOf<GameMessage>()
        val job = launch { computer.incomingMessages().collect { messages += decodeGameMessage(it) } }
        computer.send(GameMessage.NewTeamRequest.encode())
        runCurrent()
        job.cancel()

        val pick = messages.filterIsInstance<GameMessage.RosterPick>().single()
        assertEquals(Side.GUEST, pick.side)
        assertTrue(pick.animal in Animal.entries)
        assertTrue(messages.contains(GameMessage.ReadyToStart(Side.GUEST)))
    }

    @Test
    fun `keeps running harmlessly after the match is already won`() = runTest {
        val ramp = ComputerOpponentRamp(baselineMs = 50, floorMs = 10, factor = 0.9)
        val computer = ComputerOpponentTransport(scope = backgroundScope, ramp = ramp)
        val engine = GameEngine(computer, isHost = true, scope = this + Job())
        runCurrent()
        repeat(10) { engine.submitCorrectAnswer() }
        runCurrent()
        assertNotNull(engine.matchState.value.winner)

        advanceTimeBy(500) // several more of the computer's ramped-up ticks fire into a finished match
        runCurrent()

        assertNotNull(engine.matchState.value.winner) // still a single, unchanged winner -- no crash
    }

    @Test
    fun `applyStrength swaps to the new strength's baseline`() = runTest {
        val computer = ComputerOpponentTransport(scope = backgroundScope)
        computer.applyStrength(ComputerStrength.BEGINNER)
        assertEquals(9000L, computer.currentRampIntervalMsForTest())
    }

    @Test
    fun `a strength applied once survives a later resetRamp, as Play Again triggers`() = runTest {
        val computer = ComputerOpponentTransport(scope = backgroundScope)
        computer.applyStrength(ComputerStrength.BEGINNER)
        val engine = GameEngine(computer, isHost = true, scope = this + Job())
        runCurrent()
        engine.submitCorrectAnswer() // tightens the ramp away from baseline
        runCurrent()

        computer.resetRamp() // what startMatch() calls on every match/rematch

        assertEquals(9000L, computer.currentRampIntervalMsForTest()) // back to BEGINNER's baseline, not HARD's
    }
}
