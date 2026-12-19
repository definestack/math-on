package com.mathtugofwar.app.stats

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SharedPreferencesStatsStoreTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun `outcomes persist across separate instances, simulating a process restart`() {
        SharedPreferencesStatsStore(context).recordOutcome(OpponentKind.HUMAN, MatchOutcome.WIN)

        val reloaded = SharedPreferencesStatsStore(context)

        assertEquals(1, reloaded.stats.value.vsHuman.wins)
    }

    @Test
    fun `a marker left set by a killed process is reconciled as Aborted on the next instance`() {
        SharedPreferencesStatsStore(context).markMatchInProgress(OpponentKind.COMPUTER)

        val nextLaunch = SharedPreferencesStatsStore(context)
        nextLaunch.reconcileDanglingMatch()

        assertEquals(1, nextLaunch.stats.value.vsComputer.aborted)
        // A further restart must not double-count once the marker was cleared by the reconcile above.
        val thirdLaunch = SharedPreferencesStatsStore(context)
        thirdLaunch.reconcileDanglingMatch()
        assertEquals(1, thirdLaunch.stats.value.vsComputer.aborted)
    }

    @Test
    fun `a clean clearMatchInProgress before the next launch leaves nothing to reconcile`() {
        val store = SharedPreferencesStatsStore(context)
        store.markMatchInProgress(OpponentKind.HUMAN)
        store.clearMatchInProgress()

        val nextLaunch = SharedPreferencesStatsStore(context)
        nextLaunch.reconcileDanglingMatch()

        assertEquals(0, nextLaunch.stats.value.vsHuman.aborted)
    }

    @Test
    fun `recent outcomes persist across separate instances, simulating a process restart`() {
        val store = SharedPreferencesStatsStore(context)
        store.recordOutcome(OpponentKind.HUMAN, MatchOutcome.WIN)
        store.recordOutcome(OpponentKind.HUMAN, MatchOutcome.LOSS)

        val reloaded = SharedPreferencesStatsStore(context)

        assertEquals(listOf(MatchOutcome.WIN, MatchOutcome.LOSS), reloaded.stats.value.vsHuman.recentOutcomes)
    }

    @Test
    fun `HUMAN and COMPUTER recent outcomes persist independently and are not swapped`() {
        val store = SharedPreferencesStatsStore(context)
        store.recordOutcome(OpponentKind.HUMAN, MatchOutcome.WIN)
        store.recordOutcome(OpponentKind.HUMAN, MatchOutcome.LOSS)
        store.recordOutcome(OpponentKind.COMPUTER, MatchOutcome.ABORTED)
        store.recordOutcome(OpponentKind.COMPUTER, MatchOutcome.ABORTED)
        store.recordOutcome(OpponentKind.COMPUTER, MatchOutcome.WIN)

        val reloaded = SharedPreferencesStatsStore(context)

        assertEquals(listOf(MatchOutcome.WIN, MatchOutcome.LOSS), reloaded.stats.value.vsHuman.recentOutcomes)
        assertEquals(
            listOf(MatchOutcome.ABORTED, MatchOutcome.ABORTED, MatchOutcome.WIN),
            reloaded.stats.value.vsComputer.recentOutcomes,
        )
    }

    @Test
    fun `data saved before recentOutcomes existed migrates to an empty list without losing existing counts`() {
        context.getSharedPreferences("match_stats", Context.MODE_PRIVATE).edit()
            .putInt("human_wins", 5)
            .putInt("human_losses", 2)
            .apply()

        val loaded = SharedPreferencesStatsStore(context)

        assertEquals(5, loaded.stats.value.vsHuman.wins)
        assertEquals(2, loaded.stats.value.vsHuman.losses)
        assertEquals(emptyList<MatchOutcome>(), loaded.stats.value.vsHuman.recentOutcomes)
    }
}
