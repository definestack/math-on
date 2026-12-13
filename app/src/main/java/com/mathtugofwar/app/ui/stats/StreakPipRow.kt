package com.mathtugofwar.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.stats.MatchOutcome
import com.mathtugofwar.app.ui.theme.GuestTeamColor
import com.mathtugofwar.app.ui.theme.HostTeamColor
import com.mathtugofwar.app.ui.theme.RockColor
import com.mathtugofwar.app.ui.theme.RopeColor

/** Diameter of a single pip. */
private val PIP_SIZE = 10.dp

/**
 * A row of exactly 5 "pips" reading out an opponent's last-5 match outcomes (see
 * [com.mathtugofwar.app.stats.OpponentRecord.recentOutcomes]), oldest on the left and most recent
 * on the right. When fewer than 5 outcomes have been recorded yet, hollow placeholder pips fill
 * the gap on the left so the row always shows exactly 5 slots.
 */
@Composable
fun StreakPipRow(recentOutcomes: List<MatchOutcome>, modifier: Modifier = Modifier) {
    val slots: List<MatchOutcome?> =
        List(5 - recentOutcomes.size.coerceAtMost(5)) { null } + recentOutcomes.takeLast(5)
    Row(
        modifier = modifier.testTag("streak-pip-row"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        slots.forEach { outcome -> Pip(outcome) }
    }
}

/**
 * One slot in [StreakPipRow]: a solid colored circle for a recorded [outcome], or a hollow
 * outline circle when `null` (no history yet for that slot). Deliberately a single [Box] -- not
 * a [Box] wrapping another composable -- so this is the only semantics node this pip contributes
 * to the row.
 */
@Composable
private fun Pip(outcome: MatchOutcome?) {
    val (fillColor, description) = when (outcome) {
        MatchOutcome.WIN -> HostTeamColor to "Win"
        MatchOutcome.LOSS -> GuestTeamColor to "Loss"
        MatchOutcome.ABORTED -> RockColor to "Aborted"
        null -> null to "Empty"
    }
    val pipModifier = Modifier
        .size(PIP_SIZE)
        .semantics { contentDescription = description }
    Box(
        modifier = if (fillColor != null) {
            pipModifier.clip(CircleShape).background(fillColor)
        } else {
            pipModifier.border(width = 1.dp, color = RopeColor, shape = CircleShape)
        },
    )
}
