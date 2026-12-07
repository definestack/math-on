package com.mathtugofwar.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

private val VineColor = Color(0xFF3E7D44)
private val PythonColor = Color(0xFF8FA33E)
private val PythonBellyColor = Color(0xFFD9C77A)
private val FlamingoColor = Color(0xFFF07EA0)
private val FlamingoAccentColor = Color(0xFF4A4A4A)

/**
 * A denser jungle backdrop than [ForestBackground]: the same sky/ground gradient, but canopy
 * clusters in all four corners plus a thin band along the top edge, a couple of hanging vines, a
 * python draped through the canopy, and a flamingo standing as background "audience", so the
 * scene reads as a fuller, livelier jungle for screens that want more than [ForestBackground]'s
 * flat two-corner look (the difficulty picker, the splash screen). All of it hand-drawn with
 * Canvas shapes, no image/vector assets, matching the rest of the app's art style; these critters
 * are background decoration only, not part of the roster of playable [com.mathtugofwar.app.domain.Animal]s.
 */
@Composable
fun JungleBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFCDEBC5), Color(0xFF9CCB86))))
        drawRect(
            color = Color(0xFF6E9E4F),
            topLeft = Offset(0f, size.height * 0.32f),
            size = Size(size.width, size.height * 0.68f),
        )
        drawCanopy(corner = Offset(0f, 0f))
        drawCanopy(corner = Offset(size.width, 0f))
        drawCanopy(corner = Offset(0f, size.height))
        drawCanopy(corner = Offset(size.width, size.height))
        drawTopCanopyBand()
        drawVine(x = size.width * 0.3f)
        drawVine(x = size.width * 0.7f)
        drawHangingPython(x = size.width * 0.5f)
        drawFlamingo(x = size.width * 0.88f)
    }
}

private fun DrawScope.drawCanopy(corner: Offset) {
    val leafColors = listOf(Color(0xFF2F5D2A), Color(0xFF3E7D44), Color(0xFF4F8F4A))
    val radius = size.minDimension * 0.16f
    val directionX = if (corner.x == 0f) 1f else -1f
    val directionY = if (corner.y == 0f) 1f else -1f
    listOf(
        Offset(0f, 0f),
        Offset(radius * 1.1f, radius * 0.2f),
        Offset(radius * 0.3f, radius * 1.0f),
    ).forEachIndexed { index, delta ->
        drawCircle(
            color = leafColors[index % leafColors.size],
            radius = radius,
            center = Offset(corner.x + directionX * delta.x, corner.y + directionY * delta.y),
        )
    }
}

/** A thin strip of extra leaf clusters along the top edge, between the two top corner canopies. */
private fun DrawScope.drawTopCanopyBand() {
    val leafColors = listOf(Color(0xFF2F5D2A), Color(0xFF3E7D44), Color(0xFF4F8F4A))
    val radius = size.minDimension * 0.08f
    val count = 5
    for (i in 1 until count) {
        val x = size.width * i / count
        drawCircle(color = leafColors[i % leafColors.size], radius = radius, center = Offset(x, radius * 0.6f))
    }
}

/** A single curved vine hanging from the top canopy band down into the scene. */
private fun DrawScope.drawVine(x: Float) {
    val path = Path().apply {
        moveTo(x, 0f)
        quadraticTo(x + size.width * 0.04f, size.height * 0.15f, x, size.height * 0.3f)
    }
    drawPath(path = path, color = VineColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
}

/** A python draped through the canopy in a loose S-curve, similar placement/feel to [drawVine]. */
private fun DrawScope.drawHangingPython(x: Float) {
    val bodyWidth = size.minDimension * 0.025f
    val path = Path().apply {
        moveTo(x, size.height * 0.04f)
        quadraticTo(x - size.width * 0.1f, size.height * 0.2f, x + size.width * 0.03f, size.height * 0.36f)
        quadraticTo(x + size.width * 0.14f, size.height * 0.5f, x - size.width * 0.02f, size.height * 0.62f)
    }
    drawPath(path = path, color = PythonColor, style = Stroke(width = bodyWidth, cap = StrokeCap.Round))
    drawPath(path = path, color = PythonBellyColor, style = Stroke(width = bodyWidth * 0.4f, cap = StrokeCap.Round))
    drawCircle(color = PythonColor, radius = bodyWidth * 0.8f, center = Offset(x, size.height * 0.04f))
}

/** A flamingo standing as background "audience", resting on one leg near the ground. */
private fun DrawScope.drawFlamingo(x: Float) {
    val groundY = size.height * 0.9f
    val legTopY = groundY - size.height * 0.1f
    drawLine(
        color = FlamingoAccentColor,
        start = Offset(x, legTopY),
        end = Offset(x, groundY),
        strokeWidth = size.minDimension * 0.012f,
        cap = StrokeCap.Round,
    )
    drawOval(
        color = FlamingoColor,
        topLeft = Offset(x - size.width * 0.03f, legTopY - size.height * 0.08f),
        size = Size(size.width * 0.07f, size.height * 0.08f),
    )
    val neck = Path().apply {
        moveTo(x + size.width * 0.02f, legTopY - size.height * 0.06f)
        quadraticTo(x + size.width * 0.055f, legTopY - size.height * 0.15f, x + size.width * 0.03f, legTopY - size.height * 0.2f)
    }
    drawPath(path = neck, color = FlamingoColor, style = Stroke(width = size.minDimension * 0.014f, cap = StrokeCap.Round))
    drawCircle(
        color = FlamingoColor,
        radius = size.minDimension * 0.016f,
        center = Offset(x + size.width * 0.03f, legTopY - size.height * 0.2f),
    )
    drawLine(
        color = FlamingoAccentColor,
        start = Offset(x + size.width * 0.035f, legTopY - size.height * 0.2f),
        end = Offset(x + size.width * 0.06f, legTopY - size.height * 0.195f),
        strokeWidth = size.minDimension * 0.01f,
        cap = StrokeCap.Round,
    )
}
