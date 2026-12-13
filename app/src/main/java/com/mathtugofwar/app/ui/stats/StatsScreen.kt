package com.mathtugofwar.app.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.stats.MatchStats
import com.mathtugofwar.app.stats.OpponentRecord
import com.mathtugofwar.app.stats.total
import com.mathtugofwar.app.ui.theme.ComputerGlyph
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.PeopleGlyph
import com.mathtugofwar.app.ui.theme.PlankText
import com.mathtugofwar.app.ui.theme.WoodText
import com.mathtugofwar.app.ui.theme.woodenPlank

/**
 * Shows locally tracked match stats as two always-visible scorecards, one per opponent kind
 * ("vs Friends"/"vs Computer") -- no tab to tap, both are shown stacked at once. Each scorecard
 * shows a proportional win/loss/aborted [OutcomeBar] and a last-5-games [StreakPipRow]. Reachable
 * from the Lobby.
 */
@Composable
fun StatsScreen(stats: MatchStats, onBack: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        JungleBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Stats", style = MaterialTheme.typography.headlineSmall, color = WoodText)
            ScoreCard(
                glyph = { PeopleGlyph(color = PlankText) },
                label = "vs Friends",
                record = stats.vsHuman,
                testTag = "stats-card-human",
            )
            ScoreCard(
                glyph = { ComputerGlyph(color = PlankText) },
                label = "vs Computer",
                record = stats.vsComputer,
                testTag = "stats-card-computer",
            )
        }
        HomeButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .testTag("home-button"),
        )
    }
}

/**
 * One opponent's scorecard: a wood-plank card with a header row ([glyph] + [label], and the
 * record's total games count trailing), an [OutcomeBar], and a "Last 5" [StreakPipRow].
 */
@Composable
private fun ScoreCard(
    glyph: @Composable () -> Unit,
    label: String,
    record: OpponentRecord,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .woodenPlank()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            glyph()
            Text(label, color = PlankText, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            val gamesLabel = if (record.total == 1) "1 game" else "${record.total} games"
            Text(gamesLabel, color = PlankText)
        }
        OutcomeBar(record)
        Text("Last 5", color = PlankText, fontWeight = FontWeight.Bold)
        StreakPipRow(record.recentOutcomes)
    }
}
