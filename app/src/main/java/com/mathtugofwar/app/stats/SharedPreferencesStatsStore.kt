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
private const val KEY_HUMAN_RECENT = "human_recent_outcomes"
private const val KEY_COMPUTER_RECENT = "computer_recent_outcomes"
private const val KEY_IN_PROGRESS_OPPONENT = "in_progress_opponent"
private const val RECENT_OUTCOMES_SEPARATOR = ","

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
            recentOutcomes = decodeRecentOutcomes(prefs.getString(KEY_HUMAN_RECENT, null)),
        ),
        vsComputer = OpponentRecord(
            wins = prefs.getInt(KEY_COMPUTER_WINS, 0),
            losses = prefs.getInt(KEY_COMPUTER_LOSSES, 0),
            aborted = prefs.getInt(KEY_COMPUTER_ABORTED, 0),
            recentOutcomes = decodeRecentOutcomes(prefs.getString(KEY_COMPUTER_RECENT, null)),
        ),
    )

    override fun recordOutcome(opponent: OpponentKind, outcome: MatchOutcome) {
        val current = _stats.value
        val updated = current.recordFor(opponent).withOutcome(outcome)
        _stats.value = current.withRecord(opponent, updated)
        val keys = keysFor(opponent)
        prefs.edit()
            .putInt(keys.wins, updated.wins)
            .putInt(keys.losses, updated.losses)
            .putInt(keys.aborted, updated.aborted)
            .putString(keys.recent, encodeRecentOutcomes(updated.recentOutcomes))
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

    private data class PrefsKeys(val wins: String, val losses: String, val aborted: String, val recent: String)

    private fun keysFor(opponent: OpponentKind): PrefsKeys = when (opponent) {
        OpponentKind.HUMAN -> PrefsKeys(KEY_HUMAN_WINS, KEY_HUMAN_LOSSES, KEY_HUMAN_ABORTED, KEY_HUMAN_RECENT)
        OpponentKind.COMPUTER -> PrefsKeys(KEY_COMPUTER_WINS, KEY_COMPUTER_LOSSES, KEY_COMPUTER_ABORTED, KEY_COMPUTER_RECENT)
    }

    private fun encodeRecentOutcomes(outcomes: List<MatchOutcome>): String =
        outcomes.joinToString(RECENT_OUTCOMES_SEPARATOR) { it.name }

    private fun decodeRecentOutcomes(encoded: String?): List<MatchOutcome> =
        encoded
            ?.split(RECENT_OUTCOMES_SEPARATOR)
            ?.filter { it.isNotEmpty() }
            ?.mapNotNull { name -> runCatching { MatchOutcome.valueOf(name) }.getOrNull() }
            ?: emptyList()
}
