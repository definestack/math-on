package com.mathtugofwar.app.stats

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A [StatsStore] with no persistence, backed purely by an in-memory [MutableStateFlow]. Used as
 * [com.mathtugofwar.app.MathTugOfWarApp]'s default (previews, and any test that doesn't care about
 * surviving a restart) and directly in tests that do want to inspect recorded outcomes -- it needs
 * no Android `Context`, so it doubles as its own test double rather than needing a separate fake.
 */
class InMemoryStatsStore : StatsStore {

    private val _stats = MutableStateFlow(MatchStats())
    override val stats: StateFlow<MatchStats> = _stats.asStateFlow()

    private var inProgressOpponent: OpponentKind? = null

    override fun recordOutcome(opponent: OpponentKind, outcome: MatchOutcome) {
        val current = _stats.value
        _stats.value = current.withRecord(opponent, current.recordFor(opponent).withOutcome(outcome))
    }

    override fun markMatchInProgress(opponent: OpponentKind) {
        inProgressOpponent = opponent
    }

    override fun clearMatchInProgress() {
        inProgressOpponent = null
    }

    override fun reconcileDanglingMatch() {
        val opponent = inProgressOpponent ?: return
        inProgressOpponent = null
        recordOutcome(opponent, MatchOutcome.ABORTED)
    }
}
