package com.mathtugofwar.app.stats

import org.junit.Assert.assertEquals
import org.junit.Test

class InMemoryStatsStoreTest {

    @Test
    fun `recording outcomes updates only the matching opponent bucket`() {
        val store = InMemoryStatsStore()
        store.recordOutcome(OpponentKind.HUMAN, MatchOutcome.WIN)
        store.recordOutcome(OpponentKind.HUMAN, MatchOutcome.LOSS)
        store.recordOutcome(OpponentKind.COMPUTER, MatchOutcome.ABORTED)

        val stats = store.stats.value
        assertEquals(OpponentRecord(wins = 1, losses = 1, aborted = 0, recentOutcomes = listOf(MatchOutcome.WIN, MatchOutcome.LOSS)), stats.vsHuman)
        assertEquals(OpponentRecord(wins = 0, losses = 0, aborted = 1, recentOutcomes = listOf(MatchOutcome.ABORTED)), stats.vsComputer)
    }

    @Test
    fun `multiple outcomes against the same opponent accumulate`() {
        val store = InMemoryStatsStore()
        repeat(3) { store.recordOutcome(OpponentKind.COMPUTER, MatchOutcome.WIN) }

        assertEquals(3, store.stats.value.vsComputer.wins)
    }

    @Test
    fun `a dangling in-progress marker is recorded as Aborted and cleared on reconcile`() {
        val store = InMemoryStatsStore()
        store.markMatchInProgress(OpponentKind.COMPUTER)

        store.reconcileDanglingMatch()

        assertEquals(1, store.stats.value.vsComputer.aborted)
        // A second reconcile (e.g. a second app start with nothing new in progress) must not
        // double-count: the marker was already cleared by the first call.
        store.reconcileDanglingMatch()
        assertEquals(1, store.stats.value.vsComputer.aborted)
    }

    @Test
    fun `clearing the in-progress marker before reconcile records nothing`() {
        val store = InMemoryStatsStore()
        store.markMatchInProgress(OpponentKind.HUMAN)
        store.clearMatchInProgress()

        store.reconcileDanglingMatch()

        assertEquals(MatchStats(), store.stats.value)
    }

    @Test
    fun `reconcile with nothing ever marked in progress records nothing`() {
        val store = InMemoryStatsStore()

        store.reconcileDanglingMatch()

        assertEquals(MatchStats(), store.stats.value)
    }
}
