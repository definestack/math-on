package com.mathtugofwar.app.stats

import kotlinx.coroutines.flow.StateFlow

/**
 * Local persistence for match outcomes, split by [OpponentKind].
 *
 * The "match in progress" marker ([markMatchInProgress]/[clearMatchInProgress]/
 * [reconcileDanglingMatch]) exists to catch a match cut short by the app being killed outright
 * (not a deliberate Quit, not a clean Win/Loss, not even a detected dropped connection -- the
 * process just disappears): `Navigation.kt` sets the marker the moment a match starts and clears
 * it on every outcome it already knows how to record (Win, Loss, Quit, or a dropped connection
 * mid-match). If the marker is still set the next time the app starts, nothing cleared it in
 * between, so that match is retroactively counted as [MatchOutcome.ABORTED].
 */
interface StatsStore {
    val stats: StateFlow<MatchStats>

    fun recordOutcome(opponent: OpponentKind, outcome: MatchOutcome)

    /** Marks a match against [opponent] as in progress; call once, right when the match starts. */
    fun markMatchInProgress(opponent: OpponentKind)

    /** Clears the in-progress marker; call after any outcome (Win/Loss/Quit/dropped) is recorded. */
    fun clearMatchInProgress()

    /**
     * Call once, early in the app's lifetime. If the in-progress marker was left set by a
     * previous process that never got the chance to clear it, records that match as
     * [MatchOutcome.ABORTED] for the marked opponent and clears the marker. A no-op otherwise.
     */
    fun reconcileDanglingMatch()
}
