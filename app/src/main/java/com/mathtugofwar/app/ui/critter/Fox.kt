package com.mathtugofwar.app.ui.critter

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.mathtugofwar.app.domain.EyeStyle

private val FOX_ORANGE = Color(0xFFF47722)
private val FOX_DARK_ORANGE = Color(0xFFD95616)
private val FOX_CREAM = Color(0xFFFFF0D5)
private val FOX_INNER_EAR = Color(0xFFFFE3C0)
private val FOX_DARK_BROWN = Color(0xFF754126)
private val FOX_FEATURE = Color(0xFF241C18)
private val FOX_TONGUE = Color(0xFFF2A0A8)

/**
 * docs/instruction.txt section 2: a fox with pointed ears, an orange coat, a cream muzzle, and a
 * large cream-tipped bushy tail -- its most important identifying feature.
 */
internal fun DrawScope.drawFox(teamColor: Color, eyeStyle: EyeStyle) {
    drawFoxTail()
    drawFoxLegs()
    drawFoxBody()
    drawFoxBelly()
    drawFoxHead()
    drawFoxEars()
    drawFoxArms()
    drawFoxFace(eyeStyle)
    drawNeckerchief(teamColor, chinY = 70f)
}

/** Bounds X = 0-38, Y = 56-100; cream tip over the last ~20% of its length. */
private fun DrawScope.drawFoxTail() {
    val tail = Path().apply {
        moveTo(36f, 66f)
        cubicTo(18f, 58f, 2f, 64f, 1f, 80f)
        cubicTo(0f, 92f, 8f, 100f, 20f, 99f)
        cubicTo(30f, 98f, 37f, 90f, 34f, 78f)
        close()
    }
    drawPath(path = tail, color = FOX_ORANGE)
    val tip = Path().apply {
        moveTo(6f, 82f)
        cubicTo(1f, 88f, 4f, 97f, 15f, 99f)
        cubicTo(21f, 100f, 25f, 95f, 22f, 89f)
        cubicTo(18f, 83f, 11f, 80f, 6f, 82f)
        close()
    }
    drawPath(path = tip, color = FOX_CREAM)
}

private fun DrawScope.drawFoxLegs() {
    drawLeg(x = 37f, topY = 97f, width = 11f, height = 15f, legColor = FOX_ORANGE, footColor = FOX_DARK_BROWN, footOffsetX = -2f)
    drawLeg(x = 54f, topY = 97f, width = 11f, height = 15f, legColor = FOX_ORANGE, footColor = FOX_DARK_BROWN, footOffsetX = 2f)
}

/** Bounds X = 31-69, Y = 65-105; tilted back ~12 degrees. */
private fun DrawScope.drawFoxBody() {
    rotate(degrees = -12f, pivot = Offset(50f, 95f)) {
        drawOval(color = FOX_ORANGE, topLeft = Offset(31f, 65f), size = Size(38f, 40f))
    }
}

/** Bounds X = 39-62, Y = 76-99. */
private fun DrawScope.drawFoxBelly() {
    drawOval(color = FOX_CREAM, topLeft = Offset(39f, 76f), size = Size(23f, 23f))
}

/** Bounds X = 23-77, Y = 13-65; wider at the cheeks, tapered muzzle toward the right. */
private fun DrawScope.drawFoxHead() {
    val head = Path().apply {
        moveTo(50f, 13f)
        cubicTo(68f, 13f, 77f, 28f, 76f, 42f)
        cubicTo(75f, 54f, 68f, 63f, 54f, 65f)
        cubicTo(45f, 66f, 34f, 62f, 27f, 52f)
        cubicTo(21f, 43f, 23f, 28f, 33f, 19f)
        cubicTo(38f, 15f, 44f, 13f, 50f, 13f)
        close()
    }
    drawPath(path = head, color = FOX_ORANGE)
}

private fun DrawScope.drawFoxEars() {
    drawPointedEar(center = Offset(30f, 15f), width = 16f, height = 22f, outerColor = FOX_ORANGE, innerColor = FOX_INNER_EAR)
    drawPointedEar(center = Offset(63f, 8f), width = 16f, height = 22f, outerColor = FOX_ORANGE, innerColor = FOX_INNER_EAR)
}

private fun DrawScope.drawFoxFace(eyeStyle: EyeStyle) {
    // Cream lower-face region (muzzle), tapering toward the right per the head's own taper.
    drawOval(color = FOX_CREAM, topLeft = Offset(44f, 38f), size = Size(30f, 24f))

    drawEyesOrStars(
        eyeStyle = eyeStyle,
        leftEye = Offset(45f, 40f),
        rightEye = Offset(60f, 38f),
        outerRadius = 3.5f,
        normalEyeColor = FOX_FEATURE,
        normalEyeRadius = 2.6f,
    )

    // Small dark triangular nose, at the muzzle's tapered tip.
    val nose = Path().apply {
        moveTo(68f, 46f)
        lineTo(74f, 49f)
        lineTo(68f, 52f)
        close()
    }
    drawPath(path = nose, color = FOX_FEATURE)

    // Smiling open mouth with a small pink tongue.
    drawArc(
        color = FOX_FEATURE,
        startAngle = 20f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(52f, 48f),
        size = Size(18f, 12f),
        style = Stroke(width = 1.6f),
    )
    drawOval(color = FOX_TONGUE, topLeft = Offset(58f, 53f), size = Size(6f, 5f))
}

private fun DrawScope.drawFoxArms() {
    drawArm(
        shoulder = Offset(62f, 72f),
        reachTo = Offset(78f, 65f),
        thickness = 10f,
        armColor = FOX_ORANGE,
        pawColor = FOX_DARK_BROWN,
        pawRadius = 6f,
    )
    drawArm(
        shoulder = Offset(58f, 80f),
        reachTo = Offset(76f, 72f),
        thickness = 10f,
        armColor = FOX_DARK_ORANGE,
        pawColor = FOX_DARK_BROWN,
        pawRadius = 6f,
    )
}
