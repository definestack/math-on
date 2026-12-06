package com.mathtugofwar.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchStateTest {

    @Test
    fun `correct answer moves pull count toward the scoring side`() {
        val state = MatchState().applyCorrectAnswer(Side.HOST)
        assertEquals(1, state.pullCount)
        val state2 = state.applyCorrectAnswer(Side.GUEST)
        assertEquals(0, state2.pullCount)
    }

    @Test
    fun `host wins at positive threshold, guest wins at negative threshold`() {
        // HOST wins at +WIN_THRESHOLD
        var state = MatchState()
        repeat(WIN_THRESHOLD) { state = state.applyCorrectAnswer(Side.HOST) }
        assertEquals(Side.HOST, state.winner)
        assertEquals(WIN_THRESHOLD, state.pullCount)

        // GUEST wins at -WIN_THRESHOLD
        state = MatchState()
        repeat(WIN_THRESHOLD) { state = state.applyCorrectAnswer(Side.GUEST) }
        assertEquals(Side.GUEST, state.winner)
        assertEquals(-WIN_THRESHOLD, state.pullCount)
    }

    @Test
    fun `once a winner is set, further correct answers are ignored`() {
        var state = MatchState()
        repeat(WIN_THRESHOLD) { state = state.applyCorrectAnswer(Side.HOST) }
        val after = state.applyCorrectAnswer(Side.GUEST)
        assertEquals(state, after)
    }
}
