package com.mathtugofwar.app.ui.roster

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.ui.critter.Critter
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.WoodCard

// Four columns (two rows of 4 and 3) rather than two: with two columns, four stacked card rows
// plus the Confirm button do not all fit within a small device's viewport, which (confirmed by
// dumping the semantics tree in testing) collapses whatever is scrolled out of view to zero-size
// bounds and makes it untappable without an explicit scroll-into-view first. Four columns keeps
// the whole screen comfortably visible without scrolling on common phone sizes.
private const val GRID_COLUMNS = 4

// A fixed size (rather than Modifier.weight + Modifier.aspectRatio) is used deliberately: that
// combination is a known Compose pitfall where a Row/Column's intrinsic-measurement pass can
// disagree with its actual layout pass, producing cards whose reported bounds overlap a
// neighboring row. That exact overlap was reproduced here (confirmed by dumping the semantics
// tree): the single-item last row ended up positioned on top of the row above it, so tapping one
// card's test tag dispatched the click to a different animal's card underneath it.
private val CARD_SIZE = 64.dp

/** Neutral neckerchief color shown while picking, before a team color is assigned. */
private val UNASSIGNED_TEAM_COLOR = Color.Gray

// A mid-tone neutral rather than the near-white Parchment: Parchment leaves the near-white bunny
// (#FFF0DC) with almost no contrast against it, while this tone still contrasts against the
// card's brown background for every species -- a single uniform fix that doesn't depend on
// judging each species' closeness to the card color by eye.
private val CRITTER_BACKDROP = Color(0xFFD9D2C4)

/**
 * Lets a player pick their critter from all eight [Animal]s.
 *
 * Tapping a card picks it immediately and calls [onPicked] -- there is no separate Confirm step,
 * since a card tap already is the confirming action and a second tap on top of it was just an
 * extra click. [onBack] is called from the Home button, returning to the main menu -- there is
 * otherwise no way back from this screen.
 */
@Composable
fun RosterPickScreen(onPicked: (Animal) -> Unit, onBack: () -> Unit = {}) {
    // Tracked only so a tapped card shows its selected (gold-border) state for the brief moment
    // before onPicked navigates away, rather than for gating a Confirm button.
    var selected by remember { mutableStateOf<Animal?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        JungleBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Choose your animal", style = MaterialTheme.typography.headlineSmall)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Animal.entries.chunked(GRID_COLUMNS).forEach { rowAnimals ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        rowAnimals.forEach { animal ->
                            val isSelected = animal == selected
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                WoodCard(
                                    selected = isSelected,
                                    onClick = {
                                        selected = animal
                                        onPicked(animal)
                                    },
                                    modifier = Modifier
                                        .size(CARD_SIZE)
                                        .testTag("roster-card-$animal"),
                                ) {
                                    // A uniform light backdrop behind every critter, regardless of
                                    // species: guarantees contrast against the card's brown
                                    // background rather than relying on a per-species judgment call.
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(CRITTER_BACKDROP, CircleShape),
                                    ) {
                                        Critter(
                                            animal = animal,
                                            teamColor = UNASSIGNED_TEAM_COLOR,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                                Text(animal.name.lowercase().replaceFirstChar { it.uppercaseChar() })
                            }
                        }
                    }
                }
            }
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
