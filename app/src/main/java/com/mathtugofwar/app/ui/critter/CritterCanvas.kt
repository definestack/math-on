package com.mathtugofwar.app.ui.critter

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.EyeStyle
import kotlin.math.cos
import kotlin.math.sin

/** The local coordinate system every `drawXxx` function is written in: 100 units wide, 120 tall. */
private const val LOCAL_WIDTH = 100f
private const val LOCAL_HEIGHT = 120f

/** Approximate rope-grip point in local units, per docs/instruction.txt section 1.3. */
private const val GRIP_X = 50f
private const val GRIP_Y = 65f

/** Degrees the character tilts backward (around the rope grip) at full [CharacterStyle.pullAmount]. */
private const val MAX_LEAN_DEGREES = 6f

/**
 * The position, scale, facing, and pull state of one drawn character, per
 * docs/instruction.txt section 9's "Character Renderer API".
 *
 * [x]/[y] are an additional pixel-space offset (useful for composing several characters on one
 * shared canvas); both default to 0 since every current call site positions its `Critter` via
 * ordinary Compose layout modifiers instead. [scale] is a further multiplier on top of whatever
 * size the `Critter` composable itself is given.
 */
data class CharacterStyle(
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
    val facingRight: Boolean = true,
    val pullAmount: Float = 0f,
)

/**
 * Establishes the shared 100x120 local coordinate system (see [LOCAL_WIDTH]/[LOCAL_HEIGHT]) on
 * this real [DrawScope], scaled to its actual pixel size, then applies [style]'s position, extra
 * scale, mirroring (for the opponent-facing side), and pull-pose tilt -- in that order, so each
 * `drawXxx` function can be written directly against the spec's raw 0-100 / 0-120 numbers.
 *
 * Mirroring happens *inside* this local coordinate system (pivoting on local x = 50), not as an
 * outer flip of the whole canvas -- that's what correctly mirrors direction-dependent features
 * (e.g. the fox's tail, which the spec places only on the left) onto the other side, rather than
 * just flipping the bounding box.
 */
private fun DrawScope.withCharacterTransform(style: CharacterStyle, block: DrawScope.() -> Unit) {
    withTransform({
        translate(left = style.x, top = style.y)
        scale(
            scaleX = (size.width / LOCAL_WIDTH) * style.scale,
            scaleY = (size.height / LOCAL_HEIGHT) * style.scale,
            pivot = Offset.Zero,
        )
        if (!style.facingRight) scale(scaleX = -1f, scaleY = 1f, pivot = Offset(LOCAL_WIDTH / 2f, 0f))
        if (style.pullAmount != 0f) {
            rotate(degrees = -MAX_LEAN_DEGREES * style.pullAmount, pivot = Offset(GRIP_X, GRIP_Y))
        }
    }) {
        block()
    }
}

/**
 * Draws [animal] as a detailed chibi character per docs/instruction.txt, wearing a neckerchief in
 * [teamColor] and gripping an (implied, not drawn here) rope in the common tug-of-war pose.
 *
 * [leaning] drives [CharacterStyle.pullAmount] (`1f` when true, `0f` when false), a small
 * backward tilt around the rope-grip point -- used for the in-match bracing pose, matching the
 * old bean-shaped renderer's `leaning` behavior. [facingRight] mirrors the whole character
 * (including asymmetric, direction-dependent features) for the side facing left.
 */
@Composable
fun Critter(
    animal: Animal,
    teamColor: Color,
    eyeStyle: EyeStyle = EyeStyle.NORMAL,
    leaning: Boolean = false,
    facingRight: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val style = CharacterStyle(facingRight = facingRight, pullAmount = if (leaning) 1f else 0f)
    Canvas(modifier = modifier) {
        withCharacterTransform(style) {
            when (animal) {
                Animal.FOX -> drawFox(teamColor, eyeStyle)
                Animal.BUNNY -> drawBunny(teamColor, eyeStyle)
                Animal.BEAR -> drawBear(teamColor, eyeStyle)
                Animal.RACCOON -> drawRaccoon(teamColor, eyeStyle)
                Animal.CHIPMUNK -> drawChipmunk(teamColor, eyeStyle)
                Animal.KOALA -> drawKoala(teamColor, eyeStyle)
                Animal.PENGUIN -> drawPenguin(teamColor, eyeStyle)
            }
        }
    }
}

/**
 * Draws sparkly star-shaped eyes when [eyeStyle] is [EyeStyle.STAR] (the result screen's winner
 * celebration), at [leftEye]/[rightEye] (both in the current local coordinate system), each with
 * [outerRadius]. Every `drawXxx` function calls this instead of its normal eyes when [eyeStyle] is
 * [EyeStyle.STAR], keeping the rest of that species' face (ears, tail, colors) unchanged.
 */
internal fun DrawScope.drawEyesOrStars(
    eyeStyle: EyeStyle,
    leftEye: Offset,
    rightEye: Offset,
    outerRadius: Float,
    normalEyeColor: Color,
    normalEyeRadius: Float,
) {
    if (eyeStyle == EyeStyle.STAR) {
        listOf(leftEye, rightEye).forEach { center ->
            drawPath(path = starPath(center = center, outerRadius = outerRadius), color = Color(0xFFFFD700))
        }
    } else {
        listOf(leftEye, rightEye).forEach { center ->
            drawCircle(color = normalEyeColor, radius = normalEyeRadius, center = center)
        }
    }
}

/** Builds a 5-pointed star [Path] centered at [center], used for [EyeStyle.STAR] eyes. */
internal fun starPath(center: Offset, outerRadius: Float, points: Int = 5): Path {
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
