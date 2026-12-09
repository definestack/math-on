package com.mathtugofwar.app.ui.waiting

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.ui.critter.Critter
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.HomeButton

/** Neutral neckerchief color for the waiting animation, before any team color is assigned. */
private val WAITING_CRITTER_COLOR = Color.Gray

private val WAITING_CRITTER_SIZE = 72.dp

/**
 * Shown after this player has picked their difficulty but before the match starts, while the
 * other player is still picking. Neither side can pull until both are ready. [onHome] is this
 * screen's Home button, returning to the Lobby.
 */
@Composable
fun WaitingForOpponentScreen(onHome: () -> Unit = {}) {
    Box(modifier = Modifier.fillMaxSize()) {
        JungleBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BouncingWaitCritter()
            Text("Waiting for opponent…", style = MaterialTheme.typography.headlineSmall)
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

/** A single critter that bounces in an endless loop while the player waits. */
@Composable
private fun BouncingWaitCritter() {
    val transition = rememberInfiniteTransition(label = "wait-bounce")
    val bounce by transition.animateFloat(
        initialValue = 0f,
        targetValue = -16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "wait-bounce-offset",
    )
    Critter(
        animal = Animal.FOX,
        teamColor = WAITING_CRITTER_COLOR,
        modifier = Modifier
            .size(WAITING_CRITTER_SIZE)
            .offset(y = bounce.dp),
    )
}
