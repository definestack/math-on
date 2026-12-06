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

/**
 * A denser jungle backdrop than [ForestBackground]: the same sky/ground gradient, but canopy
 * clusters in all four corners plus a thin band along the top edge, and a couple of hanging vines,
 * so the scene reads as a fuller jungle for screens that want more than [ForestBackground]'s flat
 * two-corner look (the difficulty picker, the splash screen).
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
