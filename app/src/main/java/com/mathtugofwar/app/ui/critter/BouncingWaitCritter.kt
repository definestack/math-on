package com.mathtugofwar.app.ui.critter

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.domain.Animal

/** Neutral neckerchief color for a waiting animation, before any team color is assigned. */
private val WAITING_CRITTER_COLOR = Color.Gray

private val WAITING_CRITTER_SIZE = 72.dp

/**
 * A single critter that bounces in an endless loop -- shared by every screen that waits on a peer
 * before a team color is assigned (pairing, and the pre-match handshake).
 */
@Composable
fun BouncingWaitCritter() {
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
