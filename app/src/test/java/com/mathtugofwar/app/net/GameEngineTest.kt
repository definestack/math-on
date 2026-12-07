package com.mathtugofwar.app.net

import com.mathtugofwar.app.domain.Side
import kotlinx.coroutines.Job
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * The engines run on `this + Job()`: the test's own dispatcher (so `advanceUntilIdle()` drives
 * them deterministically) but a fresh, unparented Job (so `runTest` doesn't wait for the engines'
 * intentionally never-ending listener coroutines to complete).
 *
 * `backgroundScope` would NOT work here: in kotlinx-coroutines-test, `advanceUntilIdle()` only
 * runs until no *foreground* tasks remain, and tasks dispatched from `backgroundScope` don't
 * count as foreground, so the engines' work would never run.
 */
class GameEngineTest {

    @Test
    fun `host and guest converge on the same winner even when both near the threshold together`() = runTest {
        val hostTransport = FakeConnectionTransport()
        val guestTransport = FakeConnectionTransport()
        hostTransport.linkTo(guestTransport)
        hostTransport.startHosting { _, _, _ -> }
        guestTransport.startDiscovery { id, _ -> guestTransport.acceptConnection(id) }
        hostTransport.acceptConnection("guest-endpoint")

        val hostEngine = GameEngine(hostTransport, isHost = true, scope = this + Job())
        val guestEngine = GameEngine(guestTransport, isHost = false, scope = this + Job())

        repeat(9) { hostEngine.submitCorrectAnswer() }
        repeat(9) { guestEngine.submitCorrectAnswer() }
        hostEngine.submitCorrectAnswer()
        guestEngine.submitCorrectAnswer()
        advanceUntilIdle()

        val hostFinal = hostEngine.matchState.value
        val guestFinal = guestEngine.matchState.value
        assertNotNull(hostFinal.winner)
        assertEquals(hostFinal, guestFinal)
    }

    @Test
    fun `further correct answers after a winner do not change the state`() = runTest {
        val hostTransport = FakeConnectionTransport()
        val guestTransport = FakeConnectionTransport()
        hostTransport.linkTo(guestTransport)
        hostTransport.startHosting { _, _, _ -> }
        guestTransport.acceptConnection("x")
        hostTransport.acceptConnection("y")
        val hostEngine = GameEngine(hostTransport, isHost = true, scope = this + Job())

        repeat(10) { hostEngine.submitCorrectAnswer() }
        advanceUntilIdle()
        val afterWin = hostEngine.matchState.value
        hostEngine.submitCorrectAnswer()
        advanceUntilIdle()
        assertEquals(afterWin, hostEngine.matchState.value)
    }

    @Test
    fun `guest answers reach the host over the transport and can win the match`() = runTest {
        val hostTransport = FakeConnectionTransport()
        val guestTransport = FakeConnectionTransport()
        hostTransport.linkTo(guestTransport)
        hostTransport.startHosting { _, _, _ -> }
        guestTransport.startDiscovery { id, _ -> guestTransport.acceptConnection(id) }
        hostTransport.acceptConnection("guest-endpoint")

        val hostEngine = GameEngine(hostTransport, isHost = true, scope = this + Job())
        val guestEngine = GameEngine(guestTransport, isHost = false, scope = this + Job())

        repeat(10) { guestEngine.submitCorrectAnswer() }
        advanceUntilIdle()
        hostEngine.submitCorrectAnswer()
        advanceUntilIdle()

        assertEquals(Side.GUEST, hostEngine.matchState.value.winner)
        assertEquals(Side.GUEST, guestEngine.matchState.value.winner)
    }
}
