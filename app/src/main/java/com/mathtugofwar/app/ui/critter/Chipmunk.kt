package com.mathtugofwar.app.ui.critter

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.mathtugofwar.app.domain.EyeStyle

private val CHIPMUNK_BROWN = Color(0xFFC98239)
private val CHIPMUNK_DARK_BROWN = Color(0xFF78401F)
private val CHIPMUNK_CREAM = Color(0xFFFFE7C1)
private val CHIPMUNK_CHEEK = Color(0xFFF2B89B)
private val CHIPMUNK_EYE = Color(0xFF241C18)

/**
 * docs/instruction.txt section 6: a small brown chipmunk with a striped bushy tail and forehead
 * markings as its primary features -- smaller-headed and smaller-eared than the fox, with a
 * distinctly striped (not solid) tail.
 */
internal fun DrawScope.drawChipmunk(teamColor: Color, eyeStyle: EyeStyle) {
    drawChipmunkTail()
    drawChipmunkLegs()
    drawChipmunkBody()
    drawChipmunkBelly()
    drawChipmunkHead()
    drawChipmunkEars()
    drawChipmunkForeheadStripes()
    drawChipmunkArms()
    drawChipmunkFace(eyeStyle)
    drawNeckerchief(teamColor, chinY = 68f)
}

/** Bounds X = 0-43, Y = 52-103; curled/S-shaped, with 2-3 dark curved stripes. */
private fun DrawScope.drawChipmunkTail() {
    val tail = Path().apply {
        moveTo(40f, 68f)
        cubicTo(20f, 50f, 0f, 58f, 3f, 76f)
        cubicTo(5f, 88f, 20f, 92f, 24f, 80f)
        cubicTo(27f, 70f, 14f, 66f, 10f, 78f)
        cubicTo(7f, 88f, 15f, 100f, 28f, 102f)
        cubicTo(36f, 103f, 43f, 96f, 40f, 86f)
        close()
    }
    drawPath(path = tail, color = CHIPMUNK_BROWN)
    clipPath(tail) {
        listOf(
            Path().apply {
                moveTo(30f, 60f)
                quadraticTo(14f, 62f, 10f, 78f)
            },
            Path().apply {
                moveTo(32f, 70f)
                quadraticTo(18f, 78f, 18f, 92f)
            },
        ).forEach { stripe ->
            drawPath(path = stripe, color = CHIPMUNK_DARK_BROWN, style = Stroke(width = 2.2f))
        }
    }
}

private fun DrawScope.drawChipmunkLegs() {
    drawLeg(x = 38f, topY = 97f, width = 10f, height = 14f, legColor = CHIPMUNK_BROWN, footColor = CHIPMUNK_DARK_BROWN, footOffsetX = -2f)
    drawLeg(x = 54f, topY = 97f, width = 10f, height = 14f, legColor = CHIPMUNK_BROWN, footColor = CHIPMUNK_DARK_BROWN, footOffsetX = 2f)
}

/** Bounds X = 34-68, Y = 65-105. */
private fun DrawScope.drawChipmunkBody() {
    drawOval(color = CHIPMUNK_BROWN, topLeft = Offset(34f, 65f), size = Size(34f, 40f))
}

/** Bounds X = 41-61, Y = 78-100. */
private fun DrawScope.drawChipmunkBelly() {
    drawOval(color = CHIPMUNK_CREAM, topLeft = Offset(41f, 78f), size = Size(20f, 22f))
}

/** Bounds X = 24-76, Y = 20-67; smaller/rounder than the fox's head. */
private fun DrawScope.drawChipmunkHead() {
    drawOval(color = CHIPMUNK_BROWN, topLeft = Offset(24f, 20f), size = Size(52f, 47f))
}

/** Two small rounded ears (smaller than the fox's pointed ones). */
private fun DrawScope.drawChipmunkEars() {
    drawRoundEar(center = Offset(33f, 24f), radius = 7f, outerColor = CHIPMUNK_BROWN, innerColor = CHIPMUNK_CREAM)
    drawRoundEar(center = Offset(67f, 24f), radius = 7f, outerColor = CHIPMUNK_BROWN, innerColor = CHIPMUNK_CREAM)
}

/** Two or three narrow dark curved lines following the head's curvature toward the forehead. */
private fun DrawScope.drawChipmunkForeheadStripes() {
    listOf(-6f, 0f, 6f).forEach { dx ->
        val stripe = Path().apply {
            moveTo(50f + dx, 22f)
            quadraticTo(50f + dx * 1.3f, 32f, 50f + dx * 0.8f, 40f)
        }
        drawPath(path = stripe, color = CHIPMUNK_DARK_BROWN, style = Stroke(width = 1.6f))
    }
}

private fun DrawScope.drawChipmunkFace(eyeStyle: EyeStyle) {
    drawOval(color = CHIPMUNK_CREAM, topLeft = Offset(38f, 42f), size = Size(24f, 20f))
    drawCircle(color = CHIPMUNK_CHEEK, radius = 4.5f, center = Offset(38f, 52f))
    drawCircle(color = CHIPMUNK_CHEEK, radius = 4.5f, center = Offset(62f, 52f))

    drawEyesOrStars(
        eyeStyle = eyeStyle,
        leftEye = Offset(44f, 44f),
        rightEye = Offset(56f, 44f),
        outerRadius = 3f,
        normalEyeColor = CHIPMUNK_EYE,
        normalEyeRadius = 2.3f,
    )

    drawOval(color = CHIPMUNK_EYE, topLeft = Offset(47f, 51f), size = Size(6f, 5f))

    drawArc(
        color = CHIPMUNK_EYE,
        startAngle = 15f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(43f, 55f),
        size = Size(14f, 9f),
        style = Stroke(width = 1.5f),
    )
    // Two visible front teeth, for a happy expression.
    drawRect(color = Color.White, topLeft = Offset(47f, 59f), size = Size(3f, 4f))
    drawRect(color = Color.White, topLeft = Offset(50f, 59f), size = Size(3f, 4f))
}

private fun DrawScope.drawChipmunkArms() {
    drawArm(
        shoulder = Offset(60f, 72f),
        reachTo = Offset(78f, 66f),
        thickness = 9f,
        armColor = CHIPMUNK_BROWN,
        pawColor = CHIPMUNK_BROWN,
        pawRadius = 5.5f,
    )
    drawArm(
        shoulder = Offset(56f, 80f),
        reachTo = Offset(76f, 73f),
        thickness = 9f,
        armColor = CHIPMUNK_BROWN,
        pawColor = CHIPMUNK_BROWN,
        pawRadius = 5.5f,
    )
}
