package com.mathtugofwar.app.ui.difficulty

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.PlankButton
import com.mathtugofwar.app.ui.theme.PlankDark
import com.mathtugofwar.app.ui.theme.PlankText
import com.mathtugofwar.app.ui.theme.WoodCard

/**
 * Fixed per-tier card height: tall enough for the icon badge and a two-line description without
 * clipping, but kept compact -- a fixed height (rather than wrap-content) keeps each card's size
 * statically known up front, and the *total* height of four cards plus the heading and Confirm
 * button must stay within the screen's available space: letting this column grow taller than its
 * viewport (with the centered, scrollable Arrangement this screen uses) was observed to leave
 * whatever overflows measured but never placed (Compose laid it out with a real size but a
 * zero/unset position), silently breaking clicks on it.
 */
private val TIER_CARD_HEIGHT = 72.dp

/**
 * Lets a player pick their match difficulty from the four [DifficultyTier]s.
 *
 * Selection is single-choice: tapping a card selects only that one, deselecting any previous
 * pick. "Confirm" is disabled until a pick is made, and calls [onPicked] with the selected
 * [DifficultyTier] when tapped. [onHome] is this screen's Home button, returning to the Lobby.
 */
@Composable
fun DifficultyPickScreen(onPicked: (DifficultyTier) -> Unit, onHome: () -> Unit = {}) {
    var selected by remember { mutableStateOf<DifficultyTier?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        JungleBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text("Choose your difficulty", style = MaterialTheme.typography.headlineSmall)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DifficultyTier.entries.forEach { tier ->
                    val isSelected = tier == selected
                    WoodCard(
                        selected = isSelected,
                        onClick = { selected = tier },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(TIER_CARD_HEIGHT)
                            .testTag("tier-card-$tier"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(PlankDark),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(tier.emoji, fontSize = 16.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(tier.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("· ${tier.ageHint}", fontSize = 12.sp)
                                }
                                Text(
                                    tier.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PlankText.copy(alpha = 0.85f),
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
            }

            PlankButton(
                onClick = { selected?.let(onPicked) },
                enabled = selected != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Confirm")
            }
        }
        HomeButton(
            onClick = onHome,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .testTag("home-button"),
        )
    }
}
