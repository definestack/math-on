package com.mathtugofwar.app.ui.critter

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.mathtugofwar.app.domain.EyeStyle

private val KOALA_GREY = Color(0xFF96939B)
private val KOALA_DARK_GREY = Color(0xFF55535B)
private val KOALA_EAR_INTERIOR = Color(0xFFF5E7D5)
private val KOALA_BELLY = Color(0xFFF7EBDD)
private val KOALA_NOSE = Color(0xFF343238)

/**
 * docs/instruction.txt section 7: a grey koala with oversized round fluffy ears and a large dark
 * oval nose -- its two dominant, recognizable features. No tail (koalas have none here).
 */
internal fun DrawScope.drawKoala(teamColor: Color, eyeStyle: EyeStyle) {
    drawKoalaLegs()
    drawKoalaBody()
    drawKoalaBelly()
    drawKoalaHead()
    drawKoalaEars()
    drawKoalaArms()
    drawKoalaFace(eyeStyle)
    drawNeckerchief(teamColor, chinY = 72f)
}

private fun DrawScope.drawKoalaLegs() {
    drawLeg(x = 38f, topY = 98f, width = 11f, height = 13f, legColor = KOALA_GREY, footColor = KOALA_DARK_GREY, footOffsetX = -2f)
    drawLeg(x = 54f, topY = 98f, width = 11f, height = 13f, legColor = KOALA_GREY, footColor = KOALA_DARK_GREY, footOffsetX = 2f)
}

/** Bounds X = 34-69, Y = 65-105. */
private fun DrawScope.drawKoalaBody() {
    drawOval(color = KOALA_GREY, topLeft = Offset(34f, 65f), size = Size(35f, 40f))
}

/** Bounds X = 41-63, Y = 78-100. */
private fun DrawScope.drawKoalaBelly() {
    drawOval(color = KOALA_BELLY, topLeft = Offset(41f, 78f), size = Size(22f, 22f))
}

/** Bounds X = 20-80, Y = 17-70. */
private fun DrawScope.drawKoalaHead() {
    drawOval(color = KOALA_GREY, topLeft = Offset(20f, 17f), size = Size(60f, 53f))
}

/** Left ear X = 8-38, Y = 12-49; right ear X = 63-93, Y = 8-47 -- oversized, round, fluffy. */
private fun DrawScope.drawKoalaEars() {
    drawOversizedEar(center = Offset(23f, 30.5f), width = 30f, height = 37f)
    drawOversizedEar(center = Offset(78f, 27.5f), width = 30f, height = 39f)
}

/** A scalloped outer edge via three overlapping circles, per the spec's suggested technique. */
private fun DrawScope.drawOversizedEar(center: Offset, width: Float, height: Float) {
    val r = width / 2f
    drawCircle(color = KOALA_GREY, radius = r, center = Offset(center.x, center.y - height * 0.15f))
    drawCircle(color = KOALA_GREY, radius = r * 0.85f, center = Offset(center.x - r * 0.3f, center.y + height * 0.2f))
    drawCircle(color = KOALA_GREY, radius = r * 0.85f, center = Offset(center.x + r * 0.3f, center.y + height * 0.2f))
    drawCircle(color = KOALA_EAR_INTERIOR, radius = r * 0.55f, center = center)
}

/** Nose bounds X = 45-60, Y = 39-58 -- large and dominant, per the spec's closing note. */
private fun DrawScope.drawKoalaFace(eyeStyle: EyeStyle) {
    drawOval(color = KOALA_EAR_INTERIOR, topLeft = Offset(37f, 40f), size = Size(26f, 24f))

    drawEyesOrStars(
        eyeStyle = eyeStyle,
        leftEye = Offset(41f, 42f),
        rightEye = Offset(64f, 42f),
        outerRadius = 3f,
        normalEyeColor = Color.Black,
        normalEyeRadius = 2.2f,
    )

    drawOval(color = KOALA_NOSE, topLeft = Offset(45f, 39f), size = Size(15f, 19f))

    drawArc(
        color = KOALA_DARK_GREY,
        startAngle = 20f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(44f, 58f),
        size = Size(14f, 9f),
        style = Stroke(width = 1.6f),
    )
}

private fun DrawScope.drawKoalaArms() {
    drawArm(
        shoulder = Offset(63f, 72f),
        reachTo = Offset(79f, 65f),
        thickness = 10f,
        armColor = KOALA_GREY,
        pawColor = KOALA_DARK_GREY,
        pawRadius = 6f,
    )
    drawArm(
        shoulder = Offset(59f, 80f),
        reachTo = Offset(77f, 72f),
        thickness = 10f,
        armColor = KOALA_GREY,
        pawColor = KOALA_DARK_GREY,
        pawRadius = 6f,
    )
}
