package com.mathtugofwar.app.ui.critter

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import com.mathtugofwar.app.domain.CritterShape
import com.mathtugofwar.app.domain.EarShape
import com.mathtugofwar.app.domain.EyeStyle
import com.mathtugofwar.app.domain.FeatureSpec
import com.mathtugofwar.app.domain.TailShape
import kotlin.math.cos
import kotlin.math.sin

/** Degrees a critter rotates around its grip point while bracing in a match. */
private const val LEANING_ROTATION_DEGREES = -9f

/**
 * Draws [shape] as a simple round "bean" critter on a [Canvas].
 *
 * When [leaning] is true, the whole drawing is rotated around the point where the critter grips
 * the rope, matching the "bracing" pose used in the match scene. When false, the critter is drawn
 * upright, as used on the roster-pick and result screens.
 */
@Composable
fun Critter(shape: CritterShape, leaning: Boolean = false, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val bodyWidth = size.width
        val bodyHeight = size.height
        val bodyLeft = 0f
        val bodyTop = bodyHeight * 0.18f
        val bodySize = Size(bodyWidth, bodyHeight * 0.75f)

        // The critter grips the rope roughly where its paws would be, just in front of its body.
        val gripPoint = Offset(bodyWidth * 0.5f, bodyTop + bodySize.height * 0.85f)

        val rotationDegrees = if (leaning) LEANING_ROTATION_DEGREES else 0f
        rotate(degrees = rotationDegrees, pivot = gripPoint) {
            drawTail(shape.tailShape, bodyLeft, bodyTop, bodySize)
            drawEars(shape.earShape, bodyLeft, bodyTop, bodySize)
            drawBody(shape.bodyColor, bodyLeft, bodyTop, bodySize)
            drawFeatures(shape.features, bodyLeft, bodyTop, bodySize)
            drawEyes(shape.eyeStyle, bodyLeft, bodyTop, bodySize)
            drawNeckerchief(shape.neckerchiefColor, bodyLeft, bodyTop, bodySize)
        }
    }
}

private fun DrawScope.drawBody(color: Color, left: Float, top: Float, size: Size) {
    drawOval(color = color, topLeft = Offset(left, top), size = size)
}

private fun DrawScope.drawEars(earShape: EarShape, left: Float, top: Float, bodySize: Size) {
    val earWidth = bodySize.width * 0.3f
    val earHeight = bodySize.height * 0.35f
    val leftEarCenterX = left + bodySize.width * 0.28f
    val rightEarCenterX = left + bodySize.width * 0.72f
    val earCenterY = top + bodySize.height * 0.1f

    when (earShape) {
        EarShape.NONE -> Unit

        EarShape.POINTY_BLACK_TIPS -> {
            listOf(leftEarCenterX, rightEarCenterX).forEach { centerX ->
                // The base of the ear in a warm tone, with a darker triangular tip on top.
                val earBase = Path().apply {
                    moveTo(centerX - earWidth / 2f, earCenterY + earHeight / 2f)
                    lineTo(centerX, earCenterY - earHeight / 2f)
                    lineTo(centerX + earWidth / 2f, earCenterY + earHeight / 2f)
                    close()
                }
                drawPath(path = earBase, color = Color(0xFFE8702B))

                val tipHeight = earHeight * 0.4f
                val tipWidth = earWidth * 0.5f
                val tip = Path().apply {
                    moveTo(centerX - tipWidth / 2f, earCenterY - earHeight / 2f + tipHeight)
                    lineTo(centerX, earCenterY - earHeight / 2f)
                    lineTo(centerX + tipWidth / 2f, earCenterY - earHeight / 2f + tipHeight)
                    close()
                }
                drawPath(path = tip, color = Color.Black)
            }
        }

        EarShape.LONG_FLOPPY_PINK_INNER -> {
            listOf(leftEarCenterX, rightEarCenterX).forEach { centerX ->
                val outerSize = Size(earWidth * 0.55f, earHeight * 1.6f)
                val outerTopLeft = Offset(centerX - outerSize.width / 2f, earCenterY - outerSize.height * 0.6f)
                drawOval(color = Color(0xFFF5E2C8), topLeft = outerTopLeft, size = outerSize)
                val innerSize = Size(outerSize.width * 0.5f, outerSize.height * 0.6f)
                val innerTopLeft = Offset(
                    centerX - innerSize.width / 2f,
                    outerTopLeft.y + (outerSize.height - innerSize.height) / 2f,
                )
                drawOval(color = Color(0xFFF7B6C2), topLeft = innerTopLeft, size = innerSize)
            }
        }

        EarShape.ROUND -> {
            listOf(leftEarCenterX, rightEarCenterX).forEach { centerX ->
                drawCircle(
                    color = Color(0xFF8A5A3C),
                    radius = earWidth * 0.4f,
                    center = Offset(centerX, earCenterY),
                )
            }
        }

        EarShape.SMALL_ROUND -> {
            listOf(leftEarCenterX, rightEarCenterX).forEach { centerX ->
                drawCircle(
                    color = Color(0xFF8A8678),
                    radius = earWidth * 0.25f,
                    center = Offset(centerX, earCenterY),
                )
            }
        }

        EarShape.LARGE_ROUND_FLUFFY -> {
            listOf(leftEarCenterX, rightEarCenterX).forEach { centerX ->
                drawCircle(
                    color = Color(0xFF9A9A9A),
                    radius = earWidth * 0.55f,
                    center = Offset(centerX, earCenterY),
                )
            }
        }
    }
}

private fun DrawScope.drawTail(tailShape: TailShape?, left: Float, top: Float, bodySize: Size) {
    if (tailShape == null) return

    val tailCenter = Offset(left + bodySize.width * 0.92f, top + bodySize.height * 0.75f)

    when (tailShape) {
        TailShape.BUSHY -> drawCircle(
            color = Color(0xFF8A5A3C),
            radius = bodySize.width * 0.28f,
            center = tailCenter,
        )

        TailShape.COTTON_BALL -> drawCircle(
            color = Color.White,
            radius = bodySize.width * 0.16f,
            center = tailCenter,
        )

        TailShape.STUBBY -> drawCircle(
            color = Color(0xFF8A5A3C),
            radius = bodySize.width * 0.12f,
            center = tailCenter,
        )

        TailShape.RINGED -> {
            val ringColors = listOf(Color(0xFF4A463C), Color(0xFFCFCBC0))
            val ringCount = 4
            val ringRadius = bodySize.width * 0.08f
            for (i in 0 until ringCount) {
                drawCircle(
                    color = ringColors[i % ringColors.size],
                    radius = ringRadius,
                    center = Offset(tailCenter.x + i * ringRadius * 1.4f, tailCenter.y),
                )
            }
        }
    }
}

private fun DrawScope.drawFeatures(features: List<FeatureSpec>, left: Float, top: Float, bodySize: Size) {
    val faceCenter = Offset(left + bodySize.width * 0.5f, top + bodySize.height * 0.55f)

    features.forEach { feature ->
        when (feature) {
            is FeatureSpec.MuzzlePatch -> drawOval(
                color = feature.color,
                topLeft = Offset(faceCenter.x - bodySize.width * 0.2f, faceCenter.y - bodySize.height * 0.08f),
                size = Size(bodySize.width * 0.4f, bodySize.height * 0.3f),
            )

            FeatureSpec.BuckTeeth -> {
                val toothWidth = bodySize.width * 0.08f
                val toothHeight = bodySize.height * 0.12f
                val toothTop = faceCenter.y + bodySize.height * 0.08f
                drawRect(
                    color = Color.White,
                    topLeft = Offset(faceCenter.x - toothWidth, toothTop),
                    size = Size(toothWidth * 0.9f, toothHeight),
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(faceCenter.x + toothWidth * 0.1f, toothTop),
                    size = Size(toothWidth * 0.9f, toothHeight),
                )
            }

            FeatureSpec.EyeMask -> {
                val maskSize = Size(bodySize.width * 0.6f, bodySize.height * 0.2f)
                drawOval(
                    color = Color.Black.copy(alpha = 0.7f),
                    topLeft = Offset(faceCenter.x - maskSize.width / 2f, faceCenter.y - bodySize.height * 0.22f),
                    size = maskSize,
                )
            }

            is FeatureSpec.BackStripes -> {
                val stripeWidth = bodySize.width * 0.06f
                val spacing = bodySize.width * 0.14f
                val startX = faceCenter.x - (feature.count - 1) * spacing / 2f
                for (i in 0 until feature.count) {
                    drawRect(
                        color = Color.Black.copy(alpha = 0.4f),
                        topLeft = Offset(startX + i * spacing - stripeWidth / 2f, top + bodySize.height * 0.05f),
                        size = Size(stripeWidth, bodySize.height * 0.5f),
                    )
                }
            }

            FeatureSpec.PuffedCheeks -> {
                val cheekRadius = bodySize.width * 0.12f
                drawCircle(
                    color = Color.White.copy(alpha = 0.5f),
                    radius = cheekRadius,
                    center = Offset(faceCenter.x - bodySize.width * 0.25f, faceCenter.y + bodySize.height * 0.05f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.5f),
                    radius = cheekRadius,
                    center = Offset(faceCenter.x + bodySize.width * 0.25f, faceCenter.y + bodySize.height * 0.05f),
                )
            }

            FeatureSpec.BigNose -> drawCircle(
                color = Color.Black,
                radius = bodySize.width * 0.1f,
                center = Offset(faceCenter.x, faceCenter.y),
            )

            is FeatureSpec.BellyPatch -> drawOval(
                color = feature.color,
                topLeft = Offset(faceCenter.x - bodySize.width * 0.22f, faceCenter.y),
                size = Size(bodySize.width * 0.44f, bodySize.height * 0.4f),
            )

            is FeatureSpec.Beak -> {
                val beak = Path().apply {
                    moveTo(faceCenter.x - bodySize.width * 0.08f, faceCenter.y)
                    lineTo(faceCenter.x + bodySize.width * 0.08f, faceCenter.y)
                    lineTo(faceCenter.x, faceCenter.y + bodySize.height * 0.15f)
                    close()
                }
                drawPath(path = beak, color = feature.color)
            }
        }
    }
}

private fun DrawScope.drawNeckerchief(color: Color, left: Float, top: Float, bodySize: Size) {
    val chinY = top + bodySize.height * 0.72f
    val centerX = left + bodySize.width * 0.5f
    val halfWidth = bodySize.width * 0.18f
    val triangleHeight = bodySize.height * 0.22f

    val triangle = Path().apply {
        moveTo(centerX - halfWidth, chinY)
        lineTo(centerX + halfWidth, chinY)
        lineTo(centerX, chinY + triangleHeight)
        close()
    }
    drawPath(path = triangle, color = color)

    // A small toggle ring where the neckerchief gathers at the throat.
    drawCircle(
        color = color,
        radius = bodySize.width * 0.04f,
        center = Offset(centerX, chinY),
    )
}

/**
 * Draws sparkly star-shaped eyes when [eyeStyle] is [EyeStyle.STAR], used for the winner's
 * celebration on the result screen. [EyeStyle.NORMAL] draws nothing extra, leaving the critter's
 * face exactly as it was before [EyeStyle] existed.
 */
private fun DrawScope.drawEyes(eyeStyle: EyeStyle, left: Float, top: Float, bodySize: Size) {
    if (eyeStyle != EyeStyle.STAR) return

    val faceCenterX = left + bodySize.width * 0.5f
    val eyeY = top + bodySize.height * 0.42f
    val eyeOffsetX = bodySize.width * 0.16f
    val starOuterRadius = bodySize.width * 0.09f

    listOf(faceCenterX - eyeOffsetX, faceCenterX + eyeOffsetX).forEach { eyeX ->
        drawPath(
            path = starPath(center = Offset(eyeX, eyeY), outerRadius = starOuterRadius),
            color = Color(0xFFFFD700),
        )
    }
}

/** Builds a 5-pointed star [Path] centered at [center], used for [EyeStyle.STAR] eyes. */
private fun starPath(center: Offset, outerRadius: Float, points: Int = 5): Path {
    val innerRadius = outerRadius * 0.45f
    val angleStep = Math.PI / points
    return Path().apply {
        for (i in 0 until points * 2) {
            val radius = if (i % 2 == 0) outerRadius else innerRadius
            val angle = -Math.PI / 2 + i * angleStep
            val x = center.x + (radius * cos(angle)).toFloat()
            val y = center.y + (radius * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}
