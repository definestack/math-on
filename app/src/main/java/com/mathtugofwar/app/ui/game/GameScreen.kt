package com.mathtugofwar.app.ui.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.domain.Equation
import com.mathtugofwar.app.domain.EquationGenerator
import com.mathtugofwar.app.domain.Operator
import com.mathtugofwar.app.domain.Side
import com.mathtugofwar.app.domain.WIN_THRESHOLD
import com.mathtugofwar.app.net.GameEngine
import com.mathtugofwar.app.sound.NoOpSoundEffects
import com.mathtugofwar.app.sound.SoundEffects
import com.mathtugofwar.app.ui.critter.Critter
import com.mathtugofwar.app.ui.input.AnswerInputBuffer
import com.mathtugofwar.app.ui.theme.FlagColor
import com.mathtugofwar.app.ui.theme.ForestDialog
import com.mathtugofwar.app.ui.theme.GameBackground
import com.mathtugofwar.app.ui.theme.GuestTeamColor
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.HostTeamColor
import com.mathtugofwar.app.ui.theme.PlankButton
import com.mathtugofwar.app.ui.theme.PlankPanel
import com.mathtugofwar.app.ui.theme.PlankText
import com.mathtugofwar.app.ui.theme.PoleColor
import com.mathtugofwar.app.ui.theme.RopeColor
import com.mathtugofwar.app.ui.theme.WoodenPlankStyle
import com.mathtugofwar.app.ui.theme.tinted

private val CRITTER_SIZE = 40.dp
private val KEY_HEIGHT = 44.dp

/** A [CritterTrio]'s total width: three critters plus the two 2.dp gaps [CritterTrio] spaces them by. */
private val TRIO_WIDTH = CRITTER_SIZE * 3 + 2.dp * 2

/** How long each number of the pre-match countdown stays up. */
internal const val COUNTDOWN_STEP_MS = 1000L

private fun teamColorFor(side: Side): Color = if (side == Side.HOST) HostTeamColor else GuestTeamColor

private fun Side.opponent(): Side = if (this == Side.HOST) Side.GUEST else Side.HOST

/**
 * Suspends until [durationMs] of frame time has passed. Driven by the frame clock (not
 * `kotlinx.coroutines.delay`): Compose's test tooling only auto-advances frame-based work while
 * idling, not real-time coroutine delays, so a `delay()`-based timer would never resolve under
 * `ComposeTestRule`'s default auto-advancing clock (the same trap `Navigation.kt`'s splash timer
 * documents and avoids the same way).
 */
private suspend fun awaitFrames(durationMs: Long) {
    var startNanos = -1L
    while (true) {
        val nanos = withFrameNanos { it }
        if (startNanos < 0) startNanos = nanos
        if (nanos - startNanos >= durationMs * 1_000_000L) break
    }
}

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
 *
 * Every time this composable is freshly mounted -- i.e. every match, including Play Again/Rematch,
 * since `Navigation.kt` wraps each match's `GameScreen` in `key(match) { ... }` -- a local 3-2-1
 * countdown overlays the rope scene and the keypad is disabled until it finishes. No network
 * message drives it: both sides only ever reach this composable once the existing `ReadyToStart`
 * start handshake has completed, so starting the countdown locally on each side at that moment
 * keeps the two in step (modulo ordinary message latency), without inventing a new wire message.
 *
 * A "Quit" button lets the player deliberately end the match early (there was previously no way
 * to leave [GameScreen] except by winning, losing, or the connection dropping). Tapping it opens a
 * confirming dialog -- so an accidental tap can't lose progress -- and only calls [onQuit] once
 * the player confirms; `Navigation.kt` records that as an Aborted match outcome.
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
    onQuit: () -> Unit = {},
) {
    val matchState by engine.matchState.collectAsState()

    val generator = remember { EquationGenerator() }
    var equation by remember(myTier) { mutableStateOf(generator.next(myTier)) }
    val buffer = remember { AnswerInputBuffer() }
    val typed by buffer.text.collectAsState()

    var showQuitConfirm by remember { mutableStateOf(false) }

    var countdownSecondsLeft by remember { mutableStateOf(3) }
    LaunchedEffect(Unit) {
        for (remaining in 3 downTo 1) {
            countdownSecondsLeft = remaining
            awaitFrames(COUNTDOWN_STEP_MS)
        }
        countdownSecondsLeft = 0
    }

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

    // GameBackground's grass horizon needs to land exactly where the critters' feet render, but
    // that position depends on this screen's actual measured layout (device size/density, system
    // font scale, nav-bar insets) -- a fixed fraction only ever matches one specific combination of
    // those (see GameBackground's doc comment). This Box is edge-to-edge with no padding of its
    // own, so its own height is the full window height and the rope scene's position within it
    // (via positionInWindow()) is directly comparable to it.
    var windowHeightPx by remember { mutableFloatStateOf(0f) }
    var groundLineYInWindow by remember { mutableFloatStateOf(0f) }
    val groundTopFraction = if (windowHeightPx > 0f) (groundLineYInWindow / windowHeightPx) else 0.4f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { windowHeightPx = it.size.height.toFloat() },
    ) {
        GameBackground(modifier = Modifier.fillMaxSize(), groundTopFraction = groundTopFraction)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                // A house glyph, not the word "Quit": every screen's home/back affordance reads as
                // the same icon (see HomeButton), though this one keeps its own match-specific
                // semantics -- confirm, then record Aborted -- rather than navigating home directly.
                HomeButton(
                    onClick = { showQuitConfirm = true },
                    modifier = Modifier.testTag("quit-button"),
                )
            }
            RopeScene(
                pullTowardMe = pullTowardMe,
                myAnimal = myAnimal,
                myTeamColor = teamColorFor(mySide),
                opponentAnimal = opponentAnimal,
                opponentTeamColor = teamColorFor(mySide.opponent()),
                onFeetPositioned = { groundLineYInWindow = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("rope-scene"),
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
            AnswerPanel(typed = typed, onBackspace = buffer::backspace, enabled = countdownSecondsLeft == 0)
            SubmitButton(onSubmit = ::submit, enabled = countdownSecondsLeft == 0)
            Keypad(
                onDigit = buffer::digit,
                enabled = countdownSecondsLeft == 0,
            )
        }
        if (countdownSecondsLeft > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("countdown-overlay"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = countdownSecondsLeft.toString(),
                    color = PlankText,
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("countdown-value"),
                )
            }
        }
    }

    if (showQuitConfirm) {
        ForestDialog(
            onDismissRequest = { showQuitConfirm = false },
            title = { Text("Quit match?") },
            text = { Text("This will count as aborted.") },
            confirmButton = {
                PlankButton(
                    onClick = { showQuitConfirm = false; onQuit() },
                    modifier = Modifier.testTag("quit-confirm-button"),
                ) { Text("Quit") }
            },
            dismissButton = {
                PlankButton(
                    onClick = { showQuitConfirm = false },
                    modifier = Modifier.testTag("quit-cancel-button"),
                ) { Text("Cancel") }
            },
        )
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
 * Both trios stay planted at their own side, each one centered on its side's fixed rope anchor
 * (rather than flush against the scene's actual edge) so the rope passes behind the full width of
 * the trio -- every critter reads as gripping the rope, not just the one nearest the center. Only
 * the flag/knot moves: its position along the rope's curve is driven by [pullTowardMe], sliding
 * toward this player's side (left) as it grows toward +[WIN_THRESHOLD], and toward the opponent's
 * side (right) toward -[WIN_THRESHOLD].
 */
@Composable
private fun RopeScene(
    pullTowardMe: Int,
    myAnimal: Animal,
    myTeamColor: Color,
    opponentAnimal: Animal,
    opponentTeamColor: Color,
    onFeetPositioned: (yInWindow: Float) -> Unit,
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
        // The rope itself is drawn all the way out to each trio's outer edge (the third critter),
        // not just to the anchor each trio is centered on -- stopping at the anchor left a gap
        // between the rope's end and the outermost critter's hands, as if that one weren't gripping
        // it at all.
        val ropeLeftAnchor = Offset(leftAnchor.x - TRIO_WIDTH.value / 2f, leftAnchor.y)
        val ropeRightAnchor = Offset(rightAnchor.x + TRIO_WIDTH.value / 2f, rightAnchor.y)
        // t=0 at the rope's left end, t=1 at its right end; the flag sits centered when tied and
        // slides toward whichever side is ahead.
        val t = 0.5f - 0.5f * pullFraction
        val flagPoint = quadraticBezier(t, ropeLeftAnchor, sagControl, ropeRightAnchor)
        val flagSize = 28.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(sceneHeight)
                // This box's bottom edge is exactly where the critters' feet render (they're
                // BottomStart-aligned within it) -- reporting it in window coordinates lets
                // GameScreen tell GameBackground exactly where its grass horizon must land.
                .onGloballyPositioned { onFeetPositioned(it.positionInWindow().y + it.size.height) },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ropePath = Path().apply {
                    moveTo(ropeLeftAnchor.x.dp.toPx(), size.height * ANCHOR_HEIGHT_FRACTION)
                    quadraticTo(
                        size.width * 0.5f,
                        size.height * ANCHOR_HEIGHT_FRACTION + size.height * SAG_HEIGHT_FRACTION,
                        ropeRightAnchor.x.dp.toPx(),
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
                animal = myAnimal,
                teamColor = myTeamColor,
                mirrored = false,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (leftAnchor.x - TRIO_WIDTH.value / 2f).dp)
                    .testTag("my-trio-$myAnimal"),
            )
            CritterTrio(
                animal = opponentAnimal,
                teamColor = opponentTeamColor,
                mirrored = true,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (rightAnchor.x - TRIO_WIDTH.value / 2f).dp)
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

/**
 * Three copies of [animal] (in [teamColor]) leaning back on the rope; [mirrored] flips each one
 * to face left (correctly mirroring direction-dependent features, e.g. the fox's tail -- not
 * just the outer bounding box the old row-level flip relied on).
 */
@Composable
private fun CritterTrio(animal: Animal, teamColor: Color, mirrored: Boolean, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(3) {
            Critter(
                animal = animal,
                teamColor = teamColor,
                leaning = true,
                facingRight = !mirrored,
                modifier = Modifier.size(CRITTER_SIZE),
            )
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

/** A 3x4 numeric keypad: digits 1-9, then 0 alone filling the last row. Disabled during the countdown. */
@Composable
private fun Keypad(onDigit: (Int) -> Unit, enabled: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { digit ->
                    KeypadKey(
                        label = digit.toString(),
                        tag = "keypad-digit-$digit",
                        enabled = enabled,
                        onClick = { onDigit(digit) },
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KeypadKey(label = "0", tag = "keypad-digit-0", enabled = enabled, onClick = { onDigit(0) })
        }
    }
}

/**
 * The equation-answer readout, with a small inline Backspace docked at its trailing edge --
 * moved out of [Keypad]'s grid so fixing a mistake doesn't require reaching down into the digit
 * grid (see the keypad-accessibility design doc).
 */
@Composable
private fun AnswerPanel(typed: String, onBackspace: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    PlankPanel {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = typed,
                color = PlankText,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).testTag("answer-input"),
            )
            PlankButton(
                onClick = onBackspace,
                enabled = enabled,
                contentPadding = PaddingValues(8.dp),
                modifier = Modifier.size(44.dp).testTag("keypad-backspace"),
            ) {
                Text("←", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * A standalone, taller submit action -- promoted out of [Keypad]'s grid so confirming an answer
 * doesn't require reaching into the grid's corner (see the keypad-accessibility design doc).
 */
@Composable
private fun SubmitButton(onSubmit: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    PlankButton(
        onClick = onSubmit,
        enabled = enabled,
        plankStyle = WoodenPlankStyle.Default.tinted(HostTeamColor),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("keypad-submit"),
    ) {
        Text("OK", fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RowScope.KeypadKey(
    label: String,
    tag: String,
    plankStyle: WoodenPlankStyle = WoodenPlankStyle.Default,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    PlankButton(
        onClick = onClick,
        enabled = enabled,
        plankStyle = plankStyle,
        modifier = Modifier
            .weight(1f)
            .height(KEY_HEIGHT)
            .testTag(tag),
    ) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}
