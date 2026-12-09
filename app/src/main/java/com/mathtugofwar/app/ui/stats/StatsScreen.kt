package com.mathtugofwar.app.ui.stats

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.stats.MatchStats
import com.mathtugofwar.app.stats.OpponentRecord
import com.mathtugofwar.app.ui.theme.CardWood
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.PlankPanel
import com.mathtugofwar.app.ui.theme.PlankText

/** Shows locally tracked Win/Loss/Aborted counts, split by opponent kind. Reachable from the Lobby. */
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
            // Centered like every other menu-style screen (Lobby, Result, RosterPick, etc.) --
            // this previously pinned its content to the top, the one outlier in the family.
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text("Stats", style = MaterialTheme.typography.headlineSmall)
            StatsSection(title = "vs Friends", record = stats.vsHuman, tag = "stats-vs-human")
            StatsSection(title = "vs Computer", record = stats.vsComputer, tag = "stats-vs-computer")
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

@Composable
private fun StatsSection(title: String, record: OpponentRecord, tag: String) {
    PlankPanel {
        Column(modifier = Modifier.fillMaxWidth().testTag(tag), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(text = "Wins: ${record.wins}", modifier = Modifier.weight(1f))
                StatTile(text = "Losses: ${record.losses}", modifier = Modifier.weight(1f))
                StatTile(text = "Aborted: ${record.aborted}", modifier = Modifier.weight(1f))
            }
        }
    }
}

/** A small rounded tile holding one stat line, grouping Wins/Losses/Aborted as a row of tiles. */
@Composable
private fun StatTile(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CardWood.copy(alpha = 0.6f))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = PlankText, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
    }
}
