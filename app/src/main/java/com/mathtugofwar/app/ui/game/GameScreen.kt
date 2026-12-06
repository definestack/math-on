package com.mathtugofwar.app.ui.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.CritterShape
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.domain.Equation
import com.mathtugofwar.app.domain.EquationGenerator
import com.mathtugofwar.app.domain.Operator
import com.mathtugofwar.app.domain.Side
import com.mathtugofwar.app.domain.WIN_THRESHOLD
import com.mathtugofwar.app.domain.critterShapeFor
import com.mathtugofwar.app.net.GameEngine
import com.mathtugofwar.app.sound.NoOpSoundEffects
import com.mathtugofwar.app.sound.SoundEffects
import com.mathtugofwar.app.ui.critter.Critter
import com.mathtugofwar.app.ui.input.AnswerInputBuffer
import com.mathtugofwar.app.ui.theme.FlagColor
import com.mathtugofwar.app.ui.theme.ForestBackground
import com.mathtugofwar.app.ui.theme.GuestTeamColor
import com.mathtugofwar.app.ui.theme.HostTeamColor
import com.mathtugofwar.app.ui.theme.PlankDark
import com.mathtugofwar.app.ui.theme.PlankPanel
import com.mathtugofwar.app.ui.theme.PlankText
import com.mathtugofwar.app.ui.theme.PoleColor
import com.mathtugofwar.app.ui.theme.RopeColor

private val CRITTER_SIZE = 40.dp
private val KEY_HEIGHT = 44.dp

private fun teamColorFor(side: Side): Color = if (side == Side.HOST) HostTeamColor else GuestTeamColor

private fun Side.opponent(): Side = if (this == Side.HOST) Side.GUEST else Side.HOST

/**
 * The in-match screen: this player's equation, a numeric keypad, and the shared rope.
 *
 * This screen owns the local, per-device play state -- the [EquationGenerator], the current
 * [Equation] for [myTier], and the [AnswerInputBuffer] driven by the keypad. On submit, a correct
 * answer calls [GameEngine.submitCorrectAnswer] and brings up a fresh equation; a wrong answer only
 * clears the input so the player can retry the same equation (the lost time is the only cost).
 *
 * The rope position comes solely from [GameEngine.matchState]. This player's team is always drawn
 * on the left, so the rope (with its flag marker) slides left as [mySide] pulls ahead. The first
 * time the match state reports a winner, [onMatchEnded] is called exactly once.
 *
 * This player's trio is three [myAnimal]s; the opposing trio is three [opponentAnimal]s (the
 * opponent's own roster pick). Each trio wears its own team's neckerchief color.
 */
@Composable
fun GameScreen(
    engine: GameEngine,
    mySide: Side,
    myAnimal: Animal,
    opponentAnimal: Animal,
    myTier: DifficultyTier,
    onMatchEnded: (winner: Side) -> Unit,
    soundEffects: SoundEffects = NoOpSoundEffects,
) {
    val matchState by engine.matchState.collectAsState()

    val generator = remember { EquationGenerator() }
    var equation by remember(myTier) { mutableStateOf(generator.next(myTier)) }
    val buffer = remember { AnswerInputBuffer() }
    val typed by buffer.text.collectAsState()

    val currentOnMatchEnded by rememberUpdatedState(onMatchEnded)
    val currentSoundEffects by rememberUpdatedState(soundEffects)
    var matchEndReported by remember { mutableStateOf(false) }
    val winner = matchState.winner
    LaunchedEffect(winner) {
        if (winner != null && !matchEndReported) {
            matchEndReported = true
            if (winner == mySide) currentSoundEffects.onMatchWon() else currentSoundEffects.onMatchLost()
            currentOnMatchEnded(winner)
        }
    }

    fun submit() {
        if (buffer.currentValue() == equation.answer) {
            soundEffects.onCorrectAnswer()
            engine.submitCorrectAnswer()
            equation = generator.next(myTier, recentHistory = listOf(equation))
        } else {
            soundEffects.onWrongAnswer()
        }
        buffer.clear()
    }

    // Positive when this player's side is ahead, regardless of whether it is HOST or GUEST.
    val pullTowardMe = if (mySide == Side.HOST) matchState.pullCount else -matchState.pullCount

    Box(modifier = Modifier.fillMaxSize()) {
        ForestBackground(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RopeScene(
                pullTowardMe = pullTowardMe,
                myAnimal = myAnimal,
                myTeamColor = teamColorFor(mySide),
                opponentAnimal = opponentAnimal,
                opponentTeamColor = teamColorFor(mySide.opponent()),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            PlankPanel {
                Text(
                    text = equation.displayText(),
                    color = PlankText,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("equation-text"),
                )
            }
            PlankPanel {
                Text(
                    text = typed,
                    color = PlankText,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("answer-input"),
                )
            }
            Keypad(
                onDigit = buffer::digit,
                onBackspace = buffer::backspace,
                onSubmit = ::submit,
            )
        }
    }
}

/** Renders [this] as shown to the player, e.g. "7 + 3 = ?" or "(4 × 5) − 6 = ?". */
private fun Equation.displayText(): String {
    val first = "$operand1 ${operator1.symbol()} $operand2"
    return if (operator2 != null && operand3 != null) {
        "($first) ${operator2.symbol()} $operand3 = ?"
    } else {
        "$first = ?"
    }
}

private fun Operator.symbol(): String = when (this) {
    Operator.ADD -> "+"
    Operator.SUBTRACT -> "−"
    Operator.MULTIPLY -> "×"
    Operator.DIVIDE -> "÷"
}

/** Fraction of [RopeScene]'s width/height where the rope's fixed grip anchors sit. */
private const val ANCHOR_WIDTH_FRACTION = 0.16f
private const val ANCHOR_HEIGHT_FRACTION = 0.55f

/** How far below the straight line between anchors the rope's sag control point sits. */
private const val SAG_HEIGHT_FRACTION = 0.25f

/**
 * Two critter trios gripping a rope that sags between them, with a hand-drawn flag riding the
 * rope's curve.
 *
 * Both trios stay planted at their own side. Only the flag/knot moves: its position along the
 * rope's curve is driven by [pullTowardMe], sliding toward this player's side (left) as it grows
 * toward +[WIN_THRESHOLD], and toward the opponent's side (right) toward -[WIN_THRESHOLD].
 */
@Composable
private fun RopeScene(
    pullTowardMe: Int,
    myAnimal: Animal,
    myTeamColor: Color,
    opponentAnimal: Animal,
    opponentTeamColor: Color,
    modifier: Modifier = Modifier,
) {
    val pullFraction by animateFloatAsState(
        targetValue = pullTowardMe.toFloat() / WIN_THRESHOLD,
        label = "rope-pull-fraction",
    )

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val sceneHeight = CRITTER_SIZE + 24.dp
        val leftAnchor = Offset(maxWidth.value * ANCHOR_WIDTH_FRACTION, sceneHeight.value * ANCHOR_HEIGHT_FRACTION)
        val rightAnchor = Offset(
            maxWidth.value * (1f - ANCHOR_WIDTH_FRACTION),
            sceneHeight.value * ANCHOR_HEIGHT_FRACTION,
        )
        val sagControl = Offset(
            maxWidth.value * 0.5f,
            sceneHeight.value * ANCHOR_HEIGHT_FRACTION + sceneHeight.value * SAG_HEIGHT_FRACTION,
        )
        // t=0 at the fixed left (my) anchor, t=1 at the fixed right (opponent) anchor; the flag
        // sits centered when tied and slides toward whichever side is ahead.
        val t = 0.5f - 0.5f * pullFraction
        val flagPoint = quadraticBezier(t, leftAnchor, sagControl, rightAnchor)
        val flagSize = 28.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(sceneHeight),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ropePath = Path().apply {
                    moveTo(size.width * ANCHOR_WIDTH_FRACTION, size.height * ANCHOR_HEIGHT_FRACTION)
                    quadraticTo(
                        size.width * 0.5f,
                        size.height * ANCHOR_HEIGHT_FRACTION + size.height * SAG_HEIGHT_FRACTION,
                        size.width * (1f - ANCHOR_WIDTH_FRACTION),
                        size.height * ANCHOR_HEIGHT_FRACTION,
                    )
                }
                drawPath(
                    path = ropePath,
                    color = RopeColor,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            CritterTrio(
                shape = critterShapeFor(myAnimal, myTeamColor),
                mirrored = false,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .testTag("my-trio-$myAnimal"),
            )
            CritterTrio(
                shape = critterShapeFor(opponentAnimal, opponentTeamColor),
                mirrored = true,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .testTag("opponent-trio-$opponentAnimal"),
            )
            FlagMarker(
                modifier = Modifier
                    .offset(x = (flagPoint.x - flagSize.value / 2f).dp, y = (flagPoint.y - sceneHeight.value / 2f).dp)
                    .size(width = flagSize, height = sceneHeight)
                    .testTag("flag-marker"),
            )
        }
    }
}

/** A point at parameter [t] (0..1) along the quadratic Bézier curve from [p0] through [p1] to [p2]. */
private fun quadraticBezier(t: Float, p0: Offset, p1: Offset, p2: Offset): Offset {
    val u = 1 - t
    return Offset(
        x = u * u * p0.x + 2 * u * t * p1.x + t * t * p2.x,
        y = u * u * p0.y + 2 * u * t * p1.y + t * t * p2.y,
    )
}

/** Three copies of [shape] leaning back on the rope; [mirrored] flips them to face left. */
@Composable
private fun CritterTrio(shape: CritterShape, mirrored: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.graphicsLayer { scaleX = if (mirrored) -1f else 1f },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(3) {
            Critter(shape = shape, leaning = true, modifier = Modifier.size(CRITTER_SIZE))
        }
    }
}

/** A hand-drawn flag on a wooden pole, planted on the rope's center line. */
@Composable
private fun FlagMarker(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val poleX = size.width * 0.3f
        val poleWidth = size.width * 0.12f
        drawRect(
            color = PoleColor,
            topLeft = Offset(poleX - poleWidth / 2f, 0f),
            size = Size(poleWidth, size.height),
        )
        val flagTop = size.height * 0.04f
        val flagHeight = size.height * 0.32f
        val pennant = Path().apply {
            moveTo(poleX + poleWidth / 2f, flagTop)
            lineTo(size.width, flagTop + flagHeight / 2f)
            lineTo(poleX + poleWidth / 2f, flagTop + flagHeight)
            close()
        }
        drawPath(path = pennant, color = FlagColor)
        // A little knob on top of the pole.
        drawCircle(color = PoleColor, radius = poleWidth, center = Offset(poleX, flagTop))
    }
}

/** A 3x4 numeric keypad: digits 1-9, then backspace, 0, and submit. */
@Composable
private fun Keypad(onDigit: (Int) -> Unit, onBackspace: () -> Unit, onSubmit: () -> Unit) {
    val keyColors = ButtonDefaults.buttonColors(containerColor = PlankDark, contentColor = PlankText)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { digit ->
                    KeypadKey(
                        label = digit.toString(),
                        tag = "keypad-digit-$digit",
                        colors = keyColors,
                        onClick = { onDigit(digit) },
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KeypadKey(label = "←", tag = "keypad-backspace", colors = keyColors, onClick = onBackspace)
            KeypadKey(label = "0", tag = "keypad-digit-0", colors = keyColors, onClick = { onDigit(0) })
            KeypadKey(
                label = "OK",
                tag = "keypad-submit",
                colors = ButtonDefaults.buttonColors(containerColor = HostTeamColor, contentColor = PlankText),
                onClick = onSubmit,
            )
        }
    }
}

@Composable
private fun RowScope.KeypadKey(
    label: String,
    tag: String,
    colors: ButtonColors,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        colors = colors,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .weight(1f)
            .height(KEY_HEIGHT)
            .testTag(tag),
    ) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}
