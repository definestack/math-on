package com.mathtugofwar.app.ui.critter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.domain.Animal

private val SHOWCASE_CRITTER_SIZE = 100.dp
private val SHOWCASE_CRITTER_COLOR = Color.Gray

/**
 * All eight [Animal]s at the same scale, in the same tug-of-war pulling pose, facing right,
 * against a plain white background -- docs/instruction.txt section 10's "Mandatory Visual
 * Validation" showcase. Not reachable from app navigation; this is a validation tool for
 * [CritterShowcasePreview] (open in Android Studio's design preview) or an ad hoc call from
 * `MainActivity` during development, not a permanent feature.
 */
@Composable
fun CritterShowcaseScreen(modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxSize(), color = Color.White) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Animal.entries.chunked(4).forEach { rowAnimals ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    rowAnimals.forEach { animal ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Critter(
                                animal = animal,
                                teamColor = SHOWCASE_CRITTER_COLOR,
                                leaning = true,
                                modifier = Modifier
                                    .size(SHOWCASE_CRITTER_SIZE)
                                    .testTag("showcase-$animal"),
                            )
                            Text(animal.name.lowercase().replaceFirstChar { it.uppercaseChar() })
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CritterShowcasePreview() {
    CritterShowcaseScreen()
}
