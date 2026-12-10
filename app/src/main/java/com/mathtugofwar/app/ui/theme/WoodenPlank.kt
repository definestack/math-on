package com.mathtugofwar.app.ui.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * The tones [Modifier.woodenPlank] paints with: a base wood tone, a lit highlight and a shadowed
 * dark tone for its gradient/bevel, a grain tone for its streaks and grooves, and a highlight tone
 * for the lit top edge. [Default] is the approved jungle-timber palette (picked from the browser
 * mockup's "H, seed 2": grain and a carved bevel, no knots, no cracks -- those read as clutter at
 * the size these planks actually render at in the app).
 */
data class WoodenPlankStyle(
    val baseColor: Color,
    val lightColor: Color,
    val darkColor: Color,
    val grainColor: Color,
    val highlightColor: Color,
) {
    companion object {
        val Default = WoodenPlankStyle(
            lightColor = Color(0xFF976D3F),
            baseColor = Color(0xFF77502B),
            darkColor = Color(0xFF5B3A1E),
            grainColor = Color(0xFF5A3818),
            highlightColor = Color(0xFFFFE8C2),
        )
    }
}

/**
 * [this] recolored around [accent] instead of the default timber hue -- used where a plank needs
 * to read as "this team's/this action's color" (e.g. the keypad's green OK key) while keeping the
 * same grained, bevelled material everywhere else does.
 */
fun WoodenPlankStyle.tinted(accent: Color): WoodenPlankStyle = copy(
    lightColor = lerp(accent, Color.White, 0.25f),
    baseColor = accent,
    darkColor = lerp(accent, Color.Black, 0.35f),
    grainColor = lerp(accent, Color.Black, 0.25f),
)

/** [this] with every tone's alpha set to [alpha] -- used to wash out a disabled plank (e.g. [PlankButton]). */
fun WoodenPlankStyle.withAlpha(alpha: Float): WoodenPlankStyle = copy(
    lightColor = lightColor.copy(alpha = alpha),
    baseColor = baseColor.copy(alpha = alpha),
    darkColor = darkColor.copy(alpha = alpha),
    grainColor = grainColor.copy(alpha = alpha),
    highlightColor = highlightColor.copy(alpha = alpha),
)

/**
 * The shared background for every wood-plank surface in the app (buttons, panels, cards): a
 * slightly irregular rounded board with visible grain and a lit-top/shadowed-bottom bevel, plus a
 * soft elevation shadow underneath, in place of a flat color or a plain two-stop gradient.
 *
 * All texture (grain streak positions/wobble, corner jitter) is derived from [seed] via a seeded
 * [Random], not Compose state, so the same seed always draws the same plank -- reuse the default
 * seed for a family of identical-looking controls (e.g. every keypad key), or vary it per instance
 * (e.g. one seed per Stats card) so neighboring planks read as different pieces of timber rather
 * than stamped copies. Proportions are computed from the real measured size, scaled primarily off
 * height rather than width (see `compose-canvas-illustration`'s guidance on not baking in a fixed
 * size), so a short wide plank and a tall narrow one both read as the same timber.
 *
 * @param borderColor set to `null` to skip the built-in border (e.g. when the caller draws its own,
 * like [WoodCard]'s selection-state border).
 */
@Composable
fun Modifier.woodenPlank(
    cornerRadius: Dp = 10.dp,
    elevation: Dp = 4.dp,
    plankStyle: WoodenPlankStyle = WoodenPlankStyle.Default,
    seed: Int = 7,
    borderWidth: Dp = 1.5.dp,
    borderColor: Color? = plankStyle.darkColor.copy(alpha = plankStyle.darkColor.alpha * 0.6f),
): Modifier {
    val density = LocalDensity.current
    val shape = remember(cornerRadius, seed, density) {
        val cornerRadiusPx = with(density) { cornerRadius.toPx() }
        jitteredPlankShape(cornerRadiusPx, seed)
    }
    return this
        .shadow(elevation = elevation, shape = shape)
        .clip(shape)
        .drawBehind { drawWoodenPlankTexture(plankStyle, seed) }
        .let { if (borderColor != null) it.border(borderWidth, borderColor, shape) else it }
}

/**
 * A ready-made [Box] carrying [Modifier.woodenPlank], for call sites that just want a wood-plank
 * container around some content rather than building their own (e.g. a one-off panel that isn't
 * [PlankButton], [PlankPanel] or [WoodCard]).
 */
@Composable
fun WoodenPlank(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    elevation: Dp = 4.dp,
    plankStyle: WoodenPlankStyle = WoodenPlankStyle.Default,
    seed: Int = 7,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.woodenPlank(cornerRadius, elevation, plankStyle, seed),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * A rounded-rectangle outline with each corner's radius independently jittered (deterministically,
 * from [seed]) by up to 25% around [baseRadius] (already converted to px by the caller, since a
 * [GenericShape] builder has no [androidx.compose.ui.unit.Density] of its own) -- a real board's
 * corners are never perfectly uniform. Built as a [GenericShape] so it plugs directly into
 * [Modifier.shadow] and [Modifier.clip] and is evaluated against the composable's actual measured
 * size, never a size baked in here.
 */
private fun jitteredPlankShape(baseRadius: Float, seed: Int): Shape = GenericShape { size, _ ->
    val rng = Random(seed)
    val jitter = baseRadius * 0.25f
    fun cornerRadiusPx() = (baseRadius + (rng.nextFloat() - 0.5f) * jitter * 2f).coerceIn(baseRadius * 0.6f, baseRadius * 1.4f)
    val topLeft = cornerRadiusPx()
    val topRight = cornerRadiusPx()
    val bottomRight = cornerRadiusPx()
    val bottomLeft = cornerRadiusPx()
    val w = size.width
    val h = size.height
    moveTo(topLeft, 0f)
    lineTo(w - topRight, 0f)
    quadraticTo(w, 0f, w, topRight)
    lineTo(w, h - bottomRight)
    quadraticTo(w, h, w - bottomRight, h)
    lineTo(bottomLeft, h)
    quadraticTo(0f, h, 0f, h - bottomLeft)
    lineTo(0f, topLeft)
    quadraticTo(0f, 0f, topLeft, 0f)
    close()
}

/**
 * Paints the board's surface, inside whatever [jitteredPlankShape] clipped the canvas to: a
 * lit-to-shadowed base gradient, a handful of wavy grain streaks with grooves, and lit/shadowed
 * bevel lines along the top and bottom edges.
 */
private fun DrawScope.drawWoodenPlankTexture(style: WoodenPlankStyle, seed: Int) {
    val rng = Random(seed)
    drawRect(brush = Brush.verticalGradient(listOf(style.lightColor, style.baseColor, style.darkColor)))
    drawGrainStreaks(style, rng)
    drawBevelEdges(style)
}

/**
 * A handful of near-horizontal wavy streaks (a wood-grain scribble), each its own shade between
 * [WoodenPlankStyle.grainColor] and [WoodenPlankStyle.darkColor], with a thin darker groove just
 * beneath it separating it from the next streak. Wave thickness/amplitude/wavelength all scale off
 * [DrawScope.size]'s height rather than its width, so a streak reads the same whether the board is
 * short and wide or tall and narrow -- only how many wave cycles fit across the width changes.
 */
private fun DrawScope.drawGrainStreaks(style: WoodenPlankStyle, rng: Random) {
    val w = size.width
    val h = size.height
    val streakCount = 5 + rng.nextInt(3)
    val step = w * 0.05f
    for (i in 0 until streakCount) {
        val baseY = h * (i + 0.5f) / streakCount + (rng.nextFloat() - 0.5f) * h * 0.06f
        val thickness = h * (0.04f + rng.nextFloat() * 0.035f)
        val waveAmplitude = h * (0.02f + rng.nextFloat() * 0.025f)
        val wavelength = h * (1.2f + rng.nextFloat() * 0.8f)
        val phase = rng.nextFloat() * (2f * PI).toFloat()
        val tone = lerp(style.grainColor, style.darkColor, rng.nextFloat() * 0.5f)

        fun wavyPath(yOffset: Float): Path {
            val path = Path()
            var x = -step
            var first = true
            while (x <= w + step) {
                val y = baseY + yOffset + waveAmplitude * sin(x / wavelength * (2f * PI).toFloat() + phase)
                if (first) {
                    path.moveTo(x, y)
                    first = false
                } else {
                    path.lineTo(x, y)
                }
                x += step
            }
            return path
        }

        drawPath(wavyPath(0f), color = tone.copy(alpha = tone.alpha * 0.55f), style = Stroke(width = thickness, cap = StrokeCap.Round))
        drawPath(
            wavyPath(thickness * 0.6f),
            color = style.darkColor.copy(alpha = style.darkColor.alpha * 0.35f),
            style = Stroke(width = thickness * 0.18f, cap = StrokeCap.Round),
        )
    }
}

/** A lit highlight line just inside the top edge and a shadow line just inside the bottom edge -- the board's bevel. */
private fun DrawScope.drawBevelEdges(style: WoodenPlankStyle) {
    val w = size.width
    val h = size.height
    val inset = w * 0.06f
    drawLine(
        color = style.highlightColor.copy(alpha = style.highlightColor.alpha * 0.3f),
        start = Offset(inset, h * 0.06f),
        end = Offset(w - inset, h * 0.06f),
        strokeWidth = h * 0.05f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = style.darkColor.copy(alpha = style.darkColor.alpha * 0.5f),
        start = Offset(inset, h * 0.94f),
        end = Offset(w - inset, h * 0.94f),
        strokeWidth = h * 0.06f,
        cap = StrokeCap.Round,
    )
}
