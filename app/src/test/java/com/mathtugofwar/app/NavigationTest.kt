package com.mathtugofwar.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.domain.Side
import com.mathtugofwar.app.domain.WIN_THRESHOLD
import com.mathtugofwar.app.net.FakeConnectionTransport
import com.mathtugofwar.app.net.GameMessage
import com.mathtugofwar.app.net.encode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NavigationTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `full flow from lobby through roster and difficulty reaches the game screen`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }

        composeRule.onNodeWithText("Host Game").performClick()
        host.simulateIncomingRequestForTest("guest-endpoint", "Guest's Phone")
        composeRule.onNodeWithText("Connect").performClick()
        // NOTE: amended from the brief's literal version, which had no guest-side accept.
        // FakeConnectionTransport only flips to CONNECTED once *both* sides have called
        // acceptConnection (see LobbyScreenTest's host-flow test), so this simulates the guest
        // player tapping the discovered host's row on their own device.
        guest.acceptConnection("host-endpoint")
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithText("Confirm").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.onNodeWithText("Confirm").performClick()

        composeRule.onNodeWithTag("equation-text").assertExists()
    }

    @Test
    fun `Rematch after a result reuses the existing transport instead of returning to the lobby`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)

        winMatchByAnsweringOnKeypad()
        composeRule.onNodeWithText("Play Again").performClick()

        composeRule.onNodeWithTag("equation-text").assertExists()
        composeRule.onNodeWithText("Host Game").assertDoesNotExist()
        composeRule.onNodeWithText("Join Game").assertDoesNotExist()
        // The fresh match starts back at center: one correct answer is one pull, not a win.
        answerCurrentEquationCorrectly()
        composeRule.onNodeWithTag("equation-text").assertExists()
        composeRule.onNodeWithText("Play Again").assertDoesNotExist()
    }

    @Test
    fun `Choose New Team after a result returns to roster pick, not the lobby`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)

        winMatchByAnsweringOnKeypad()
        composeRule.onNodeWithText("Choose New Team").performClick()

        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").assertExists()
        composeRule.onNodeWithTag("roster-card-${Animal.PENGUIN}").assertExists()
        composeRule.onNodeWithText("Host Game").assertDoesNotExist()
        composeRule.onNodeWithText("Join Game").assertDoesNotExist()
    }

    @Test
    fun `the opponent's RosterPick arriving after the game started still updates their trio`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)
        composeRule.onNodeWithTag("opponent-trio-${Animal.PENGUIN}").assertDoesNotExist()

        // Sent only once the host's GameEngine is already collecting from the transport -- the
        // case where a naive design would let the engine swallow (and drop) the RosterPick.
        guest.send(GameMessage.RosterPick(Side.GUEST, Animal.PENGUIN).encode())
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("opponent-trio-${Animal.PENGUIN}").assertExists()
        composeRule.onNodeWithTag("my-trio-${Animal.FOX}").assertExists()
    }

    @Test
    fun `game messages from the opponent still reach the engine once routing is in place`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)

        guest.send(GameMessage.RosterPick(Side.GUEST, Animal.BEAR).encode())
        repeat(WIN_THRESHOLD) { guest.send(GameMessage.CorrectAnswer(Side.GUEST).encode()) }
        composeRule.waitForIdle()

        // The guest pulled the rope all the way: the host sees the loss result screen.
        composeRule.onNodeWithText("Rematch").assertExists()
        composeRule.onNodeWithText("Good game! So close, Team Fox").assertExists()
    }

    private fun reachGameScreenAsHost(host: FakeConnectionTransport, guest: FakeConnectionTransport) {
        composeRule.onNodeWithText("Host Game").performClick()
        host.simulateIncomingRequestForTest("guest-endpoint", "Guest's Phone")
        composeRule.onNodeWithText("Connect").performClick()
        guest.acceptConnection("host-endpoint")
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithText("Confirm").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.onNodeWithText("Confirm").performClick()
        composeRule.onNodeWithTag("equation-text").assertExists()
    }

    /** Answers [WIN_THRESHOLD] Sprout equations correctly on the host's keypad, ending on the result screen. */
    private fun winMatchByAnsweringOnKeypad() {
        repeat(WIN_THRESHOLD) { answerCurrentEquationCorrectly() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Play Again").assertExists()
        composeRule.onNodeWithText("🎉 Team Fox Wins! 🎉").assertExists()
    }

    private fun answerCurrentEquationCorrectly() {
        val question = composeRule.onNodeWithTag("equation-text").fetchSemanticsNode()
            .config[SemanticsProperties.Text].first().text
        solveSproutQuestion(question).toString().forEach { digit ->
            composeRule.onNodeWithTag("keypad-digit-$digit").performClick()
        }
        composeRule.onNodeWithTag("keypad-submit").performClick()
        composeRule.waitForIdle()
    }

    /** Solves a Sprout-tier question rendered as e.g. "3 + 4 = ?" or "7 − 2 = ?". */
    private fun solveSproutQuestion(question: String): Int {
        val match = Regex("""(\d+)\s*([+−-])\s*(\d+)""").find(question)
            ?: error("Unrecognized Sprout question: \"$question\"")
        val (a, op, b) = match.destructured
        return if (op == "+") a.toInt() + b.toInt() else a.toInt() - b.toInt()
    }
}
