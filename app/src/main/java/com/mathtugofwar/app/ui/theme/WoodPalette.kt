package com.mathtugofwar.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Neckerchief color worn by the host's team. */
val HostTeamColor = Color(0xFF3E7D44)

/** Neckerchief color worn by the guest's team. */
val GuestTeamColor = Color(0xFFD99A2B)

val PlankLight = Color(0xFFB07A45)
val PlankDark = Color(0xFF7A4E26)
val PlankText = Color(0xFFFFF4DF)
val RopeColor = Color(0xFFC9A066)
val PoleColor = Color(0xFF6B4423)
val FlagColor = Color(0xFFD94A3A)

/** Selected-card glow, from screen-style.html's ".mini-roster" selected state. */
val GoldHighlight = Color(0xFFFFD966)

/** WoodCard fill, from screen-style.html's ".mini-roster" background. */
val CardWood = Color(0xFF8A5A2F)

/** Dark text color used on light surfaces (e.g. Parchment). */
val WoodText = Color(0xFF3A2410)

/** Light cream background/surface color. */
val Parchment = Color(0xFFFBF3E3)

/** Error/warning text color legible on wood surfaces (FlagColor's contrast there is too low). */
val ErrorTextOnWood = Color(0xFFFFB4A8)

/**
 * A wood-plank styled panel used for the equation/answer readouts and Lobby's status text.
 *
 * Height has a 44.dp floor but grows beyond it for taller content (e.g. a wrapped multi-line
 * error message) instead of clipping it.
 */
@Composable
fun PlankPanel(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(PlankLight, PlankDark)))
            .border(2.dp, PlankDark, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides PlankText) {
            content()
        }
    }
}

/** A wood-plank styled button matching ".mini-btn" in screen-style.html. */
@Composable
fun PlankButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentTop: Color = PlankLight,
    accentBottom: Color = PlankDark,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val alpha = if (enabled) 1f else 0.5f
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = PlankText.copy(alpha = alpha),
            disabledContainerColor = Color.Transparent,
            disabledContentColor = PlankText.copy(alpha = alpha),
        ),
        contentPadding = contentPadding,
        modifier = modifier
            .background(
                brush = Brush.verticalGradient(listOf(accentTop.copy(alpha = alpha), accentBottom.copy(alpha = alpha))),
                shape = RoundedCornerShape(8.dp),
            )
            .border(2.dp, PoleColor.copy(alpha = alpha), RoundedCornerShape(8.dp)),
        content = content,
    )
}

/**
 * A small hand-drawn house glyph, matching this app's Canvas-only icon style (no Material icon
 * font is used anywhere else in the app).
 */
@Composable
fun HouseGlyph(modifier: Modifier = Modifier, roofColor: Color = PlankText, doorColor: Color = PlankDark) {
    Canvas(modifier = modifier.size(20.dp)) {
        val roof = Path().apply {
            moveTo(size.width * 0.5f, 0f)
            lineTo(size.width, size.height * 0.48f)
            lineTo(size.width * 0.82f, size.height * 0.48f)
            lineTo(size.width * 0.82f, size.height)
            lineTo(size.width * 0.18f, size.height)
            lineTo(size.width * 0.18f, size.height * 0.48f)
            lineTo(0f, size.height * 0.48f)
            close()
        }
        drawPath(path = roof, color = roofColor)
        drawRect(
            color = doorColor,
            topLeft = Offset(size.width * 0.4f, size.height * 0.58f),
            size = Size(size.width * 0.2f, size.height * 0.42f),
        )
    }
}

/**
 * A square icon-only button showing [HouseGlyph] -- the consistent "return to Lobby" affordance
 * every screen gets (see issue: every screen needs a home button, shown as an icon rather than
 * text). Callers supply their own [Modifier.testTag][androidx.compose.ui.platform.testTag] and
 * placement, matching how [PlankButton]/[WoodCard] are used elsewhere in this file.
 */
@Composable
fun HomeButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    // PlankButton's default contentPadding is Material3's standard 24.dp-horizontal button
    // padding, meant for text labels -- on a 44.dp icon-only square that alone exceeds the
    // button's width and squeezes the glyph down to nothing. A small flat padding leaves room
    // for the 20.dp glyph to actually render.
    PlankButton(onClick = onClick, modifier = modifier.size(44.dp), contentPadding = PaddingValues(8.dp)) {
        HouseGlyph()
    }
}

/**
 * This app's stand-in for Material3's [AlertDialog]: same wood-card look as [WoodCard] (flat
 * [CardWood] fill, [PoleColor] border, cream [PlankText]) instead of the stock dialog's plain
 * white Material card, which looks out of place popping up over every other plank/wood-styled
 * screen. Callers supply their own [PlankButton]s for `confirmButton`/`dismissButton` so dialog
 * actions match the rest of the app's buttons too, rather than stock [TextButton]s.
 */
@Composable
fun ForestDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        title = title,
        text = text,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        containerColor = CardWood,
        titleContentColor = PlankText,
        textContentColor = PlankText,
    )
}

/**
 * A selectable wood card matching ".mini-roster" in screen-style.html. A selected card gets a
 * gold border plus a small checkmark badge in its top-right corner (matching the reference
 * mockup's selection indicator on both the animal grid and the difficulty cards), so selection
 * reads clearly even at a glance, not just via the border color change.
 */
@Composable
fun WoodCard(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val borderWidth = if (selected) 3.dp else 2.dp
    val borderColor = if (selected) GoldHighlight else PoleColor
    Box(
        modifier = modifier
            .selectable(selected = selected, onClick = onClick)
            .clip(RoundedCornerShape(10.dp))
            .background(CardWood)
            .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides PlankText) {
            content()
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(GoldHighlight),
                contentAlignment = Alignment.Center,
            ) {
                Text("✓", color = WoodText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** A simple monitor glyph (screen + stand), used for the "Play vs Computer" action. */
@Composable
fun ComputerGlyph(modifier: Modifier = Modifier, color: Color = PlankText) {
    Canvas(modifier = modifier.size(20.dp)) {
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, 0f),
            size = Size(size.width, size.height * 0.68f),
            style = Stroke(width = size.width * 0.11f),
        )
        drawRect(
            color = color,
            topLeft = Offset(size.width * 0.38f, size.height * 0.68f),
            size = Size(size.width * 0.24f, size.height * 0.16f),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.2f, size.height),
            end = Offset(size.width * 0.8f, size.height),
            strokeWidth = size.width * 0.1f,
            cap = StrokeCap.Round,
        )
    }
}

/** A simple two-person glyph, used for the "Host Game" action. */
@Composable
fun PeopleGlyph(modifier: Modifier = Modifier, color: Color = PlankText) {
    Canvas(modifier = modifier.size(20.dp)) {
        val headRadius = size.minDimension * 0.15f
        listOf(0.35f to 0f, 0.65f to 0.08f).forEach { (cx, dy) ->
            val centerX = size.width * cx
            drawCircle(color = color, radius = headRadius, center = Offset(centerX, size.height * (0.28f + dy)))
            val body = Path().apply {
                moveTo(centerX - headRadius * 1.3f, size.height * (0.95f + dy * 0.3f))
                quadraticTo(centerX, size.height * (0.5f + dy), centerX + headRadius * 1.3f, size.height * (0.95f + dy * 0.3f))
                close()
            }
            drawPath(body, color = color)
        }
    }
}

/** A simple "</>" code glyph, used for the "Join Game" action. */
@Composable
fun CodeGlyph(modifier: Modifier = Modifier, color: Color = PlankText) {
    Canvas(modifier = modifier.size(20.dp)) {
        val strokeWidth = size.width * 0.1f
        val left = Path().apply {
            moveTo(size.width * 0.38f, size.height * 0.2f)
            lineTo(size.width * 0.08f, size.height * 0.5f)
            lineTo(size.width * 0.38f, size.height * 0.8f)
        }
        val right = Path().apply {
            moveTo(size.width * 0.62f, size.height * 0.2f)
            lineTo(size.width * 0.92f, size.height * 0.5f)
            lineTo(size.width * 0.62f, size.height * 0.8f)
        }
        drawPath(left, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
        drawPath(right, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
    }
}

/** A simple ascending bar-chart glyph, used for the "Stats" action. */
@Composable
fun ChartGlyph(modifier: Modifier = Modifier, color: Color = PlankText) {
    Canvas(modifier = modifier.size(20.dp)) {
        val barWidth = size.width * 0.22f
        listOf(0.45f to 0f, 0.7f to 0.38f, 1f to 0.68f).forEach { (heightFrac, xFrac) ->
            drawRect(
                color = color,
                topLeft = Offset(size.width * xFrac, size.height * (1f - heightFrac)),
                size = Size(barWidth, size.height * heightFrac),
            )
        }
    }
}

/** A simple settings-sliders glyph, used for the "Settings" action. */
@Composable
fun SlidersGlyph(modifier: Modifier = Modifier, color: Color = PlankText) {
    Canvas(modifier = modifier.size(20.dp)) {
        val rowYs = listOf(0.22f, 0.55f, 0.88f)
        val knobXs = listOf(0.3f, 0.7f, 0.45f)
        rowYs.forEachIndexed { index, yFrac ->
            val y = size.height * yFrac
            drawLine(color = color, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = size.width * 0.08f, cap = StrokeCap.Round)
            drawCircle(color = color, radius = size.width * 0.1f, center = Offset(size.width * knobXs[index], y))
        }
    }
}

/** A simple trophy-cup glyph (bowl, two handles, stem, base), used for the Stats screen's Wins card. */
@Composable
fun TrophyGlyph(modifier: Modifier = Modifier, color: Color = PlankText) {
    Canvas(modifier = modifier.size(20.dp)) {
        val cupWidth = size.width * 0.56f
        val cupLeft = (size.width - cupWidth) / 2f
        val cupHeight = size.height * 0.5f
        val cup = Path().apply {
            moveTo(cupLeft, 0f)
            lineTo(cupLeft + cupWidth, 0f)
            lineTo(cupLeft + cupWidth * 0.7f, cupHeight)
            lineTo(cupLeft + cupWidth * 0.3f, cupHeight)
            close()
        }
        drawPath(cup, color = color)
        val handleStroke = size.width * 0.09f
        drawArc(
            color = color,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cupLeft - cupWidth * 0.32f, size.height * 0.02f),
            size = Size(cupWidth * 0.32f, size.height * 0.3f),
            style = Stroke(width = handleStroke),
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cupLeft + cupWidth, size.height * 0.02f),
            size = Size(cupWidth * 0.32f, size.height * 0.3f),
            style = Stroke(width = handleStroke),
        )
        drawRect(
            color = color,
            topLeft = Offset(size.width * 0.44f, cupHeight),
            size = Size(size.width * 0.12f, size.height * 0.22f),
        )
        drawRect(
            color = color,
            topLeft = Offset(size.width * 0.26f, size.height * 0.86f),
            size = Size(size.width * 0.48f, size.height * 0.14f),
        )
    }
}

/** A circled-X "miss" glyph, used for the Stats screen's Losses card. */
@Composable
fun MissGlyph(modifier: Modifier = Modifier, color: Color = PlankText) {
    Canvas(modifier = modifier.size(20.dp)) {
        val strokeWidth = size.width * 0.1f
        drawCircle(color = color, radius = size.minDimension * 0.46f, style = Stroke(width = strokeWidth))
        val inset = size.width * 0.28f
        drawLine(
            color = color,
            start = Offset(inset, inset),
            end = Offset(size.width - inset, size.height - inset),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(size.width - inset, inset),
            end = Offset(inset, size.height - inset),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

/** A small pennant-on-a-pole glyph, used for the Stats screen's Aborted card. */
@Composable
fun SmallFlagGlyph(modifier: Modifier = Modifier, poleColor: Color = PlankText, flagColor: Color = FlagColor) {
    Canvas(modifier = modifier.size(20.dp)) {
        val poleX = size.width * 0.16f
        val poleWidth = size.width * 0.12f
        drawRect(color = poleColor, topLeft = Offset(poleX, 0f), size = Size(poleWidth, size.height))
        val pennant = Path().apply {
            moveTo(poleX + poleWidth, size.height * 0.05f)
            lineTo(size.width * 0.95f, size.height * 0.3f)
            lineTo(poleX + poleWidth, size.height * 0.55f)
            close()
        }
        drawPath(pennant, color = flagColor)
    }
}
