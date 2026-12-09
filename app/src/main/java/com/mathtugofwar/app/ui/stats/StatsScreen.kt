package com.mathtugofwar.app.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.PlankPanel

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
        Column(modifier = Modifier.fillMaxWidth().testTag(tag)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text("Wins: ${record.wins}")
            Text("Losses: ${record.losses}")
            Text("Aborted: ${record.aborted}")
        }
    }
}
