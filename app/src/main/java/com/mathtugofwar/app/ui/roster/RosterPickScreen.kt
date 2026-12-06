package com.mathtugofwar.app.ui.roster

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.critterShapeFor
import com.mathtugofwar.app.ui.critter.Critter
import com.mathtugofwar.app.ui.theme.ForestBackground
import com.mathtugofwar.app.ui.theme.PlankButton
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

/**
 * Lets a player pick their critter from all seven [Animal]s.
 *
 * Selection is single-choice: tapping a card selects only that one, deselecting any previous
 * pick. "Confirm" is disabled until a pick is made, and calls [onPicked] with the selected
 * [Animal] when tapped.
 */
@Composable
fun RosterPickScreen(onPicked: (Animal) -> Unit) {
    var selected by remember { mutableStateOf<Animal?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        ForestBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Animal.entries.chunked(GRID_COLUMNS).forEach { rowAnimals ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowAnimals.forEach { animal ->
                        val isSelected = animal == selected
                        WoodCard(
                            selected = isSelected,
                            onClick = { selected = animal },
                            modifier = Modifier
                                .size(CARD_SIZE)
                                .testTag("roster-card-$animal"),
                        ) {
                            Critter(
                                shape = critterShapeFor(animal, teamColor = UNASSIGNED_TEAM_COLOR),
                                modifier = Modifier.fillMaxSize(),
                            )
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
