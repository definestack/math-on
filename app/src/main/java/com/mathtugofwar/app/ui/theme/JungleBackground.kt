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

private val SkyGlow = Color(0xFFEFF8DE)
private val SkyMid = Color(0xFFC9E6AF)
private val SkyEdge = Color(0xFF93C476)
private val MistyTree = Color(0xFFABD494)
private val GrassFar = Color(0xFF8DBD5C)
private val GrassNear = Color(0xFF6B9E49)
private val GrassHighlight = Color(0xFFC3DE86)
private val BushDeep = Color(0xFF2F5D2A)
private val BushMid = Color(0xFF3E7D44)
private val BushBright = Color(0xFF6FAE4C)
private val BushHighlight = Color(0xFFA7D65A)
private val TrunkColor = Color(0xFF8A5A2F)
private val TrunkShadow = Color(0xFF6B4423)
private val VineColor = Color(0xFF3E7D44)
private val RockColor = Color(0xFF9FA29B)
private val RockShadow = Color(0xFF7D817A)

/**
 * A lush jungle-clearing backdrop recreated (as hand-drawn Canvas shapes, not an image asset)
 * from docs/sample-ui/background.png: tall canopy trees arch in from the top corners with
 * hanging vines, a soft misty glow lights the clearing overhead, leafy bushes and rocks sit in
 * every corner, and the grassy floor carries a gentle sunlit patch. Used as the backdrop for the
 * splash screen and the difficulty-picker flow, matching the rest of the app's art style.
 */
@Composable
fun JungleBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawSky()
        drawMistyTreeLine()
        drawGrassFloor()
        drawArchingCanopy(directionX = 1f)
        drawArchingCanopy(directionX = -1f)
        drawCornerBush(anchor = Offset(0f, size.height * 0.64f), directionX = 1f, scale = 0.6f)
        drawCornerBush(anchor = Offset(size.width, size.height * 0.7f), directionX = -1f, scale = 0.55f)
        drawRock(center = Offset(size.width * 0.1f, size.height * 0.95f), radius = size.minDimension * 0.05f)
        drawRock(center = Offset(size.width * 0.87f, size.height * 0.91f), radius = size.minDimension * 0.042f)
        drawCornerBush(anchor = Offset(0f, size.height), directionX = 1f, scale = 1.05f)
        drawCornerBush(anchor = Offset(size.width, size.height), directionX = -1f, scale = 1f)
    }
}

/** Soft radial glow brightest in the upper clearing, darkening toward the leafy edges. */
private fun DrawScope.drawSky() {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(SkyGlow, SkyMid, SkyEdge),
            center = Offset(size.width * 0.5f, size.height * 0.28f),
            radius = size.maxDimension * 0.65f,
        ),
    )
}

/** Faint distant trunks plus a low bush line knitting the background together above the grass. */
private fun DrawScope.drawMistyTreeLine() {
    val baseY = size.height * 0.56f
    val trunkTops = listOf(0.18f to 0.3f, 0.3f to 0.22f, 0.72f to 0.24f, 0.84f to 0.32f)
    trunkTops.forEach { (xFrac, topFrac) ->
        val x = size.width * xFrac
        drawLine(
            color = MistyTree.copy(alpha = 0.55f),
            start = Offset(x, baseY),
            end = Offset(x, size.height * topFrac),
            strokeWidth = size.minDimension * 0.02f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = MistyTree.copy(alpha = 0.55f),
            radius = size.minDimension * 0.11f,
            center = Offset(x, size.height * topFrac),
        )
    }
    drawRect(
        color = BushMid.copy(alpha = 0.35f),
        topLeft = Offset(0f, baseY),
        size = Size(size.width, size.height * 0.06f),
    )
}

/** Grassy floor: a near/far gradient plus a soft sunlit patch, matching the reference image. */
private fun DrawScope.drawGrassFloor() {
    val groundTop = size.height * 0.6f
    drawRect(
        brush = Brush.verticalGradient(colors = listOf(GrassFar, GrassNear)),
        topLeft = Offset(0f, groundTop),
        size = Size(size.width, size.height - groundTop),
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(GrassHighlight.copy(alpha = 0.55f), GrassHighlight.copy(alpha = 0f)),
            center = Offset(size.width * 0.42f, size.height * 0.72f),
            radius = size.width * 0.55f,
        ),
        topLeft = Offset(-size.width * 0.2f, size.height * 0.6f),
        size = Size(size.width * 1.3f, size.height * 0.35f),
    )
}

/**
 * One side of the arching canopy: a curved trunk rising from the corner plus a cluster of
 * overlapping leaf clumps draping across the top edge, with vines hanging into the clearing.
 * Mirrored for the opposite corner via [directionX] -- see the Compose Canvas Illustration
 * skill's "reflect the coordinate space, not the rendered layer" guidance.
 */
private fun DrawScope.drawArchingCanopy(directionX: Float) {
    val originX = if (directionX > 0) 0f else size.width
    val w = size.width
    val h = size.height

    val trunkPath = Path().apply {
        moveTo(originX + directionX * w * 0.02f, h * 0.42f)
        quadraticTo(
            originX + directionX * w * 0.1f, h * 0.22f,
            originX + directionX * w * 0.14f, h * 0.02f,
        )
    }
    drawPath(trunkPath, color = TrunkShadow, style = Stroke(width = w * 0.05f, cap = StrokeCap.Round))
    drawPath(trunkPath, color = TrunkColor, style = Stroke(width = w * 0.035f, cap = StrokeCap.Round))

    data class Clump(val dx: Float, val dy: Float, val r: Float, val color: Color)
    val clumps = listOf(
        Clump(0.02f, 0.03f, 0.17f, BushDeep),
        Clump(0.14f, 0.0f, 0.15f, BushMid),
        Clump(0.26f, 0.05f, 0.14f, BushDeep),
        Clump(0.1f, 0.14f, 0.13f, BushBright),
        Clump(0.34f, 0.12f, 0.12f, BushMid),
        Clump(0.4f, 0.03f, 0.11f, BushDeep),
        Clump(0.02f, 0.18f, 0.1f, BushBright),
    )
    clumps.forEach { clump ->
        drawCircle(
            color = clump.color,
            radius = size.minDimension * clump.r,
            center = Offset(originX + directionX * w * clump.dx, h * clump.dy),
        )
    }

    val vineStartX = originX + directionX * w * 0.3f
    listOf(0f to 0.26f, 0.05f to 0.2f).forEach { (dyStart, length) ->
        val vinePath = Path().apply {
            moveTo(vineStartX, h * (0.1f + dyStart))
            quadraticTo(
                vineStartX + directionX * w * 0.03f, h * (0.1f + dyStart + length * 0.6f),
                vineStartX - directionX * w * 0.01f, h * (0.1f + dyStart + length),
            )
        }
        drawPath(vinePath, color = VineColor, style = Stroke(width = w * 0.006f, cap = StrokeCap.Round))
        drawLeafPair(
            at = Offset(vineStartX + directionX * w * 0.015f, h * (0.1f + dyStart + length * 0.75f)),
            directionX = directionX,
            leafSize = size.minDimension * 0.035f,
        )
    }
}

/** A tiny two-point leaf accent, used along hanging vines. */
private fun DrawScope.drawLeafPair(at: Offset, directionX: Float, leafSize: Float) {
    val leaf = Path().apply {
        moveTo(at.x, at.y)
        quadraticTo(at.x + directionX * leafSize, at.y - leafSize * 0.4f, at.x + directionX * leafSize * 1.3f, at.y)
        quadraticTo(at.x + directionX * leafSize, at.y + leafSize * 0.4f, at.x, at.y)
        close()
    }
    drawPath(leaf, color = BushBright)
}

/**
 * A leafy bush cluster anchored at a point and fanning inward/upward -- used for every corner
 * (and the two mid-edge clusters) by mirroring [directionX], the same pattern [drawArchingCanopy]
 * uses, instead of four separate hand-authored bushes.
 */
private fun DrawScope.drawCornerBush(anchor: Offset, directionX: Float, scale: Float) {
    val unit = size.minDimension * 0.16f * scale

    data class Clump(val dx: Float, val dy: Float, val r: Float, val color: Color)
    val clumps = listOf(
        Clump(0.3f, 0.5f, 0.55f, BushDeep),
        Clump(0.9f, 0.4f, 0.5f, BushMid),
        Clump(0.15f, 0.15f, 0.42f, BushMid),
        Clump(1.3f, 0.15f, 0.4f, BushDeep),
    )
    clumps.forEach { clump ->
        drawCircle(
            color = clump.color,
            radius = unit * clump.r,
            center = Offset(anchor.x + directionX * unit * clump.dx, anchor.y - unit * clump.dy),
        )
    }

    val blades = listOf(0.1f to 1.5f, 0.55f to 1.9f, 1.0f to 1.6f, 1.4f to 1.3f)
    blades.forEachIndexed { index, (dx, bladeHeight) ->
        drawBlade(
            base = Offset(anchor.x + directionX * unit * dx, anchor.y),
            directionX = directionX,
            length = unit * bladeHeight,
            width = unit * 0.22f,
            color = if (index % 2 == 0) BushHighlight else BushBright,
        )
    }
}

/** A single pointed grass/leaf blade, curving slightly toward [directionX] as it rises. */
private fun DrawScope.drawBlade(base: Offset, directionX: Float, length: Float, width: Float, color: Color) {
    val tipX = base.x + directionX * length * 0.15f
    val tipY = base.y - length
    val path = Path().apply {
        moveTo(base.x - width / 2f, base.y)
        quadraticTo(base.x + directionX * length * 0.05f, base.y - length * 0.5f, tipX, tipY)
        quadraticTo(base.x + directionX * length * 0.25f, base.y - length * 0.5f, base.x + width / 2f, base.y)
        close()
    }
    drawPath(path, color = color)
}

/** A small rounded rock, tucked beside the ground-level bushes. */
private fun DrawScope.drawRock(center: Offset, radius: Float) {
    drawOval(
        color = RockShadow,
        topLeft = Offset(center.x - radius, center.y - radius * 0.75f),
        size = Size(radius * 2f, radius * 1.5f),
    )
    drawOval(
        color = RockColor,
        topLeft = Offset(center.x - radius * 0.85f, center.y - radius * 0.95f),
        size = Size(radius * 1.7f, radius * 1.3f),
    )
}
