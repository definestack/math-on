package com.mathtugofwar.app.ui.game

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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

/** Neckerchief color worn by the host's team. */
private val HOST_TEAM_COLOR = Color(0xFF3E7D44)

/** Neckerchief color worn by the guest's team. */
private val GUEST_TEAM_COLOR = Color(0xFFD99A2B)

private val PLANK_LIGHT = Color(0xFFB07A45)
private val PLANK_DARK = Color(0xFF7A4E26)
private val PLANK_TEXT = Color(0xFFFFF4DF)
private val ROPE_COLOR = Color(0xFFC9A066)
private val POLE_COLOR = Color(0xFF6B4423)
private val FLAG_COLOR = Color(0xFFD94A3A)

private val CRITTER_SIZE = 40.dp
private val KEY_HEIGHT = 44.dp

private fun teamColorFor(side: Side): Color = if (side == Side.HOST) HOST_TEAM_COLOR else GUEST_TEAM_COLOR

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
                    color = PLANK_TEXT,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("equation-text"),
                )
            }
            PlankPanel {
                Text(
                    text = typed,
                    color = PLANK_TEXT,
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

/** A wood-plank styled panel used for the equation and answer readouts. */
@Composable
private fun PlankPanel(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(listOf(PLANK_LIGHT, PLANK_DARK)))
            .border(2.dp, PLANK_DARK, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Two critter trios gripping a rope, with a hand-drawn flag marking the rope's center.
 *
 * The whole rope assembly (rope, both trios, and the flag) slides horizontally by an amount
 * proportional to [pullTowardMe]: fully pulled to this player's side (left) at +[WIN_THRESHOLD],
 * fully to the opponent's side (right) at -[WIN_THRESHOLD].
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
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        // At the win threshold the flag travels a quarter of the scene width off center.
        val maxTravel: Dp = maxWidth / 4
        val targetOffset = -maxTravel * (pullTowardMe.toFloat() / WIN_THRESHOLD)
        val ropeOffset by animateDpAsState(targetValue = targetOffset, label = "rope-offset")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(CRITTER_SIZE + 24.dp)
                .offset(x = ropeOffset),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CRITTER_SIZE + 24.dp),
            ) {
                val ropeY = size.height * 0.62f
                drawLine(
                    color = ROPE_COLOR,
                    start = Offset(-size.width, ropeY),
                    end = Offset(size.width * 2f, ropeY),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                CritterTrio(
                    shape = critterShapeFor(myAnimal, myTeamColor),
                    mirrored = false,
                    modifier = Modifier.testTag("my-trio-$myAnimal"),
                )
                FlagMarker(
                    modifier = Modifier
                        .width(28.dp)
                        .height(CRITTER_SIZE + 24.dp)
                        .testTag("flag-marker"),
                )
                CritterTrio(
                    shape = critterShapeFor(opponentAnimal, opponentTeamColor),
                    mirrored = true,
                    modifier = Modifier.testTag("opponent-trio-$opponentAnimal"),
                )
            }
        }
    }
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
            color = POLE_COLOR,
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
        drawPath(path = pennant, color = FLAG_COLOR)
        // A little knob on top of the pole.
        drawCircle(color = POLE_COLOR, radius = poleWidth, center = Offset(poleX, flagTop))
    }
}

/** A forest-clearing backdrop: sky, grassy ground, and leafy canopy framing the top corners. */
@Composable
private fun ForestBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFCDEBC5), Color(0xFF9CCB86))))
        drawRect(
            color = Color(0xFF6E9E4F),
            topLeft = Offset(0f, size.height * 0.32f),
            size = Size(size.width, size.height * 0.68f),
        )
        drawCanopy(corner = Offset(0f, 0f))
        drawCanopy(corner = Offset(size.width, 0f))
    }
}

private fun DrawScope.drawCanopy(corner: Offset) {
    val leafColors = listOf(Color(0xFF2F5D2A), Color(0xFF3E7D44), Color(0xFF4F8F4A))
    val radius = size.minDimension * 0.16f
    val direction = if (corner.x == 0f) 1f else -1f
    listOf(
        Offset(0f, 0f),
        Offset(radius * 1.1f, radius * 0.2f),
        Offset(radius * 0.3f, radius * 1.0f),
    ).forEachIndexed { index, delta ->
        drawCircle(
            color = leafColors[index % leafColors.size],
            radius = radius,
            center = Offset(corner.x + direction * delta.x, corner.y + delta.y),
        )
    }
}

/** A 3x4 numeric keypad: digits 1-9, then backspace, 0, and submit. */
@Composable
private fun Keypad(onDigit: (Int) -> Unit, onBackspace: () -> Unit, onSubmit: () -> Unit) {
    val keyColors = ButtonDefaults.buttonColors(containerColor = PLANK_DARK, contentColor = PLANK_TEXT)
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
                colors = ButtonDefaults.buttonColors(containerColor = HOST_TEAM_COLOR, contentColor = PLANK_TEXT),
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
