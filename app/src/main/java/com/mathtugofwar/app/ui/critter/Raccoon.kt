package com.mathtugofwar.app.ui.critter

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import com.mathtugofwar.app.domain.EyeStyle

private val RACCOON_GREY = Color(0xFF96959C)
private val RACCOON_DARK_GREY = Color(0xFF48484E)
private val RACCOON_LIGHT_GREY = Color(0xFFD8D7D9)
private val RACCOON_CREAM = Color(0xFFF5EADB)
private val RACCOON_NOSE = Color(0xFF252329)

/**
 * docs/instruction.txt section 5: a grey raccoon with a distinctive dark eye mask (drawn over a
 * light-grey stripe across the upper face) and a large striped bushy tail -- its two essential
 * identifying features.
 */
internal fun DrawScope.drawRaccoon(teamColor: Color, eyeStyle: EyeStyle) {
    drawRaccoonTail()
    drawRaccoonLegs()
    drawRaccoonBody()
    drawRaccoonBelly()
    drawRaccoonHead()
    drawRaccoonEars()
    drawRaccoonArms()
    drawRaccoonFace(eyeStyle)
    drawNeckerchief(teamColor, chinY = 70f)
}

/** Bounds X = 0-40, Y = 58-102; thick, with alternating dark/light grey bands. */
private fun DrawScope.drawRaccoonTail() {
    val tail = Path().apply {
        moveTo(38f, 66f)
        cubicTo(16f, 58f, 0f, 68f, 2f, 84f)
        cubicTo(4f, 96f, 18f, 103f, 30f, 98f)
        cubicTo(38f, 95f, 40f, 84f, 36f, 76f)
        close()
    }
    drawPath(path = tail, color = RACCOON_LIGHT_GREY)
    // Clipped to the tail's own silhouette, per the spec's "use clipping or nested paths for
    // stripes" -- otherwise a band near the tip can poke outside the tail's curved outline.
    clipPath(tail) {
        listOf(Offset(10f, 76f), Offset(18f, 88f), Offset(28f, 94f)).forEach { center ->
            rotate(degrees = -30f, pivot = center) {
                drawOval(color = RACCOON_DARK_GREY, topLeft = Offset(center.x - 5f, center.y - 10f), size = Size(10f, 20f))
            }
        }
    }
}

private fun DrawScope.drawRaccoonLegs() {
    drawLeg(x = 37f, topY = 97f, width = 11f, height = 15f, legColor = RACCOON_GREY, footColor = RACCOON_DARK_GREY, footOffsetX = -2f)
    drawLeg(x = 54f, topY = 97f, width = 11f, height = 15f, legColor = RACCOON_GREY, footColor = RACCOON_DARK_GREY, footOffsetX = 2f)
}

/** Bounds X = 33-69, Y = 65-105. */
private fun DrawScope.drawRaccoonBody() {
    drawOval(color = RACCOON_GREY, topLeft = Offset(33f, 65f), size = Size(36f, 40f))
}

/** Bounds X = 40-62, Y = 78-100. */
private fun DrawScope.drawRaccoonBelly() {
    drawOval(color = RACCOON_CREAM, topLeft = Offset(40f, 78f), size = Size(22f, 22f))
}

/** Bounds X = 22-78, Y = 17-67; slightly pointed cheeks. */
private fun DrawScope.drawRaccoonHead() {
    val head = Path().apply {
        moveTo(50f, 17f)
        cubicTo(66f, 17f, 78f, 32f, 76f, 46f)
        cubicTo(74f, 58f, 64f, 67f, 50f, 67f)
        cubicTo(36f, 67f, 26f, 58f, 24f, 46f)
        cubicTo(22f, 32f, 34f, 17f, 50f, 17f)
        close()
    }
    drawPath(path = head, color = RACCOON_GREY)
}

private fun DrawScope.drawRaccoonEars() {
    drawPointedEar(center = Offset(31f, 19f), width = 15f, height = 19f, outerColor = RACCOON_GREY, innerColor = RACCOON_DARK_GREY)
    drawPointedEar(center = Offset(69f, 19f), width = 15f, height = 19f, outerColor = RACCOON_GREY, innerColor = RACCOON_DARK_GREY)
}

private fun DrawScope.drawRaccoonFace(eyeStyle: EyeStyle) {
    // A single dark-grey mask shape covering the area around both eyes.
    val mask = Path().apply {
        moveTo(33f, 33f)
        cubicTo(38f, 27f, 48f, 27f, 50f, 34f)
        cubicTo(52f, 27f, 62f, 27f, 67f, 33f)
        cubicTo(69f, 40f, 64f, 46f, 50f, 46f)
        cubicTo(36f, 46f, 31f, 40f, 33f, 33f)
        close()
    }
    drawPath(path = mask, color = RACCOON_DARK_GREY)

    // Light grey stripe across the upper face (the forehead, above the mask -- drawn after it and
    // positioned clear of its highest point so it stays visible rather than being covered).
    drawOval(color = RACCOON_LIGHT_GREY, topLeft = Offset(34f, 18f), size = Size(32f, 8f))

    drawOval(color = RACCOON_CREAM, topLeft = Offset(40f, 44f), size = Size(20f, 16f))

    // Eyes visible inside the mask.
    drawEyesOrStars(
        eyeStyle = eyeStyle,
        leftEye = Offset(43f, 37f),
        rightEye = Offset(57f, 37f),
        outerRadius = 3f,
        normalEyeColor = Color.Black,
        normalEyeRadius = 2.3f,
    )

    drawOval(color = RACCOON_NOSE, topLeft = Offset(47f, 49f), size = Size(6f, 5f))

    drawArc(
        color = RACCOON_NOSE,
        startAngle = 20f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(44f, 53f),
        size = Size(12f, 8f),
        style = Stroke(width = 1.5f),
    )
}

private fun DrawScope.drawRaccoonArms() {
    drawArm(
        shoulder = Offset(62f, 72f),
        reachTo = Offset(78f, 65f),
        thickness = 10f,
        armColor = RACCOON_GREY,
        pawColor = RACCOON_DARK_GREY,
        pawRadius = 6f,
    )
    drawArm(
        shoulder = Offset(58f, 80f),
        reachTo = Offset(76f, 72f),
        thickness = 10f,
        armColor = RACCOON_GREY,
        pawColor = RACCOON_DARK_GREY,
        pawRadius = 6f,
    )
}
