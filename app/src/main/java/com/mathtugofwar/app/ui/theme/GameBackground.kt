package com.mathtugofwar.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Fallback fraction of the screen height where the clearing's grass floor begins in
 * [GameBackground], used only for the first frame before `GameScreen` has measured where its
 * rope/critter scene actually lands (see [GameBackground]'s `groundTopFraction` parameter).
 */
private const val DEFAULT_GROUND_TOP_FRACTION = 0.4f

/**
 * The backdrop for [com.mathtugofwar.app.ui.game.GameScreen] only: the same hand-drawn jungle-clearing
 * style as [JungleBackground] (shared leaf-clump/rock/canopy primitives, so it still reads as the
 * same forest), but with its grass floor raised to [groundTopFraction] -- wherever the tug-of-war
 * trios actually render, as measured and passed down by `GameScreen` -- instead of hugging the
 * bottom edge like [JungleBackground]'s fixed 0.6 horizon does. A fixed fraction here would only
 * ever match one specific screen size/density/font-scale combination (it was tuned against one
 * emulator and still looked right there, but left the critters floating above the horizon on a
 * real device with different proportions); measuring the actual rendered position instead makes
 * this correct on every device. A short run of canopy still arches in from the top, and a couple
 * of ground-level tufts/rocks sit right under the rope's fixed anchor points so each trio reads as
 * planted on the clearing floor, not floating against sky.
 */
@Composable
fun GameBackground(modifier: Modifier = Modifier, groundTopFraction: Float = DEFAULT_GROUND_TOP_FRACTION) {
    Canvas(modifier = modifier) {
        drawSky()
        drawMistyTreeLine(baseYFraction = groundTopFraction * 0.9f)
        drawClearingFloor(groundTopFraction)
        drawArchingCanopy(directionX = 1f)
        drawArchingCanopy(directionX = -1f)
        drawRock(center = Offset(size.width * 0.08f, size.height * (groundTopFraction + 0.03f)), radius = size.minDimension * 0.045f)
        drawRock(center = Offset(size.width * 0.9f, size.height * (groundTopFraction + 0.045f)), radius = size.minDimension * 0.04f)
        drawCornerBush(anchor = Offset(0f, size.height), directionX = 1f, scale = 0.85f)
        drawCornerBush(anchor = Offset(size.width, size.height), directionX = -1f, scale = 0.8f)
    }
}

/**
 * The clearing's ground, raised to [groundTopFraction]: a near/far grass gradient, a sunlit
 * patch, and a scatter of grass tufts -- the same elements [JungleBackground]'s floor uses, just
 * proportioned against the smaller strip of height below the new horizon instead of the bottom
 * 40%. Unlike [JungleBackground], no row of leaf clumps straddles the seam: a bush line sitting
 * right behind the critters reads as a cluster of round bushes they're perched on top of, not a
 * continuous floor, so the sky/grass edge is left as a plain horizon line instead -- it's that
 * horizon, with ground clearly extending past the critters on both sides, that sells "standing on
 * the ground" rather than "floating."
 */
private fun DrawScope.drawClearingFloor(groundTopFraction: Float) {
    val groundTop = size.height * groundTopFraction
    val groundHeight = size.height - groundTop

    drawRect(
        brush = Brush.verticalGradient(colors = listOf(GrassFar, GrassNear)),
        topLeft = Offset(0f, groundTop),
        size = Size(size.width, groundHeight),
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(GrassHighlight.copy(alpha = 0.55f), GrassHighlight.copy(alpha = 0f)),
            center = Offset(size.width * 0.42f, groundTop + groundHeight * 0.3f),
            radius = size.width * 0.55f,
        ),
        topLeft = Offset(-size.width * 0.2f, groundTop),
        size = Size(size.width * 1.3f, groundHeight * 0.875f),
    )

    listOf(0.1f to 0.1f, 0.2f to 0.22f, 0.78f to 0.14f, 0.88f to 0.26f, 0.5f to 0.18f).forEach { (xFrac, relY) ->
        drawSimpleBlade(
            base = Offset(size.width * xFrac, groundTop + groundHeight * relY),
            directionX = if (xFrac < 0.5f) 1f else -1f,
            length = size.minDimension * 0.022f,
            width = size.minDimension * 0.0055f,
            color = GrassFar,
        )
    }
}
