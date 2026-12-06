package com.mathtugofwar.app.ui.difficulty

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.ui.theme.ForestBackground
import com.mathtugofwar.app.ui.theme.PlankButton
import com.mathtugofwar.app.ui.theme.WoodCard

// A fixed size (rather than Modifier.weight + Modifier.aspectRatio) is used deliberately: that
// combination is a known Compose pitfall where a Row/Column's intrinsic-measurement pass can
// disagree with its actual layout pass, producing cards whose reported bounds overlap a
// neighboring card (reproduced and documented while building RosterPickScreen, where it made
// tapping one card's test tag dispatch the click to a different card underneath it). With only
// four tiers, a single non-wrapping Row of fixed-size cards sidesteps that measurement ambiguity
// structurally.
private val CARD_WIDTH = 72.dp

/**
 * Lets a player pick their match difficulty from the four [DifficultyTier]s.
 *
 * Selection is single-choice: tapping a card selects only that one, deselecting any previous
 * pick. "Confirm" is disabled until a pick is made, and calls [onPicked] with the selected
 * [DifficultyTier] when tapped.
 */
@Composable
fun DifficultyPickScreen(onPicked: (DifficultyTier) -> Unit) {
    var selected by remember { mutableStateOf<DifficultyTier?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        ForestBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DifficultyTier.entries.forEach { tier ->
                    val isSelected = tier == selected
                    WoodCard(
                        selected = isSelected,
                        onClick = { selected = tier },
                        modifier = Modifier
                            .width(CARD_WIDTH)
                            .testTag("tier-card-$tier"),
                    ) {
                        Column {
                            Text(tier.emoji)
                            Text(tier.displayName)
                            Text(tier.ageHint)
                        }
                    }
                }
            }

            PlankButton(
                onClick = { selected?.let(onPicked) },
                enabled = selected != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
            ) {
                Text("Confirm")
            }
        }
    }
}
