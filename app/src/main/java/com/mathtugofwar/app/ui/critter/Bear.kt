package com.mathtugofwar.app.ui.critter

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.mathtugofwar.app.domain.EyeStyle

private val BEAR_BROWN = Color(0xFFA95D2E)
private val BEAR_DARK_BROWN = Color(0xFF663719)
private val BEAR_EAR_INTERIOR = Color(0xFFD99256)
private val BEAR_MUZZLE = Color(0xFFF6C38D)
private val BEAR_BELLY = Color(0xFFF5C995)
private val BEAR_EYE = Color(0xFF211913)
private val BEAR_NOSE = Color(0xFF1C130C)
private val BEAR_TONGUE = Color(0xFFF2A0A8)

/**
 * docs/instruction.txt section 4: a friendly brown bear with round ears, a prominent muzzle, and
 * a compact, slightly heavier/stronger build than the other characters.
 */
internal fun DrawScope.drawBear(teamColor: Color, eyeStyle: EyeStyle) {
    drawBearLegs()
    drawBearBody()
    drawBearBelly()
    drawBearHead()
    drawBearEars()
    drawBearArms()
    drawBearMuzzle(eyeStyle)
    drawNeckerchief(teamColor, chinY = 70f)
}

private fun DrawScope.drawBearLegs() {
    drawLeg(x = 36f, topY = 98f, width = 13f, height = 14f, legColor = BEAR_BROWN, footColor = BEAR_DARK_BROWN, footOffsetX = -2f)
    drawLeg(x = 55f, topY = 98f, width = 13f, height = 14f, legColor = BEAR_BROWN, footColor = BEAR_DARK_BROWN, footOffsetX = 2f)
}

/** Bounds X = 30-72, Y = 57-106; slight backward lean. */
private fun DrawScope.drawBearBody() {
    rotate(degrees = -8f, pivot = Offset(51f, 95f)) {
        drawOval(color = BEAR_BROWN, topLeft = Offset(30f, 57f), size = Size(42f, 49f))
    }
}

/** Bounds X = 39-63, Y = 73-101. */
private fun DrawScope.drawBearBelly() {
    drawOval(color = BEAR_BELLY, topLeft = Offset(39f, 73f), size = Size(24f, 28f))
}

/** Bounds X = 22-78, Y = 13-68. */
private fun DrawScope.drawBearHead() {
    drawOval(color = BEAR_BROWN, topLeft = Offset(22f, 13f), size = Size(56f, 55f))
}

/** Left ear X = 22-42, Y = 8-31; right ear X = 60-80, Y = 5-29. */
private fun DrawScope.drawBearEars() {
    drawRoundEar(center = Offset(32f, 19.5f), radius = 10f, outerColor = BEAR_BROWN, innerColor = BEAR_EAR_INTERIOR)
    drawRoundEar(center = Offset(70f, 17f), radius = 10f, outerColor = BEAR_BROWN, innerColor = BEAR_EAR_INTERIOR)
}

/** Muzzle patch bounds X = 51-72, Y = 43-61, with a dark nose. */
private fun DrawScope.drawBearMuzzle(eyeStyle: EyeStyle) {
    drawOval(color = BEAR_MUZZLE, topLeft = Offset(51f, 43f), size = Size(21f, 18f))
    drawOval(color = BEAR_NOSE, topLeft = Offset(58f, 47f), size = Size(8f, 6f))

    // Slightly angled eyebrows.
    drawLine(color = BEAR_EYE, start = Offset(40f, 36f), end = Offset(48f, 34f), strokeWidth = 1.6f)
    drawLine(color = BEAR_EYE, start = Offset(58f, 34f), end = Offset(66f, 36f), strokeWidth = 1.6f)

    drawEyesOrStars(
        eyeStyle = eyeStyle,
        leftEye = Offset(43f, 40f),
        rightEye = Offset(62f, 40f),
        outerRadius = 3.6f,
        normalEyeColor = BEAR_EYE,
        normalEyeRadius = 2.8f,
    )

    // Open smiling mouth with a small pink tongue.
    drawArc(
        color = BEAR_EYE,
        startAngle = 15f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(50f, 55f),
        size = Size(18f, 12f),
        style = Stroke(width = 1.8f),
    )
    drawOval(color = BEAR_TONGUE, topLeft = Offset(56f, 59f), size = Size(6f, 5f))
}

private fun DrawScope.drawBearArms() {
    drawArm(
        shoulder = Offset(64f, 68f),
        reachTo = Offset(80f, 62f),
        thickness = 12f,
        armColor = BEAR_BROWN,
        pawColor = BEAR_DARK_BROWN,
        pawRadius = 7f,
    )
    drawArm(
        shoulder = Offset(60f, 78f),
        reachTo = Offset(78f, 70f),
        thickness = 12f,
        armColor = BEAR_BROWN,
        pawColor = BEAR_DARK_BROWN,
        pawRadius = 7f,
    )
}
