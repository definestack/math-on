package com.mathtugofwar.app.ui.result

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.EyeStyle
import com.mathtugofwar.app.ui.critter.Critter
import com.mathtugofwar.app.ui.theme.ForestBackground
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.PlankButton

/** Neckerchief color for the celebrating/consoling trio shown on the result screen. */
private val RESULT_TEAM_COLOR = Color(0xFFD99A2B)

private val CRITTER_SIZE = 72.dp

/**
 * Shown after a match ends. [didWin] decides which of two fixed copy decks, button labels, and
 * celebration details (confetti, trophy, star-eyed critters) are shown; [teamName] and [animal]
 * fill in the banner/subtext templates.
 *
 * [onHome] is this screen's Home button (there was previously no way back to the Lobby from here
 * except "Play Again"/"Choose New Team", both of which stay inside a match flow).
 */
@Composable
fun ResultScreen(
    didWin: Boolean,
    teamName: String,
    animal: Animal,
    onPlayAgain: () -> Unit,
    onChooseNewTeam: () -> Unit,
    onHome: () -> Unit = {},
) {
    val species = animal.name.lowercase().replaceFirstChar { it.uppercaseChar() }

    Box(modifier = Modifier.fillMaxSize()) {
        ForestBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (didWin) {
                Text("🏆", fontSize = 48.sp)
                Confetti()
            }

            Text(
                text = if (didWin) {
                    "🎉 Team $teamName Wins! 🎉"
                } else {
                    "Good game! So close, Team $teamName"
                },
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (didWin) {
                    "$species squad pulled it all the way across!"
                } else {
                    "$species squad put up a real fight — rematch?"
                },
                textAlign = TextAlign.Center,
            )

            CelebratingTrio(animal = animal, didWin = didWin)

            PlankButton(
                onClick = onPlayAgain,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (didWin) "Play Again" else "Rematch")
            }
            PlankButton(
                onClick = onChooseNewTeam,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Choose New Team")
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

/** The trio of critters cheering (winner, star eyes) or consoling each other (loser, normal eyes). */
@Composable
private fun CelebratingTrio(animal: Animal, didWin: Boolean) {
    val eyeStyle = if (didWin) EyeStyle.STAR else EyeStyle.NORMAL

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(3) {
            BouncingCritter(animal = animal, teamColor = RESULT_TEAM_COLOR, eyeStyle = eyeStyle)
        }
    }
}

/** A single critter that bounces once when it first appears. */
@Composable
private fun BouncingCritter(animal: Animal, teamColor: Color, eyeStyle: EyeStyle) {
    val bounce = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        bounce.animateTo(-10f, animationSpec = tween(200))
        bounce.animateTo(0f, animationSpec = tween(200))
    }
    Critter(
        animal = animal,
        teamColor = teamColor,
        eyeStyle = eyeStyle,
        leaning = false,
        modifier = Modifier
            .size(CRITTER_SIZE)
            .offset(y = bounce.value.dp),
    )
}

/** A row of falling-leaf confetti, shown only on the winner branch. */
@Composable
private fun Confetti() {
    val fall = remember { Animatable(-16f) }
    LaunchedEffect(Unit) {
        fall.animateTo(64f, animationSpec = tween(900))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .testTag("confetti"),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        repeat(5) {
            Text("🍃", modifier = Modifier.offset(y = fall.value.dp))
        }
    }
}
