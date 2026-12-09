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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SkyGlow = Color(0xFFF2FAE3)
private val SkyMid = Color(0xFFCDE8B4)
private val SkyEdge = Color(0xFF93C476)
private val MistyTree = Color(0xFFABD494)
private val GrassFar = Color(0xFF8DBD5C)
private val GrassNear = Color(0xFF5E9442)
private val GrassHighlight = Color(0xFFC9E08A)
private val BushDeep = Color(0xFF2B5726)
private val BushMid = Color(0xFF3E7D44)
private val BushBright = Color(0xFF6FAE4C)
private val BushHighlight = Color(0xFFA7D65A)
private val VeinHighlight = Color(0xFFD4EC8E)
private val TrunkColor = Color(0xFF8A5A2F)
private val TrunkShadow = Color(0xFF6B4423)
private val TrunkHighlight = Color(0xFFB07A45)
private val VineColor = Color(0xFF3E7D44)
private val RockColor = Color(0xFFADAFA6)
private val RockShadow = Color(0xFF787C72)
private val RockHighlight = Color(0xFFC9CBC1)

/**
 * A lush jungle-clearing backdrop recreated (as hand-drawn Canvas shapes, not an image asset)
 * from docs/sample-ui/background.png: tall canopy trees arch in from the top corners with curling
 * vines, a soft misty glow lights the clearing overhead, shaded bush/rock clusters sit in every
 * corner, and the grassy floor carries a gentle sunlit patch. Every leaf clump and rock is given a
 * highlight/shadow two-tone (via [drawLeafClump] and [drawRock]'s gradients) rather than a flat
 * fill, since that shading -- not the silhouette shapes themselves -- is most of what makes the
 * reference art read as "illustrated" instead of "flat cartoon." Used as the backdrop for the
 * splash screen and the difficulty-picker flow.
 */
@Composable
fun JungleBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawSky()
        drawMistyTreeLine()
        drawGrassFloor()
        drawBushHorizon()
        drawArchingCanopy(directionX = 1f)
        drawArchingCanopy(directionX = -1f)
        drawCornerBush(anchor = Offset(0f, size.height * 0.64f), directionX = 1f, scale = 0.6f)
        drawCornerBush(anchor = Offset(size.width, size.height * 0.7f), directionX = -1f, scale = 0.55f)
        drawRock(center = Offset(size.width * 0.1f, size.height * 0.95f), radius = size.minDimension * 0.065f)
        drawRock(center = Offset(size.width * 0.87f, size.height * 0.9f), radius = size.minDimension * 0.055f)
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

/** Faint distant trunks fading into the mist -- pure background depth, no hard edges. */
private fun DrawScope.drawMistyTreeLine() {
    val baseY = size.height * 0.56f
    val trees = listOf(Triple(0.14f, 0.3f, 0.12f), Triple(0.32f, 0.22f, 0.09f), Triple(0.7f, 0.2f, 0.1f), Triple(0.86f, 0.3f, 0.11f))
    trees.forEach { (xFrac, topFrac, r) ->
        val x = size.width * xFrac
        val topY = size.height * topFrac
        drawLine(
            color = MistyTree.copy(alpha = 0.5f),
            start = Offset(x, baseY),
            end = Offset(x, topY),
            strokeWidth = size.minDimension * 0.022f,
            cap = StrokeCap.Round,
        )
        drawCircle(color = MistyTree.copy(alpha = 0.5f), radius = size.minDimension * r, center = Offset(x, topY))
    }
}

/** Grassy floor: a near/far gradient plus a soft sunlit patch and a few tiny grass tufts. */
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
    listOf(0.08f to 0.78f, 0.22f to 0.86f, 0.6f to 0.8f, 0.78f to 0.9f, 0.45f to 0.95f).forEach { (xFrac, yFrac) ->
        drawSimpleBlade(
            base = Offset(size.width * xFrac, size.height * yFrac),
            directionX = if (xFrac < 0.5f) 1f else -1f,
            length = size.minDimension * 0.025f,
            width = size.minDimension * 0.006f,
            color = GrassFar,
        )
    }
}

/**
 * A row of shaded leaf clumps straddling the sky/grass seam, standing in for the reference
 * image's dense bush line. Drawn as irregular overlapping blobs *on top of* both the sky and the
 * grass (rather than a single flat-colored rect sandwiched between them) so the boundary reads as
 * foliage instead of leaving a hard, rectangular seam across the scene.
 */
private fun DrawScope.drawBushHorizon() {
    val y = size.height * 0.595f
    val count = 7
    for (i in 0 until count) {
        val x = size.width * (i + 0.5f) / count
        val r = size.minDimension * (0.075f + 0.02f * (i % 3))
        drawLeafClump(
            center = Offset(x, y),
            radiusX = r * 1.3f,
            radiusY = r,
            base = if (i % 2 == 0) BushDeep else BushMid,
            highlight = BushBright,
        )
    }
}

/**
 * A puffy leaf cluster shaded like a lit sphere: an off-center radial gradient from [highlight] to
 * [base] stands in for a painted highlight/shadow pass, which is what makes clumps of these read
 * as foliage instead of flat bubbles. Reused for the canopy, the horizon bushes, and every corner
 * bush so the whole scene shares one consistent "leaf" look.
 */
private fun DrawScope.drawLeafClump(center: Offset, radiusX: Float, radiusY: Float, base: Color, highlight: Color) {
    drawOval(
        color = base,
        topLeft = Offset(center.x - radiusX, center.y - radiusY),
        size = Size(radiusX * 2f, radiusY * 2f),
    )
    val hx = radiusX * 0.6f
    val hy = radiusY * 0.52f
    val hCenter = Offset(center.x - radiusX * 0.3f, center.y - radiusY * 0.3f)
    drawOval(
        color = highlight.copy(alpha = 0.8f),
        topLeft = Offset(hCenter.x - hx, hCenter.y - hy),
        size = Size(hx * 2f, hy * 2f),
    )
}

/**
 * One side of the arching canopy: a solid tapered trunk rising from the corner, a cluster of
 * shaded leaf clumps draping across the top edge, and a couple of curling vines. Mirrored for the
 * opposite corner via [directionX] -- see the Compose Canvas Illustration skill's "reflect the
 * coordinate space, not the rendered layer" guidance -- so this is written once for both corners.
 */
private fun DrawScope.drawArchingCanopy(directionX: Float) {
    val originX = if (directionX > 0) 0f else size.width
    val w = size.width
    val h = size.height

    drawTaperedTrunk(
        base = Offset(originX + directionX * w * 0.015f, h * 0.44f),
        control = Offset(originX + directionX * w * 0.1f, h * 0.22f),
        tip = Offset(originX + directionX * w * 0.15f, h * 0.01f),
        baseWidth = w * 0.05f,
        tipWidth = w * 0.022f,
        directionX = directionX,
    )

    data class Clump(val dx: Float, val dy: Float, val rx: Float, val ry: Float, val color: Color)
    val clumps = listOf(
        Clump(0.0f, -0.02f, 0.2f, 0.17f, BushDeep),
        Clump(0.1f, -0.03f, 0.18f, 0.15f, BushMid),
        Clump(0.2f, 0.0f, 0.17f, 0.14f, BushDeep),
        Clump(0.3f, -0.02f, 0.16f, 0.13f, BushMid),
        Clump(0.4f, 0.02f, 0.14f, 0.12f, BushDeep),
        Clump(0.47f, -0.01f, 0.12f, 0.1f, BushMid),
        Clump(0.05f, 0.1f, 0.15f, 0.13f, BushBright),
        Clump(0.16f, 0.08f, 0.14f, 0.12f, BushMid),
        Clump(0.27f, 0.11f, 0.13f, 0.11f, BushDeep),
        Clump(0.37f, 0.09f, 0.12f, 0.1f, BushBright),
        Clump(0.0f, 0.18f, 0.11f, 0.1f, BushMid),
        Clump(0.1f, 0.2f, 0.1f, 0.09f, BushDeep),
        Clump(0.2f, 0.17f, 0.09f, 0.08f, BushBright),
    )
    clumps.forEach { c ->
        drawLeafClump(
            center = Offset(originX + directionX * w * c.dx, h * c.dy),
            radiusX = size.minDimension * c.rx,
            radiusY = size.minDimension * c.ry,
            base = c.color,
            highlight = BushHighlight,
        )
    }

    drawCurlyVine(start = Offset(originX + directionX * w * 0.3f, h * 0.1f), directionX = directionX, length = h * 0.18f, radius = w * 0.028f)
    drawCurlyVine(start = Offset(originX + directionX * w * 0.2f, h * 0.15f), directionX = directionX, length = h * 0.13f, radius = w * 0.02f)
}

/**
 * A solid trunk that tapers from [baseWidth] to [tipWidth] along the same curve both edges share,
 * plus a lighter highlight stripe and a darker shadow stripe offset to either side -- a flat
 * stroke reads as a vine, not a tree, so the trunk needs real width and two-tone bark shading.
 */
private fun DrawScope.drawTaperedTrunk(
    base: Offset,
    control: Offset,
    tip: Offset,
    baseWidth: Float,
    tipWidth: Float,
    directionX: Float,
) {
    val midWidth = (baseWidth + tipWidth) / 2f
    fun trunkShape(edgeWidth: Float, xOffset: Float): Path = Path().apply {
        moveTo(base.x - baseWidth / 2f + xOffset, base.y)
        quadraticTo(control.x - midWidth / 2f + xOffset, control.y, tip.x - tipWidth / 2f + xOffset, tip.y)
        lineTo(tip.x + tipWidth / 2f + xOffset, tip.y)
        quadraticTo(control.x + midWidth / 2f + xOffset, control.y, base.x + baseWidth / 2f + xOffset, base.y)
        close()
    }
    drawPath(trunkShape(baseWidth, 0f), color = TrunkColor)
    drawPath(trunkShape(midWidth * 0.3f, directionX * baseWidth * 0.08f), color = TrunkHighlight.copy(alpha = 0.6f))
    drawPath(trunkShape(midWidth * 0.3f, -directionX * baseWidth * 0.12f), color = TrunkShadow.copy(alpha = 0.45f))
}

/**
 * A vine that spirals down from [start] (an Archimedean-style curl, radius shrinking as it
 * descends) and ends in a small fan of leaves -- the reference's vines coil, they don't just sag
 * in a single smooth arc.
 */
private fun DrawScope.drawCurlyVine(start: Offset, directionX: Float, length: Float, radius: Float) {
    val steps = 28
    val turns = 2.1f
    val path = Path()
    var leafPoint = start
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val angle = t * turns * (2f * PI).toFloat()
        val r = radius * (0.15f + 0.85f * (1f - t))
        val x = start.x + directionX * t * length * 0.1f + r * cos(angle)
        val y = start.y + t * length + r * sin(angle) * 0.6f
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        leafPoint = Offset(x, y)
    }
    drawPath(path, color = VineColor, style = Stroke(width = radius * 0.3f, cap = StrokeCap.Round))
    drawLeafTrio(at = leafPoint, directionX = directionX, leafSize = radius * 1.7f)
}

/** A small fan of three leaves at the tip of a vine curl. */
private fun DrawScope.drawLeafTrio(at: Offset, directionX: Float, leafSize: Float) {
    listOf(-0.5f, 0f, 0.5f).forEach { tilt ->
        val tipX = at.x + directionX * leafSize
        val tipY = at.y + leafSize * tilt
        val leaf = Path().apply {
            moveTo(at.x, at.y)
            quadraticTo(at.x + directionX * leafSize * 0.5f, at.y + leafSize * tilt * 0.4f - leafSize * 0.35f, tipX, tipY)
            quadraticTo(at.x + directionX * leafSize * 0.5f, at.y + leafSize * tilt * 0.4f + leafSize * 0.35f, at.x, at.y)
            close()
        }
        drawPath(leaf, color = BushBright)
    }
}

/**
 * A leafy bush cluster anchored at a point and fanning inward/upward -- used for every corner
 * (and the two mid-edge clusters) by mirroring [directionX], the same pattern [drawArchingCanopy]
 * uses, instead of four separate hand-authored bushes.
 */
private fun DrawScope.drawCornerBush(anchor: Offset, directionX: Float, scale: Float) {
    val unit = size.minDimension * 0.17f * scale

    data class Clump(val dx: Float, val dy: Float, val r: Float, val color: Color)
    val clumps = listOf(
        Clump(0.3f, 0.5f, 0.6f, BushDeep),
        Clump(0.95f, 0.42f, 0.52f, BushMid),
        Clump(0.15f, 0.18f, 0.44f, BushMid),
        Clump(1.35f, 0.16f, 0.4f, BushDeep),
        Clump(0.6f, 0.1f, 0.34f, BushBright),
    )
    clumps.forEach { c ->
        drawLeafClump(
            center = Offset(anchor.x + directionX * unit * c.dx, anchor.y - unit * c.dy),
            radiusX = unit * c.r,
            radiusY = unit * c.r * 0.85f,
            base = c.color,
            highlight = BushHighlight,
        )
    }

    val blades = listOf(0.05f to 1.6f, 0.5f to 2.1f, 0.95f to 1.8f, 1.35f to 1.4f, 0.2f to 1.9f)
    blades.forEachIndexed { index, (dx, bladeHeight) ->
        drawVeinedBlade(
            base = Offset(anchor.x + directionX * unit * dx, anchor.y),
            directionX = directionX,
            length = unit * bladeHeight,
            width = unit * 0.32f,
            bladeColor = if (index % 2 == 0) BushDeep else BushMid,
            veinColor = if (index % 2 == 0) BushHighlight else VeinHighlight,
        )
    }
}

/**
 * A broad pointed leaf blade with a lighter center-vein stripe layered on top -- the reference's
 * leaves are two-tone (dark edge, light spine), not a single flat color.
 */
private fun DrawScope.drawVeinedBlade(
    base: Offset,
    directionX: Float,
    length: Float,
    width: Float,
    bladeColor: Color,
    veinColor: Color,
) {
    val tipX = base.x + directionX * length * 0.2f
    val tipY = base.y - length
    fun bladeShape(edgeWidth: Float): Path = Path().apply {
        moveTo(base.x - edgeWidth / 2f, base.y)
        quadraticTo(base.x + directionX * length * 0.08f, base.y - length * 0.5f, tipX, tipY)
        quadraticTo(base.x + directionX * length * 0.32f, base.y - length * 0.5f, base.x + edgeWidth / 2f, base.y)
        close()
    }
    drawPath(bladeShape(width), color = bladeColor)
    drawPath(bladeShape(width * 0.35f), color = veinColor.copy(alpha = 0.8f))
}

/** A single pointed grass tuft blade, used sparingly across the grass floor. */
private fun DrawScope.drawSimpleBlade(base: Offset, directionX: Float, length: Float, width: Float, color: Color) {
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

/** A faceted rock -- a jittered polygon shaded light-to-dark top-to-bottom, with a soft ground shadow. */
private fun DrawScope.drawRock(center: Offset, radius: Float) {
    drawOval(
        color = Color.Black.copy(alpha = 0.15f),
        topLeft = Offset(center.x - radius * 1.05f, center.y + radius * 0.55f),
        size = Size(radius * 2.1f, radius * 0.6f),
    )
    val points = 7
    val path = Path()
    for (i in 0 until points) {
        val angle = (i.toFloat() / points) * (2f * PI).toFloat() - (PI / 2f).toFloat()
        val jitter = if (i % 2 == 0) 1f else 0.82f
        val x = center.x + radius * jitter * cos(angle)
        val y = center.y + radius * 0.8f * jitter * sin(angle)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(
        path,
        brush = Brush.verticalGradient(
            colors = listOf(RockHighlight, RockColor, RockShadow),
            startY = center.y - radius,
            endY = center.y + radius,
        ),
    )
}
