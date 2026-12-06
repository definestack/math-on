package com.mathtugofwar.app.ui.critter

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.mathtugofwar.app.domain.EyeStyle

private val BUNNY_CREAM = Color(0xFFFFF0DC)
private val BUNNY_BELLY_LIGHT = Color(0xFFFFF8ED)
private val BUNNY_SHADOW = Color(0xFFE8D6C0)
private val BUNNY_INNER_EAR = Color(0xFFF3A49D)
private val BUNNY_CHEEK = Color(0xFFF6B6AE)
private val BUNNY_NOSE = Color(0xFFD98782)
private val BUNNY_EYE = Color(0xFF211B18)

/**
 * docs/instruction.txt section 3: a white/cream bunny with two tall ears (its primary
 * identifying feature), pink inner ears, round cheeks, and a small fluffy tail.
 */
internal fun DrawScope.drawBunny(teamColor: Color, eyeStyle: EyeStyle) {
    drawBunnyTail()
    drawBunnyLegs()
    drawBunnyBody()
    drawBunnyBelly()
    drawBunnyHead()
    drawBunnyEars()
    drawBunnyArms()
    drawBunnyFace(eyeStyle)
    drawNeckerchief(teamColor, chinY = 66f)
}

/** Bounds X = 19-34, Y = 83-101; three overlapping circles. */
private fun DrawScope.drawBunnyTail() {
    drawCircle(color = BUNNY_SHADOW, radius = 7f, center = Offset(23f, 92f))
    drawCircle(color = BUNNY_CREAM, radius = 7f, center = Offset(27f, 88f))
    drawCircle(color = BUNNY_CREAM, radius = 6f, center = Offset(30f, 94f))
}

private fun DrawScope.drawBunnyLegs() {
    drawLeg(x = 38f, topY = 98f, width = 12f, height = 13f, legColor = BUNNY_CREAM, footColor = BUNNY_CREAM, footOffsetX = -3f)
    drawLeg(x = 54f, topY = 98f, width = 12f, height = 13f, legColor = BUNNY_CREAM, footColor = BUNNY_CREAM, footOffsetX = 3f)
}

/** Bounds X = 33-69, Y = 65-105. */
private fun DrawScope.drawBunnyBody() {
    drawOval(color = BUNNY_CREAM, topLeft = Offset(33f, 65f), size = Size(36f, 40f))
}

/** Bounds X = 40-62, Y = 77-99. */
private fun DrawScope.drawBunnyBelly() {
    drawOval(color = BUNNY_BELLY_LIGHT, topLeft = Offset(40f, 77f), size = Size(22f, 22f))
}

/** Bounds X = 23-77, Y = 23-70; soft cheeks, rounded chin. */
private fun DrawScope.drawBunnyHead() {
    drawOval(color = BUNNY_CREAM, topLeft = Offset(23f, 23f), size = Size(54f, 47f))
}

/** Left ear X = 29-43, Y = 0-37; right ear X = 48-64, Y = 0-33; slightly different angles. */
private fun DrawScope.drawBunnyEars() {
    rotate(degrees = -6f, pivot = Offset(36f, 37f)) {
        drawOval(color = BUNNY_CREAM, topLeft = Offset(29f, 0f), size = Size(14f, 37f))
        drawOval(color = BUNNY_INNER_EAR, topLeft = Offset(32f, 6f), size = Size(8f, 26f))
    }
    rotate(degrees = 8f, pivot = Offset(56f, 33f)) {
        drawOval(color = BUNNY_CREAM, topLeft = Offset(48f, 0f), size = Size(16f, 33f))
        drawOval(color = BUNNY_INNER_EAR, topLeft = Offset(51f, 6f), size = Size(10f, 22f))
    }
}

private fun DrawScope.drawBunnyFace(eyeStyle: EyeStyle) {
    drawCircle(color = BUNNY_CHEEK, radius = 5f, center = Offset(38f, 52f))
    drawCircle(color = BUNNY_CHEEK, radius = 5f, center = Offset(62f, 52f))

    drawEyesOrStars(
        eyeStyle = eyeStyle,
        leftEye = Offset(43f, 45f),
        rightEye = Offset(57f, 45f),
        outerRadius = 3.2f,
        normalEyeColor = BUNNY_EYE,
        normalEyeRadius = 2.4f,
    )

    val nose = Path().apply {
        moveTo(47f, 52f)
        lineTo(53f, 52f)
        lineTo(50f, 56f)
        close()
    }
    drawPath(path = nose, color = BUNNY_NOSE)

    drawArc(
        color = BUNNY_EYE,
        startAngle = 20f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(44f, 56f),
        size = Size(12f, 8f),
        style = Stroke(width = 1.4f),
    )
    // Two small visible front teeth.
    drawRect(color = Color.White, topLeft = Offset(47f, 60f), size = Size(3f, 4f))
    drawRect(color = Color.White, topLeft = Offset(50f, 60f), size = Size(3f, 4f))
}

private fun DrawScope.drawBunnyArms() {
    drawArm(
        shoulder = Offset(62f, 74f),
        reachTo = Offset(78f, 68f),
        thickness = 9f,
        armColor = BUNNY_CREAM,
        pawColor = BUNNY_CREAM,
        pawRadius = 5.5f,
    )
    drawArm(
        shoulder = Offset(58f, 82f),
        reachTo = Offset(76f, 75f),
        thickness = 9f,
        armColor = BUNNY_SHADOW,
        pawColor = BUNNY_CREAM,
        pawRadius = 5.5f,
    )
}
