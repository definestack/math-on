package com.mathtugofwar.app.sound

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.domain.Side
import com.mathtugofwar.app.net.FakeConnectionTransport
import com.mathtugofwar.app.net.GameEngine
import com.mathtugofwar.app.ui.game.GameScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

class RecordingSoundEffects : SoundEffects {
    val events = mutableListOf<String>()
    override fun onCorrectAnswer() { events += "correct" }
    override fun onWrongAnswer() { events += "wrong" }
    override fun onMatchWon() { events += "won" }
    override fun onMatchLost() { events += "lost" }
}

@RunWith(RobolectricTestRunner::class)
class SoundEffectsWiringTest {

    @get:Rule val composeRule = createComposeRule()

    // See GameScreenTest for why Dispatchers.Unconfined is used here: it lets the engine
    // publish MatchState updates synchronously so no coroutines-test dispatcher draining is
    // needed in a Compose UI test.
    private val engineScope = CoroutineScope(Job() + Dispatchers.Unconfined)

    @After
    fun tearDown() {
        engineScope.cancel()
    }

    @Test
    fun `GameScreen triggers correct and wrong sound events on submit`() {
        val transport = FakeConnectionTransport()
        val engine = GameEngine(transport, isHost = true, scope = engineScope)
        val soundEffects = RecordingSoundEffects()
        composeRule.setContent {
            GameScreen(
                engine,
                Side.HOST,
                Animal.FOX,
                Animal.PENGUIN,
                DifficultyTier.SPROUT,
                onMatchEnded = {},
                soundEffects = soundEffects,
            )
        }
        val question = composeRule.onNodeWithTag("equation-text").fetchSemanticsNode()
            .config[SemanticsProperties.Text].first().text
        val answer = solveSproutQuestion(question)

        // A wrong answer (99 is guaranteed wrong for Sprout-tier, whose answers are 0..10).
        composeRule.onNodeWithTag("keypad-digit-9").performClick()
        composeRule.onNodeWithTag("keypad-digit-9").performClick()
        composeRule.onNodeWithTag("keypad-submit").performClick()
        assertEquals(listOf("wrong"), soundEffects.events)

        // Then the correct answer to the same (unchanged) question.
        answer.toString().forEach { digit ->
            composeRule.onNodeWithTag("keypad-digit-$digit").performClick()
        }
        composeRule.onNodeWithTag("keypad-submit").performClick()
        assertEquals(listOf("wrong", "correct"), soundEffects.events)
    }

    /** Solves a Sprout-tier question rendered as e.g. "3 + 4 = ?" or "7 − 2 = ?". */
    private fun solveSproutQuestion(question: String): Int {
        val match = Regex("""(\d+)\s*([+−-])\s*(\d+)""").find(question)
            ?: error("Unrecognized Sprout question: \"$question\"")
        val (a, op, b) = match.destructured
        return if (op == "+") a.toInt() + b.toInt() else a.toInt() - b.toInt()
    }
}
