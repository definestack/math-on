package com.mathtugofwar.app.stats

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PREFS_NAME = "match_stats"
private const val KEY_HUMAN_WINS = "human_wins"
private const val KEY_HUMAN_LOSSES = "human_losses"
private const val KEY_HUMAN_ABORTED = "human_aborted"
private const val KEY_COMPUTER_WINS = "computer_wins"
private const val KEY_COMPUTER_LOSSES = "computer_losses"
private const val KEY_COMPUTER_ABORTED = "computer_aborted"
private const val KEY_IN_PROGRESS_OPPONENT = "in_progress_opponent"

/**
 * Real [StatsStore], backed by a single [SharedPreferences] file. Loads into an in-memory
 * [MutableStateFlow] at construction and keeps both the flow and [SharedPreferences] in sync on
 * every write (`apply()`, not `commit()` -- nothing here needs to block on disk).
 */
class SharedPreferencesStatsStore(context: Context) : StatsStore {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _stats = MutableStateFlow(loadStats())
    override val stats: StateFlow<MatchStats> = _stats.asStateFlow()

    private fun loadStats(): MatchStats = MatchStats(
        vsHuman = OpponentRecord(
            wins = prefs.getInt(KEY_HUMAN_WINS, 0),
            losses = prefs.getInt(KEY_HUMAN_LOSSES, 0),
            aborted = prefs.getInt(KEY_HUMAN_ABORTED, 0),
        ),
        vsComputer = OpponentRecord(
            wins = prefs.getInt(KEY_COMPUTER_WINS, 0),
            losses = prefs.getInt(KEY_COMPUTER_LOSSES, 0),
            aborted = prefs.getInt(KEY_COMPUTER_ABORTED, 0),
        ),
    )

    override fun recordOutcome(opponent: OpponentKind, outcome: MatchOutcome) {
        val current = _stats.value
        val updated = current.recordFor(opponent).withOutcome(outcome)
        _stats.value = current.withRecord(opponent, updated)
        val (winsKey, lossesKey, abortedKey) = keysFor(opponent)
        prefs.edit()
            .putInt(winsKey, updated.wins)
            .putInt(lossesKey, updated.losses)
            .putInt(abortedKey, updated.aborted)
            .apply()
    }

    override fun markMatchInProgress(opponent: OpponentKind) {
        prefs.edit().putString(KEY_IN_PROGRESS_OPPONENT, opponent.name).apply()
    }

    override fun clearMatchInProgress() {
        prefs.edit().remove(KEY_IN_PROGRESS_OPPONENT).apply()
    }

    override fun reconcileDanglingMatch() {
        val danglingName = prefs.getString(KEY_IN_PROGRESS_OPPONENT, null) ?: return
        clearMatchInProgress()
        val opponent = runCatching { OpponentKind.valueOf(danglingName) }.getOrNull() ?: return
        recordOutcome(opponent, MatchOutcome.ABORTED)
    }

    private fun keysFor(opponent: OpponentKind): Triple<String, String, String> = when (opponent) {
        OpponentKind.HUMAN -> Triple(KEY_HUMAN_WINS, KEY_HUMAN_LOSSES, KEY_HUMAN_ABORTED)
        OpponentKind.COMPUTER -> Triple(KEY_COMPUTER_WINS, KEY_COMPUTER_LOSSES, KEY_COMPUTER_ABORTED)
    }
}
