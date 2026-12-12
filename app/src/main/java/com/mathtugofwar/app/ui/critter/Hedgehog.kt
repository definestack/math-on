package com.mathtugofwar.app.ui.critter

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.mathtugofwar.app.domain.EyeStyle

private val HEDGEHOG_SPIKE = Color(0xFF6B6258)
private val HEDGEHOG_FUR = Color(0xFFC9BBA0)
private val HEDGEHOG_CREAM = Color(0xFFF1ECE0)
private val HEDGEHOG_CHEEK = Color(0xFFE3B9A6)
private val HEDGEHOG_NOSE = Color(0xFF201A12)

/**
 * A small gray-brown hedgehog with a fan of spikes crowning its head and back -- its silhouette is
 * deliberately spiky rather than round/smooth, unlike every other current critter.
 */
internal fun DrawScope.drawHedgehog(teamColor: Color, eyeStyle: EyeStyle) {
    drawHedgehogSpikes()
    drawHedgehogLegs()
    drawHedgehogBody()
    drawHedgehogBelly()
    drawHedgehogHead()
    drawHedgehogEars()
    drawHedgehogSnout()
    drawHedgehogArms()
    drawHedgehogFace(eyeStyle)
    drawNeckerchief(teamColor, chinY = 70f)
}

/** A fan of 8 triangular spikes rotated around (50, 46), drawn first so the head/body sit on top. */
private fun DrawScope.drawHedgehogSpikes() {
    val pivot = Offset(50f, 46f)
    val spike = Path().apply {
        moveTo(pivot.x - 5f, pivot.y - 20f)
        lineTo(pivot.x, pivot.y - 34f)
        lineTo(pivot.x + 5f, pivot.y - 20f)
        close()
    }
    listOf(-70f, -50f, -30f, -10f, 10f, 30f, 50f, 70f).forEach { angle ->
        rotate(degrees = angle, pivot = pivot) {
            drawPath(path = spike, color = HEDGEHOG_SPIKE)
        }
    }
}

private fun DrawScope.drawHedgehogLegs() {
    drawLeg(x = 38f, topY = 97f, width = 10f, height = 14f, legColor = HEDGEHOG_FUR, footColor = HEDGEHOG_SPIKE, footOffsetX = -2f)
    drawLeg(x = 54f, topY = 97f, width = 10f, height = 14f, legColor = HEDGEHOG_FUR, footColor = HEDGEHOG_SPIKE, footOffsetX = 2f)
}

/** Bounds X = 34-68, Y = 65-105. */
private fun DrawScope.drawHedgehogBody() {
    drawOval(color = HEDGEHOG_FUR, topLeft = Offset(34f, 65f), size = Size(34f, 40f))
}

/** Bounds X = 41-61, Y = 78-100. */
private fun DrawScope.drawHedgehogBelly() {
    drawOval(color = HEDGEHOG_CREAM, topLeft = Offset(41f, 78f), size = Size(20f, 22f))
}

/** Bounds X = 24-76, Y = 20-67; sits under the spike fan, which peeks out around its top edge. */
private fun DrawScope.drawHedgehogHead() {
    drawOval(color = HEDGEHOG_FUR, topLeft = Offset(24f, 20f), size = Size(52f, 47f))
}

/** Two small rounded ears, tucked near the base of the spike fan. */
private fun DrawScope.drawHedgehogEars() {
    drawRoundEar(center = Offset(33f, 26f), radius = 6f, outerColor = HEDGEHOG_FUR, innerColor = HEDGEHOG_CHEEK)
    drawRoundEar(center = Offset(67f, 26f), radius = 6f, outerColor = HEDGEHOG_FUR, innerColor = HEDGEHOG_CHEEK)
}

/** A small pointed snout patch, the hedgehog's other signature feature besides its spikes. */
private fun DrawScope.drawHedgehogSnout() {
    val snout = Path().apply {
        moveTo(50f, 48f)
        lineTo(41f, 60f)
        quadraticTo(50f, 68f, 59f, 60f)
        close()
    }
    drawPath(path = snout, color = HEDGEHOG_CREAM)
}

private fun DrawScope.drawHedgehogFace(eyeStyle: EyeStyle) {
    drawCircle(color = HEDGEHOG_CHEEK, radius = 4f, center = Offset(37f, 52f))
    drawCircle(color = HEDGEHOG_CHEEK, radius = 4f, center = Offset(63f, 52f))

    drawEyesOrStars(
        eyeStyle = eyeStyle,
        leftEye = Offset(43f, 43f),
        rightEye = Offset(57f, 43f),
        outerRadius = 3f,
        normalEyeColor = HEDGEHOG_NOSE,
        normalEyeRadius = 2.3f,
    )

    drawOval(color = HEDGEHOG_NOSE, topLeft = Offset(47f, 54f), size = Size(6f, 5f))

    drawArc(
        color = HEDGEHOG_NOSE,
        startAngle = 15f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(43f, 58f),
        size = Size(14f, 9f),
        style = Stroke(width = 1.5f),
    )
}

private fun DrawScope.drawHedgehogArms() {
    drawArm(
        shoulder = Offset(60f, 72f),
        reachTo = Offset(78f, 66f),
        thickness = 9f,
        armColor = HEDGEHOG_FUR,
        pawColor = HEDGEHOG_FUR,
        pawRadius = 5.5f,
    )
    drawArm(
        shoulder = Offset(56f, 80f),
        reachTo = Offset(76f, 73f),
        thickness = 9f,
        armColor = HEDGEHOG_FUR,
        pawColor = HEDGEHOG_FUR,
        pawRadius = 5.5f,
    )
}
