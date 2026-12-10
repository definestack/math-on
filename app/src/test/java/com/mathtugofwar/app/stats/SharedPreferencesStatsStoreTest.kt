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
}
