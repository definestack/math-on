package com.mathtugofwar.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.stats.OpponentRecord
import com.mathtugofwar.app.stats.percentOf
import com.mathtugofwar.app.stats.total
import com.mathtugofwar.app.ui.theme.GuestTeamColor
import com.mathtugofwar.app.ui.theme.HostTeamColor
import com.mathtugofwar.app.ui.theme.PlankText
import com.mathtugofwar.app.ui.theme.RockColor

/** Height of the pill-shaped bar itself, not counting the legend row below it. */
private val BAR_HEIGHT = 18.dp

/**
 * A proportional win/loss/aborted bar for one [OpponentRecord], with a colored-dot legend below
 * it reading out each outcome's percentage. Meant to be placed inside a wood-plank card by the
 * caller (see Stats screen scorecards) -- this composable only draws the bar and legend, not a
 * card background of its own.
 *
 * When [OpponentRecord.total] is zero, the bar shows one flat neutral segment and the legend
 * reads "No games yet" instead of three percentages.
 */
@Composable
fun OutcomeBar(record: OpponentRecord, modifier: Modifier = Modifier) {
    Column(modifier = modifier.testTag("outcome-bar"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (record.total == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BAR_HEIGHT)
                    .clip(RoundedCornerShape(BAR_HEIGHT / 2))
                    .background(PlankText.copy(alpha = 0.25f)),
            )
            Text("No games yet", color = PlankText)
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BAR_HEIGHT)
                    .clip(RoundedCornerShape(BAR_HEIGHT / 2)),
            ) {
                if (record.wins > 0) {
                    Box(modifier = Modifier.weight(record.wins.toFloat()).fillMaxHeight().background(HostTeamColor))
                }
                if (record.losses > 0) {
                    Box(modifier = Modifier.weight(record.losses.toFloat()).fillMaxHeight().background(GuestTeamColor))
                }
                if (record.aborted > 0) {
                    Box(modifier = Modifier.weight(record.aborted.toFloat()).fillMaxHeight().background(RockColor))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendEntry(color = HostTeamColor, text = "Win ${record.percentOf(record.wins)}%")
                LegendEntry(color = GuestTeamColor, text = "Loss ${record.percentOf(record.losses)}%")
                LegendEntry(color = RockColor, text = "Abort ${record.percentOf(record.aborted)}%")
            }
        }
    }
}

/** One "colored dot + label" entry in [OutcomeBar]'s legend row. */
@Composable
private fun LegendEntry(color: Color, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text, color = PlankText, style = MaterialTheme.typography.labelSmall)
    }
}
