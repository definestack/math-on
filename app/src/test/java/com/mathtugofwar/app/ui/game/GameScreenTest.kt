package com.mathtugofwar.app.ui.game

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.domain.Side
import com.mathtugofwar.app.net.FakeConnectionTransport
import com.mathtugofwar.app.net.GameEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric's default virtual window (320x470px) is far smaller than any real device (see
// docs/screenshots/05-game.png) and leaves only a sliver of height for RopeScene's weight(1f)
// after the keypad area's fixed-height content -- a realistic phone size avoids that collapsing
// to 0 and gives the rope-scene geometry tests below room to mean something.
@Config(qualifiers = "w360dp-h640dp")
@RunWith(RobolectricTestRunner::class)
class GameScreenTest {

    @get:Rule val composeRule = createComposeRule()

    // GameEngine launches its channel-drain loop and message collector on this scope. With
    // Dispatchers.Unconfined, the drain loop is resumed synchronously inside the caller's
    // `trySend` (submitCorrectAnswer runs on the test/main thread, outside any other unconfined
    // coroutine, so there is no event-loop queueing). By the time submitCorrectAnswer() returns,
    // the MatchState update has already been published -- no coroutines-test dispatcher draining
    // is needed, which matters because a Compose UI test has no TestScope/advanceUntilIdle().
    private val engineScope = CoroutineScope(Job() + Dispatchers.Unconfined)

    @After
    fun tearDown() {
        engineScope.cancel()
    }

    @Test
    fun `typing the correct answer and submitting calls submitCorrectAnswer and clears input`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
        }
        val question = composeRule.onNodeWithTag("equation-text").fetchSemanticsNode()
            .config[SemanticsProperties.Text].first().text
        // parse the two operands shown in `question`, type the correct sum via the keypad
        val answer = solveSproutQuestion(question)
        answer.toString().forEach { digit ->
            composeRule.onNodeWithTag("keypad-digit-$digit").performClick()
        }
        composeRule.onNodeWithTag("answer-input").assertTextEquals(answer.toString())
        composeRule.onNodeWithTag("keypad-submit").performClick()
        composeRule.onNodeWithTag("answer-input").assertTextEquals("")
        assertEquals(1, engine.matchState.value.pullCount)
    }

    @Test
    fun `a wrong answer just clears the input without pulling the rope`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
        }
        val question = composeRule.onNodeWithTag("equation-text").fetchSemanticsNode()
            .config[SemanticsProperties.Text].first().text
        val answer = solveSproutQuestion(question)
        // Sprout answers are always 0..10, so 99 is guaranteed wrong.
        assertNotEquals(99, answer)
        composeRule.onNodeWithTag("keypad-digit-9").performClick()
        composeRule.onNodeWithTag("keypad-digit-9").performClick()
        composeRule.onNodeWithTag("keypad-submit").performClick()
        composeRule.onNodeWithTag("answer-input").assertTextEquals("")
        assertEquals(0, engine.matchState.value.pullCount)
        // The same question stays up so the player can retry immediately.
        composeRule.onNodeWithTag("equation-text").assertTextEquals(question)
    }

    @Test
    fun `onMatchEnded fires once the engine's match state reports a winner`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        var ended: Side? = null
        var endedCount = 0
        composeRule.setContent {
            GameScreen(
                engine,
                Side.HOST,
                Animal.FOX,
                Animal.PENGUIN,
                DifficultyTier.SPROUT,
                onMatchEnded = {
                    ended = it
                    endedCount++
                },
            )
        }
        repeat(10) { engine.submitCorrectAnswer() }
        // Precondition: with the Unconfined engine scope, the engine has already published the
        // win synchronously. If this ever fails, the scope setup -- not GameScreen -- is at fault.
        assertEquals(Side.HOST, engine.matchState.value.winner)
        composeRule.waitForIdle()
        assertEquals(Side.HOST, ended)
        // Further correct answers after the win must not re-fire the callback.
        repeat(3) { engine.submitCorrectAnswer() }
        composeRule.waitForIdle()
        assertEquals(1, endedCount)
    }

    @Test
    fun `the custom-drawn flag marker is present on the rope, not an emoji glyph`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
        }
        composeRule.onNodeWithTag("flag-marker").assertExists()
    }

    @Test
    fun `the opponent's trio is drawn as the opponent's own pick, not a copy of mine`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
        }
        composeRule.onNodeWithTag("my-trio-${Animal.FOX}").assertExists()
        composeRule.onNodeWithTag("opponent-trio-${Animal.PENGUIN}").assertExists()
        composeRule.onNodeWithTag("opponent-trio-${Animal.FOX}").assertDoesNotExist()
    }

    @Test
    fun `critter trios stay planted while the flag slides as pulls accumulate`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.BUNNY, DifficultyTier.SPROUT, onMatchEnded = {})
        }
        fun bounds(tag: String) = composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val myTrioBefore = bounds("my-trio-${Animal.FOX}")
        val opponentTrioBefore = bounds("opponent-trio-${Animal.BUNNY}")
        val flagBefore = bounds("flag-marker")

        repeat(5) { engine.submitCorrectAnswer() }
        composeRule.waitForIdle()

        assertEquals(myTrioBefore, bounds("my-trio-${Animal.FOX}"))
        assertEquals(opponentTrioBefore, bounds("opponent-trio-${Animal.BUNNY}"))
        assertNotEquals(flagBefore.left, bounds("flag-marker").left)
    }

    @Test
    fun `every critter in each trio sits within reach of the rope, not just the innermost one`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
        }
        val myTrio = composeRule.onNodeWithTag("my-trio-${Animal.FOX}").fetchSemanticsNode().boundsInRoot
        val opponentTrio = composeRule.onNodeWithTag("opponent-trio-${Animal.PENGUIN}").fetchSemanticsNode().boundsInRoot
        val ropeScene = composeRule.onNodeWithTag("rope-scene").fetchSemanticsNode().boundsInRoot
        // The rope's fixed grip anchors sit at 16%/84% of the rope scene's width (see
        // ANCHOR_WIDTH_FRACTION). Each trio should straddle its own anchor -- not sit only to one
        // side of it -- so every critter in it, not just the one nearest the center, reads as
        // gripping the rope.
        val leftAnchorX = ropeScene.left + ropeScene.width * 0.16f
        val rightAnchorX = ropeScene.left + ropeScene.width * 0.84f
        assertTrue(myTrio.left < leftAnchorX && myTrio.right > leftAnchorX)
        assertTrue(opponentTrio.left < rightAnchorX && opponentTrio.right > rightAnchorX)
    }

    @Test
    fun `a 3-2-1 countdown blocks the keypad, then clears and enables it`() {
        composeRule.mainClock.autoAdvance = false
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
        }

        composeRule.onNodeWithTag("countdown-overlay").assertExists()
        composeRule.onNodeWithTag("countdown-value").assertTextEquals("3")
        composeRule.onNodeWithTag("keypad-digit-1").assertIsNotEnabled()
        composeRule.onNodeWithTag("keypad-submit").assertIsNotEnabled()
        composeRule.onNodeWithTag("keypad-backspace").assertIsNotEnabled()

        composeRule.mainClock.advanceTimeBy(COUNTDOWN_STEP_MS + 100)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("countdown-value").assertTextEquals("2")
        composeRule.onNodeWithTag("keypad-digit-1").assertIsNotEnabled()
        composeRule.onNodeWithTag("keypad-submit").assertIsNotEnabled()
        composeRule.onNodeWithTag("keypad-backspace").assertIsNotEnabled()

        composeRule.mainClock.advanceTimeBy(COUNTDOWN_STEP_MS + 100)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("countdown-value").assertTextEquals("1")
        composeRule.onNodeWithTag("keypad-digit-1").assertIsNotEnabled()
        composeRule.onNodeWithTag("keypad-submit").assertIsNotEnabled()
        composeRule.onNodeWithTag("keypad-backspace").assertIsNotEnabled()

        composeRule.mainClock.advanceTimeBy(COUNTDOWN_STEP_MS + 100)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("countdown-overlay").assertDoesNotExist()
        composeRule.onNodeWithTag("keypad-digit-1").assertIsEnabled()
        composeRule.onNodeWithTag("keypad-submit").assertIsEnabled()
        composeRule.onNodeWithTag("keypad-backspace").assertIsEnabled()
        // Nothing tapped during the countdown reached the engine.
        assertEquals(0, engine.matchState.value.pullCount)
    }

    @Test
    fun `Backspace sits in the same row as the typed answer, not down in the digit grid`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
        }
        val answerTop = composeRule.onNodeWithTag("answer-input").fetchSemanticsNode().boundsInRoot.top
        val backspaceTop = composeRule.onNodeWithTag("keypad-backspace").fetchSemanticsNode().boundsInRoot.top
        assertTrue(kotlin.math.abs(answerTop - backspaceTop) < 60f)
    }

    @Test
    fun `tapping Backspace removes only the last typed digit`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
        }
        composeRule.onNodeWithTag("keypad-digit-4").performClick()
        composeRule.onNodeWithTag("keypad-digit-2").performClick()
        composeRule.onNodeWithTag("answer-input").assertTextEquals("42")
        composeRule.onNodeWithTag("keypad-backspace").performClick()
        composeRule.onNodeWithTag("answer-input").assertTextEquals("4")
    }

    @Test
    fun `the OK button is taller than a digit key`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
        }
        val digitHeight = composeRule.onNodeWithTag("keypad-digit-1").fetchSemanticsNode().size.height
        val submitHeight = composeRule.onNodeWithTag("keypad-submit").fetchSemanticsNode().size.height
        assertTrue(submitHeight > digitHeight)
    }

    @Test
    fun `tapping Quit then confirming calls onQuit exactly once`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        var quitCount = 0
        composeRule.setContent {
            GameScreen(
                engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT,
                onMatchEnded = {}, onQuit = { quitCount++ },
            )
        }

        composeRule.onNodeWithTag("quit-button").performClick()
        composeRule.onNodeWithTag("quit-confirm-button").performClick()

        assertEquals(1, quitCount)
    }

    @Test
    fun `tapping Quit then Cancel does not call onQuit and the match keeps running`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        var quitCount = 0
        composeRule.setContent {
            GameScreen(
                engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT,
                onMatchEnded = {}, onQuit = { quitCount++ },
            )
        }

        composeRule.onNodeWithTag("quit-button").performClick()
        composeRule.onNodeWithTag("quit-cancel-button").performClick()

        assertEquals(0, quitCount)
        composeRule.onNodeWithTag("equation-text").assertExists()
    }

    @Test
    fun `the digit grid keeps extra breathing room above the bottom safe area`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        composeRule.setContent {
            GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
        }
        val rootBottom = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.bottom
        val zeroBottom = composeRule.onNodeWithTag("keypad-digit-0").fetchSemanticsNode().boundsInRoot.bottom
        val gapPx = rootBottom - zeroBottom
        // A lower bound alone also passes if the 0 key gets pushed off-screen entirely
        // (zeroBottom -> 0, so gapPx -> rootBottom, a large number). The upper bound closes that
        // case: the target is exactly 28dp, so a comfortable band around it still fails if the
        // grid collapses instead of keeping its margin.
        val lowPx = with(composeRule.density) { 20.dp.toPx() }
        val highPx = with(composeRule.density) { 40.dp.toPx() }
        assertTrue(gapPx in lowPx..highPx)
    }

    /** Solves a Sprout-tier question rendered as e.g. "3 + 4 = ?" or "7 − 2 = ?". */
    private fun solveSproutQuestion(question: String): Int {
        val match = Regex("""(\d+)\s*([+−-])\s*(\d+)""").find(question)
            ?: error("Unrecognized Sprout question: \"$question\"")
        val (a, op, b) = match.destructured
        return if (op == "+") a.toInt() + b.toInt() else a.toInt() - b.toInt()
    }
}
