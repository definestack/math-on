package com.mathtugofwar.app.ui.strength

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
import com.mathtugofwar.app.domain.ComputerStrength
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.PlankDark
import com.mathtugofwar.app.ui.theme.PlankText
import com.mathtugofwar.app.ui.theme.WoodCard

/**
 * Fixed per-strength card height: tall enough for the icon badge and a two-line description without
 * clipping, but kept compact -- a fixed height (rather than wrap-content) keeps each card's size
 * statically known up front, and the *total* height of three cards plus the heading must stay
 * within the screen's available space: letting this column grow taller than its viewport (with
 * the centered, scrollable Arrangement this screen uses) was observed to leave whatever overflows
 * measured but never placed (Compose laid it out with a real size but a zero/unset position),
 * silently breaking clicks on it.
 */
private val STRENGTH_CARD_HEIGHT = 72.dp

/**
 * Lets a player pick the computer opponent strength from the three [ComputerStrength]s.
 *
 * Tapping a card picks it immediately and calls [onPicked] -- there is no separate Confirm step,
 * since a card tap already is the confirming action and a second tap on top of it was just an
 * extra click. [onHome] is this screen's Home button, returning to the Lobby.
 */
@Composable
fun ComputerStrengthPickScreen(onPicked: (ComputerStrength) -> Unit, onHome: () -> Unit = {}) {
    // Tracked only so a tapped card shows its selected (gold-border) state for the brief moment
    // before onPicked navigates away, rather than for gating a Confirm button.
    var selected by remember { mutableStateOf<ComputerStrength?>(null) }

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
            Text("Choose the computer's strength", style = MaterialTheme.typography.headlineSmall)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ComputerStrength.entries.forEach { strength ->
                    val isSelected = strength == selected
                    WoodCard(
                        selected = isSelected,
                        onClick = {
                            selected = strength
                            onPicked(strength)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(STRENGTH_CARD_HEIGHT)
                            .testTag("strength-card-$strength"),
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
                                Text(strength.emoji, fontSize = 16.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strength.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    strength.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PlankText.copy(alpha = 0.85f),
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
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
