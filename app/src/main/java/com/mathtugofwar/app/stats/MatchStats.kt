package com.mathtugofwar.app.stats

/** How one match ended: a clean win/loss, or deliberately/accidentally cut short. */
enum class MatchOutcome { WIN, LOSS, ABORTED }

/** Which kind of opponent a match's outcome is recorded against -- see [StatsStore]. */
enum class OpponentKind { HUMAN, COMPUTER }

/** Running Win/Loss/Aborted counts against one [OpponentKind]. */
data class OpponentRecord(
    val wins: Int = 0,
    val losses: Int = 0,
    val aborted: Int = 0,
    val recentOutcomes: List<MatchOutcome> = emptyList(),
)

/**
 * All locally tracked match stats, split by opponent kind: every physical human opponent is
 * clubbed together into [vsHuman], while [vsComputer] tracks Play vs Computer separately.
 */
data class MatchStats(
    val vsHuman: OpponentRecord = OpponentRecord(),
    val vsComputer: OpponentRecord = OpponentRecord(),
)

/** Total games tallied in [this] record, across all three outcomes. */
val OpponentRecord.total: Int get() = wins + losses + aborted

/** [count] as a whole-number percentage of [this] record's [total], or 0 when no games are tallied. */
fun OpponentRecord.percentOf(count: Int): Int = if (total == 0) 0 else Math.round(count * 100f / total)

/** [this] with one more [outcome] tallied. */
fun OpponentRecord.withOutcome(outcome: MatchOutcome): OpponentRecord = when (outcome) {
    MatchOutcome.WIN -> copy(wins = wins + 1, recentOutcomes = (recentOutcomes + outcome).takeLast(5))
    MatchOutcome.LOSS -> copy(losses = losses + 1, recentOutcomes = (recentOutcomes + outcome).takeLast(5))
    MatchOutcome.ABORTED -> copy(aborted = aborted + 1, recentOutcomes = (recentOutcomes + outcome).takeLast(5))
}

/** [this] with [opponent]'s record read out, for updating just that side. */
fun MatchStats.recordFor(opponent: OpponentKind): OpponentRecord = when (opponent) {
    OpponentKind.HUMAN -> vsHuman
    OpponentKind.COMPUTER -> vsComputer
}

/** [this] with [opponent]'s record replaced by [record]. */
fun MatchStats.withRecord(opponent: OpponentKind, record: OpponentRecord): MatchStats = when (opponent) {
    OpponentKind.HUMAN -> copy(vsHuman = record)
    OpponentKind.COMPUTER -> copy(vsComputer = record)
}
