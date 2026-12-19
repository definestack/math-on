package com.mathtugofwar.app.stats

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchStatsTest {

    @Test
    fun `recentOutcomes starts empty`() {
        assertEquals(emptyList<MatchOutcome>(), OpponentRecord().recentOutcomes)
    }

    @Test
    fun `recentOutcomes appends oldest-first for up to 5 entries`() {
        var record = OpponentRecord()
        record = record.withOutcome(MatchOutcome.WIN)
        record = record.withOutcome(MatchOutcome.ABORTED)
        record = record.withOutcome(MatchOutcome.LOSS)

        assertEquals(
            listOf(MatchOutcome.WIN, MatchOutcome.ABORTED, MatchOutcome.LOSS),
            record.recentOutcomes,
        )
    }

    @Test
    fun `recentOutcomes drops the oldest entry once more than 5 are recorded`() {
        var record = OpponentRecord()
        repeat(5) { record = record.withOutcome(MatchOutcome.WIN) }
        record = record.withOutcome(MatchOutcome.LOSS)

        assertEquals(
            listOf(MatchOutcome.WIN, MatchOutcome.WIN, MatchOutcome.WIN, MatchOutcome.WIN, MatchOutcome.LOSS),
            record.recentOutcomes,
        )
    }
}
