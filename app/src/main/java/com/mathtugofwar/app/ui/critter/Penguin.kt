package com.mathtugofwar.app.ui.critter

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.mathtugofwar.app.domain.EyeStyle

private val PENGUIN_NAVY = Color(0xFF253B65)
private val PENGUIN_DARK_NAVY = Color(0xFF192B4C)
private val PENGUIN_CREAM = Color(0xFFFFF4E4)
private val PENGUIN_BEAK = Color(0xFFFFC51B)
private val PENGUIN_FEET = Color(0xFFF6B900)
private val PENGUIN_EYE = Color(0xFF211D1B)

/**
 * docs/instruction.txt section 8: a navy-blue penguin with a compact, almost egg-shaped
 * silhouette -- unlike the other characters, no visible tail or animal-like legs, and no
 * separate neck between head and body.
 */
internal fun DrawScope.drawPenguin(teamColor: Color, eyeStyle: EyeStyle) {
    drawPenguinFeet()
    drawPenguinBody()
    drawPenguinFacePatch()
    drawPenguinBelly()
    drawPenguinFace(eyeStyle)
    drawPenguinFlippers()
    drawNeckerchief(teamColor, chinY = 65f, halfWidth = 8f, triangleHeight = 9f)
}

/** Two small yellow flattened ovals, slightly separated, at the bottom. */
private fun DrawScope.drawPenguinFeet() {
    drawOval(color = PENGUIN_FEET, topLeft = Offset(32f, 104f), size = Size(16f, 7f))
    drawOval(color = PENGUIN_FEET, topLeft = Offset(52f, 104f), size = Size(16f, 7f))
}

/** Bounds X = 20-80, Y = 25-108; egg-shaped, wider at the bottom, no separate neck. */
private fun DrawScope.drawPenguinBody() {
    val body = Path().apply {
        moveTo(50f, 25f)
        cubicTo(68f, 25f, 78f, 45f, 80f, 70f)
        cubicTo(81f, 90f, 72f, 108f, 50f, 108f)
        cubicTo(28f, 108f, 19f, 90f, 20f, 70f)
        cubicTo(22f, 45f, 32f, 25f, 50f, 25f)
        close()
    }
    drawPath(path = body, color = PENGUIN_NAVY)
}

/** Bounds X = 28-73, Y = 38-77. */
private fun DrawScope.drawPenguinFacePatch() {
    drawOval(color = PENGUIN_CREAM, topLeft = Offset(28f, 38f), size = Size(45f, 39f))
}

/** Bounds X = 31-72, Y = 67-101. */
private fun DrawScope.drawPenguinBelly() {
    drawOval(color = PENGUIN_CREAM, topLeft = Offset(31f, 67f), size = Size(41f, 34f))
}

private fun DrawScope.drawPenguinFace(eyeStyle: EyeStyle) {
    drawEyesOrStars(
        eyeStyle = eyeStyle,
        leftEye = Offset(42f, 50f),
        rightEye = Offset(58f, 50f),
        outerRadius = 3.2f,
        normalEyeColor = PENGUIN_EYE,
        normalEyeRadius = 2.4f,
    )

    // Small yellow downward-pointing beak, between and slightly below the eyes.
    val beak = Path().apply {
        moveTo(46f, 57f)
        lineTo(54f, 57f)
        lineTo(50f, 64f)
        close()
    }
    drawPath(path = beak, color = PENGUIN_BEAK)
}

/** Two short navy oval flippers extending horizontally toward the rope -- no arms/paws. */
private fun DrawScope.drawPenguinFlippers() {
    drawArm(
        shoulder = Offset(66f, 62f),
        reachTo = Offset(80f, 60f),
        thickness = 11f,
        armColor = PENGUIN_NAVY,
        pawColor = PENGUIN_NAVY,
        pawRadius = 6f,
    )
    drawArm(
        shoulder = Offset(62f, 72f),
        reachTo = Offset(78f, 68f),
        thickness = 11f,
        armColor = PENGUIN_DARK_NAVY,
        pawColor = PENGUIN_DARK_NAVY,
        pawRadius = 6f,
    )
}
