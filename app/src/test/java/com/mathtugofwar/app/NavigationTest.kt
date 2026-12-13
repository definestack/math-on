package com.mathtugofwar.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.ComputerStrength
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.domain.Side
import com.mathtugofwar.app.domain.WIN_THRESHOLD
import com.mathtugofwar.app.net.ConnectionStatus
import com.mathtugofwar.app.net.FakeConnectionTransport
import com.mathtugofwar.app.net.GameMessage
import com.mathtugofwar.app.net.decodeGameMessage
import com.mathtugofwar.app.net.encode
import com.mathtugofwar.app.settings.InMemoryUsernameStore
import com.mathtugofwar.app.stats.InMemoryStatsStore
import com.mathtugofwar.app.stats.OpponentKind
import com.mathtugofwar.app.ui.game.COUNTDOWN_STEP_MS
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NavigationTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `the app shows the Lobby immediately, with no splash screen first`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

        composeRule.onNodeWithText("Host Game").assertExists()
    }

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
        guest.confirmConnection("host-endpoint")
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        // The guest player finishes picking too (start handshake: the host waits for this).
        guest.send(GameMessage.ReadyToStart(Side.GUEST).encode())
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("equation-text").assertExists()
    }

    @Test
    fun `a host who picks first waits for the guest, then starts and signals the guest`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        pairAsHostAndPick(host, guest)

        composeRule.onNode(hasText("Waiting for", substring = true)).assertExists()
        composeRule.onNodeWithTag("equation-text").assertDoesNotExist()

        guest.send(GameMessage.ReadyToStart(Side.GUEST).encode())
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("equation-text").assertExists()
        composeRule.onNode(hasText("Waiting for", substring = true)).assertDoesNotExist()
        guest.awaitMessage { it == GameMessage.ReadyToStart(Side.HOST) }
    }

    @Test
    fun `a guest who picks first is remembered, so the host starts as soon as it picks`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        composeRule.onNodeWithText("Host Game").performClick()
        host.simulateIncomingRequestForTest("guest-endpoint", "Guest's Phone")
        composeRule.onNodeWithText("Connect").performClick()
        guest.acceptConnection("host-endpoint")
        guest.confirmConnection("host-endpoint")
        composeRule.waitForIdle()

        // The guest is ready while the host is still choosing its team.
        guest.send(GameMessage.ReadyToStart(Side.GUEST).encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("equation-text").assertExists()
        guest.awaitMessage { it == GameMessage.ReadyToStart(Side.HOST) }
        // The guest answers only after the start signal, and every answer lands in the match.
        repeat(WIN_THRESHOLD) { guest.send(GameMessage.CorrectAnswer(Side.GUEST).encode()) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Rematch").assertExists()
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
        // ...and the guest is pulled along into the rematch too.
        guest.awaitMessage { it == GameMessage.RematchRequest }
    }

    @Test
    fun `a fresh countdown blocks the keypad on every rematch, not just the first match`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)
        winMatchByAnsweringOnKeypad()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("Play Again").performClick()
        // Recomposition itself is gated behind the (now manual) frame clock in this test
        // environment, so the screen = Screen.Game(...) state change from the click above needs
        // one explicit frame tick before it's reflected in the semantics tree.
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("countdown-overlay").assertExists()
        composeRule.onNodeWithTag("keypad-digit-1").assertIsNotEnabled()

        composeRule.mainClock.advanceTimeBy(3 * COUNTDOWN_STEP_MS + 200)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("countdown-overlay").assertDoesNotExist()
        composeRule.onNodeWithTag("keypad-digit-1").assertIsEnabled()
        answerCurrentEquationCorrectly()
        composeRule.onNodeWithTag("equation-text").assertExists()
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
        // ...and the guest is pulled back to roster pick too.
        guest.awaitMessage { it == GameMessage.NewTeamRequest }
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
        composeRule.onNodeWithText("Good game! So close, Team 1").assertExists()
    }

    @Test
    fun `a guest RematchRequest on the host's result screen pulls the host into a fresh match and is echoed`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)
        winMatchByAnsweringOnKeypad()

        guest.send(GameMessage.RematchRequest.encode())
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("equation-text").assertExists()
        composeRule.onNodeWithText("Play Again").assertDoesNotExist()
        // The host, as match authority, confirms the rematch so the guest starts its own match.
        guest.awaitMessage { it == GameMessage.RematchRequest }
    }

    @Test
    fun `a guest RematchRequest that crossed the host's own does not restart the host's running match`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)
        winMatchByAnsweringOnKeypad()
        composeRule.onNodeWithText("Play Again").performClick()
        answerCurrentEquationCorrectly()

        // Both players tapped at once: the guest's request arrives after the host already
        // restarted. The guest will follow the host's own RematchRequest, so the host keeps going.
        guest.send(GameMessage.RematchRequest.encode())
        composeRule.waitForIdle()

        // Had the match been restarted, these would leave the host one pull short of winning.
        repeat(WIN_THRESHOLD - 1) { answerCurrentEquationCorrectly() }
        composeRule.onNodeWithText("Play Again").assertExists()
    }

    @Test
    fun `a guest NewTeamRequest on the host's result screen pulls the host back to roster pick`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)
        winMatchByAnsweringOnKeypad()

        guest.send(GameMessage.NewTeamRequest.encode())
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").assertExists()
        composeRule.onNodeWithText("Play Again").assertDoesNotExist()
    }

    @Test
    fun `game traffic sent while no match is running is discarded, not replayed into the next match`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)
        winMatchByAnsweringOnKeypad()
        composeRule.onNodeWithText("Choose New Team").performClick()

        // Enough stale guest pulls to win outright, if they were ever replayed into a new engine.
        repeat(WIN_THRESHOLD) { guest.send(GameMessage.CorrectAnswer(Side.GUEST).encode()) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.waitForIdle()
        // The guest's readiness for the previous match does not carry over to this one.
        composeRule.onNode(hasText("Waiting for", substring = true)).assertExists()
        guest.send(GameMessage.ReadyToStart(Side.GUEST).encode())
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("equation-text").assertExists()
        composeRule.onNodeWithText("Rematch").assertDoesNotExist()
    }

    @Test
    fun `on the guest, Rematch asks the host and the host's confirmation starts the new match`() {
        val guest = FakeConnectionTransport()
        val host = FakeConnectionTransport()
        guest.linkTo(host)
        // The host device's own lobby is a different app instance; drive its side directly.
        host.startHosting { endpointId, _, _ -> host.acceptConnection(endpointId) }
        composeRule.setContent { MathTugOfWarApp(transport = guest) }

        composeRule.onNodeWithText("Join Game").performClick()
        composeRule.onNode(hasText("device-", substring = true)).performScrollTo().performClick()
        composeRule.onNodeWithText("Connect").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        // The guest never picks a tier itself -- only the host does, and the guest is notified.
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").assertDoesNotExist()
        host.send(GameMessage.DifficultyPick(Side.HOST, DifficultyTier.SPROUT).encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Your friend chose: ${DifficultyTier.SPROUT.displayName}").assertExists()
        composeRule.onNodeWithText("Continue").performClick()
        // Start handshake: the guest announces it is ready, then waits for the host's go-ahead.
        host.awaitMessage { it == GameMessage.ReadyToStart(Side.GUEST) }
        composeRule.onNode(hasText("Waiting for", substring = true)).assertExists()
        composeRule.onNodeWithTag("equation-text").assertDoesNotExist()
        host.send(GameMessage.ReadyToStart(Side.HOST).encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("equation-text").assertExists()

        // The host (match authority) reports its win.
        host.send(GameMessage.MatchStateUpdate(pullCount = WIN_THRESHOLD, winner = Side.HOST).encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Good game! So close, Team 2").assertExists()

        composeRule.onNodeWithText("Rematch").performClick()
        host.awaitMessage { it == GameMessage.RematchRequest }
        // Until the host confirms, the guest has no match to join yet.
        composeRule.onNodeWithText("Rematch").assertExists()

        host.send(GameMessage.RematchRequest.encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("equation-text").assertExists()
        composeRule.onNodeWithText("Rematch").assertDoesNotExist()
    }

    @Test
    fun `the host sends its difficulty choice to the guest`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        composeRule.onNodeWithText("Host Game").performClick()
        host.simulateIncomingRequestForTest("guest-endpoint", "Guest's Phone")
        composeRule.onNodeWithText("Connect").performClick()
        guest.acceptConnection("host-endpoint")
        guest.confirmConnection("host-endpoint")
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.TIMBER}").performClick()

        assertEquals(
            GameMessage.DifficultyPick(Side.HOST, DifficultyTier.TIMBER),
            guest.awaitMessage { it is GameMessage.DifficultyPick },
        )
    }

    @Test
    fun `a guest who reaches the difficulty notice after the host already chose sees it immediately`() {
        val guest = FakeConnectionTransport()
        val host = FakeConnectionTransport()
        guest.linkTo(host)
        host.startHosting { endpointId, _, _ -> host.acceptConnection(endpointId) }
        composeRule.setContent { MathTugOfWarApp(transport = guest) }

        composeRule.onNodeWithText("Join Game").performClick()
        composeRule.onNode(hasText("device-", substring = true)).performScrollTo().performClick()
        composeRule.onNodeWithText("Connect").performClick()
        // The host already chose before the guest even finishes picking its roster.
        host.send(GameMessage.DifficultyPick(Side.HOST, DifficultyTier.FOREST).encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Your friend chose: ${DifficultyTier.FOREST.displayName}").assertExists()
    }

    @Test
    fun `Choose New Team does not leak the previous match's tier to the guest's notice screen`() {
        val guest = FakeConnectionTransport()
        val host = FakeConnectionTransport()
        guest.linkTo(host)
        host.startHosting { endpointId, _, _ -> host.acceptConnection(endpointId) }
        composeRule.setContent { MathTugOfWarApp(transport = guest) }

        composeRule.onNodeWithText("Join Game").performClick()
        composeRule.onNode(hasText("device-", substring = true)).performScrollTo().performClick()
        composeRule.onNodeWithText("Connect").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        host.send(GameMessage.DifficultyPick(Side.HOST, DifficultyTier.SPROUT).encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Continue").performClick()
        host.send(GameMessage.ReadyToStart(Side.HOST).encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("equation-text").assertExists()

        // The host ends the match and starts a new-team flow; the guest follows.
        host.send(GameMessage.MatchStateUpdate(pullCount = WIN_THRESHOLD, winner = Side.HOST).encode())
        composeRule.waitForIdle()
        host.send(GameMessage.NewTeamRequest.encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.waitForIdle()

        // Must not still show Sprout from the previous match before the host re-picks.
        composeRule.onNodeWithText("Waiting for your friend to choose a difficulty…").assertExists()
        composeRule.onNodeWithText("Your friend chose: ${DifficultyTier.SPROUT.displayName}").assertDoesNotExist()

        host.send(GameMessage.DifficultyPick(Side.HOST, DifficultyTier.TIMBER).encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Your friend chose: ${DifficultyTier.TIMBER.displayName}").assertExists()
    }

    @Test
    fun `a dropped connection mid-game shows a recoverable dialog and stops the match`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)

        host.simulateDisconnectForTest()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Connection lost").assertExists()
        composeRule.onNodeWithText("Back to Lobby").assertExists()
        // The dead match is torn down: traffic that trails in can no longer finish it.
        repeat(WIN_THRESHOLD) { guest.send(GameMessage.CorrectAnswer(Side.GUEST).encode()) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Rematch").assertDoesNotExist()
    }

    @Test
    fun `the peer hanging up mid-game shows the connection-lost dialog`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)

        guest.disconnect()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Connection lost").assertExists()
    }

    @Test
    fun `Back to Lobby after a dropped connection lets the players pair again`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        reachGameScreenAsHost(host, guest)
        host.simulateDisconnectForTest()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Back to Lobby").performClick()

        composeRule.onNodeWithText("Connection lost").assertDoesNotExist()
        composeRule.onNodeWithText("Host Game").assertIsEnabled()
        composeRule.onNodeWithText("Join Game").assertIsEnabled()
        // A full second pairing works over the same transport, back to a fresh roster pick.
        composeRule.onNodeWithText("Host Game").performClick()
        host.simulateIncomingRequestForTest("guest-endpoint", "Guest's Phone")
        composeRule.onNodeWithText("Connect").performClick()
        guest.acceptConnection("host-endpoint")
        guest.confirmConnection("host-endpoint")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").assertExists()
        composeRule.onNodeWithText("Connection lost").assertDoesNotExist()
    }

    @Test
    fun `a drop while still in the lobby shows no connection-lost dialog`() {
        val host = FakeConnectionTransport()
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        composeRule.onNodeWithText("Host Game").performClick()

        host.simulateDisconnectForTest()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Connection lost").assertDoesNotExist()
    }

    @Test
    fun `a drop while waiting for the opponent to finish picking shows the connection-lost dialog`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        pairAsHostAndPick(host, guest)

        guest.disconnect()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Connection lost").assertExists()
    }

    @Test
    fun `Play vs Computer skips pairing and reaches the game screen`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

        composeRule.onNodeWithText("Play vs Computer").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("equation-text").assertExists()
        composeRule.onNode(hasText("Waiting for", substring = true)).assertDoesNotExist()
    }

    @Test
    fun `Play vs Computer shows a Computer Strength screen, separate from the math-level screen`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }
        composeRule.onNodeWithText("Play vs Computer").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()

        ComputerStrength.entries.forEach { strength ->
            composeRule.onNodeWithTag("strength-card-$strength").assertExists()
        }
        composeRule.onNodeWithText("Choose your difficulty").assertDoesNotExist()
    }

    @Test
    fun `a human-vs-human match never reaches a Computer Strength screen`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host) }
        pairAsHostAndPick(host, guest)

        composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").assertDoesNotExist()
    }

    @Test
    fun `Choose New Team after a solo match re-shows the Computer Strength screen`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }
        composeRule.onNodeWithText("Play vs Computer").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").performClick()
        winMatchByAnsweringOnKeypad()
        composeRule.onNodeWithText("Choose New Team").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.PENGUIN}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()

        composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").assertExists()
    }

    @Test
    fun `Play Again in solo mode returns straight to a fresh match, without re-asking Computer Strength`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }
        composeRule.onNodeWithText("Play vs Computer").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.onNodeWithTag("strength-card-${ComputerStrength.BEGINNER}").performClick()
        winMatchByAnsweringOnKeypad()

        composeRule.onNodeWithText("Play Again").performClick()

        composeRule.onNodeWithTag("equation-text").assertExists()
        composeRule.onNodeWithTag("strength-card-${ComputerStrength.BEGINNER}").assertDoesNotExist()
    }

    // Regression for a review finding: Choose New Team sends GameMessage.NewTeamRequest, which
    // clears guestReady. In solo mode nothing ever re-sent a guest ReadyToStart for it, so the
    // very next difficulty pick hung forever on WaitingForOpponentScreen.
    @Test
    fun `Choose New Team after a solo result does not hang on Waiting for opponent`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }
        composeRule.onNodeWithText("Play vs Computer").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").performClick()
        winMatchByAnsweringOnKeypad()

        composeRule.onNodeWithText("Choose New Team").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.PENGUIN}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("equation-text").assertExists()
        composeRule.onNode(hasText("Waiting for", substring = true)).assertDoesNotExist()
    }

    @Test
    fun `Play vs Computer never touches the real transport or requestPermissions`() {
        var permissionsRequested = false
        val realTransport = FakeConnectionTransport()
        composeRule.setContent {
            MathTugOfWarApp(
                transport = realTransport,
                requestPermissions = { _ -> permissionsRequested = true },
            )
        }
        composeRule.onNodeWithText("Play vs Computer").performClick()
        composeRule.waitForIdle()

        assertFalse(permissionsRequested)
        assertEquals(ConnectionStatus.DISCONNECTED, runBlocking { realTransport.connectionStatus().first() })
    }

    @Test
    fun `winning a match records a Win against the human bucket`() {
        val statsStore = InMemoryStatsStore()
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host, statsStore = statsStore) }
        reachGameScreenAsHost(host, guest)

        winMatchByAnsweringOnKeypad()

        assertEquals(1, statsStore.stats.value.vsHuman.wins)
        assertEquals(0, statsStore.stats.value.vsComputer.wins)
    }

    @Test
    fun `losing a match records a Loss against the human bucket`() {
        val statsStore = InMemoryStatsStore()
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host, statsStore = statsStore) }
        reachGameScreenAsHost(host, guest)

        guest.send(GameMessage.RosterPick(Side.GUEST, Animal.BEAR).encode())
        repeat(WIN_THRESHOLD) { guest.send(GameMessage.CorrectAnswer(Side.GUEST).encode()) }
        composeRule.waitForIdle()

        assertEquals(1, statsStore.stats.value.vsHuman.losses)
    }

    @Test
    fun `quitting mid-match records Aborted and returns to a Lobby that can Host or Join again`() {
        val statsStore = InMemoryStatsStore()
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host, statsStore = statsStore) }
        reachGameScreenAsHost(host, guest)

        composeRule.onNodeWithTag("quit-button").performClick()
        composeRule.onNodeWithTag("quit-confirm-button").performClick()

        assertEquals(1, statsStore.stats.value.vsHuman.aborted)
        composeRule.onNodeWithText("Host Game").assertIsEnabled()
        composeRule.onNodeWithText("Join Game").assertIsEnabled()
    }

    @Test
    fun `quitting a Play vs Computer match records Aborted against the computer bucket and leaves the Lobby usable`() {
        val statsStore = InMemoryStatsStore()
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport(), statsStore = statsStore) }
        composeRule.onNodeWithText("Play vs Computer").performClick()
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("quit-button").performClick()
        composeRule.onNodeWithTag("quit-confirm-button").performClick()

        assertEquals(1, statsStore.stats.value.vsComputer.aborted)
        composeRule.onNodeWithText("Host Game").assertIsEnabled()
        composeRule.onNodeWithText("Join Game").assertIsEnabled()
    }

    @Test
    fun `a dropped connection mid-match records an Aborted outcome`() {
        val statsStore = InMemoryStatsStore()
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host, statsStore = statsStore) }
        reachGameScreenAsHost(host, guest)

        host.simulateDisconnectForTest()
        composeRule.waitForIdle()

        assertEquals(1, statsStore.stats.value.vsHuman.aborted)
    }

    @Test
    fun `a dropped connection before any match starts does not record a spurious Aborted`() {
        val statsStore = InMemoryStatsStore()
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        composeRule.setContent { MathTugOfWarApp(transport = host, statsStore = statsStore) }
        pairAsHostAndPick(host, guest)

        guest.disconnect()
        composeRule.waitForIdle()

        assertEquals(0, statsStore.stats.value.vsHuman.aborted)
    }

    @Test
    fun `a process killed mid-match is reconciled as Aborted on the next launch`() {
        val statsStore = InMemoryStatsStore()
        statsStore.markMatchInProgress(OpponentKind.HUMAN)

        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport(), statsStore = statsStore) }
        composeRule.waitForIdle()

        assertEquals(1, statsStore.stats.value.vsHuman.aborted)
    }

    @Test
    fun `the Lobby's Stats button reaches the Stats screen and its Home button returns`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

        composeRule.onNodeWithText("Stats").performScrollTo().performClick()
        composeRule.onNodeWithTag("home-button").performClick()

        composeRule.onNodeWithText("Host Game").assertExists()
    }

    @Test
    fun `the Lobby's Settings button reaches Settings, and saving a username shows it in the Lobby`() {
        val usernameStore = InMemoryUsernameStore()
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport(), usernameStore = usernameStore) }

        composeRule.onNodeWithText("Settings").performScrollTo().performClick()
        composeRule.onNodeWithTag("username-input").performTextReplacement("Captain Fox")
        composeRule.onNodeWithText("Save").performClick()

        composeRule.onNodeWithText("You are: Captain Fox").assertExists()
    }

    @Test
    fun `the Settings screen's About button reaches About, and its Home button returns to the Lobby`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

        composeRule.onNodeWithText("Settings").performScrollTo().performClick()
        composeRule.onNodeWithText("About").performScrollTo().performClick()
        composeRule.onNodeWithText("Define Stack").assertExists()
        composeRule.onNodeWithTag("home-button").performClick()

        composeRule.onNodeWithText("Host Game").assertExists()
    }

    @Test
    fun `the Settings screen's Privacy Policy button reaches it, and its Home button returns to the Lobby`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

        composeRule.onNodeWithText("Settings").performScrollTo().performClick()
        composeRule.onNodeWithText("Privacy Policy").performScrollTo().performClick()
        composeRule.onNodeWithText("Your Privacy").assertExists()
        composeRule.onNodeWithTag("home-button").performClick()

        composeRule.onNodeWithText("Host Game").assertExists()
    }

    @Test
    fun `the Settings screen's How to Play button reaches Help, and its Home button returns to the Lobby`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

        composeRule.onNodeWithText("Settings").performScrollTo().performClick()
        composeRule.onNodeWithText("How to Play").performScrollTo().performClick()
        composeRule.onNodeWithText("Playing with a Friend").assertExists()
        composeRule.onNodeWithTag("home-button").performClick()

        composeRule.onNodeWithText("Host Game").assertExists()
    }

    /** Pairs as the host and picks Fox + Sprout, stopping at the start handshake (guest not ready). */
    private fun pairAsHostAndPick(host: FakeConnectionTransport, guest: FakeConnectionTransport) {
        composeRule.onNodeWithText("Host Game").performClick()
        host.simulateIncomingRequestForTest("guest-endpoint", "Guest's Phone")
        composeRule.onNodeWithText("Connect").performClick()
        guest.acceptConnection("host-endpoint")
        guest.confirmConnection("host-endpoint")
        composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
        composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
        composeRule.waitForIdle()
    }

    private fun reachGameScreenAsHost(host: FakeConnectionTransport, guest: FakeConnectionTransport) {
        pairAsHostAndPick(host, guest)
        // The (simulated) guest finishes picking too, which lets the host start the match.
        guest.send(GameMessage.ReadyToStart(Side.GUEST).encode())
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("equation-text").assertExists()
    }

    /** Answers [WIN_THRESHOLD] Sprout equations correctly on the host's keypad, ending on the result screen. */
    private fun winMatchByAnsweringOnKeypad() {
        repeat(WIN_THRESHOLD) { answerCurrentEquationCorrectly() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Play Again").assertExists()
        composeRule.onNodeWithText("🎉 Team 1 Wins! 🎉").assertExists()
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

    /**
     * Reads (and consumes) messages this fake has received from the app under test until one
     * matches [predicate], failing if none arrives in time.
     */
    private fun FakeConnectionTransport.awaitMessage(predicate: (GameMessage) -> Boolean): GameMessage =
        runBlocking {
            withTimeout(5_000) { incomingMessages().map { decodeGameMessage(it) }.first(predicate) }
        }

    /** Solves a Sprout-tier question rendered as e.g. "3 + 4 = ?" or "7 − 2 = ?". */
    private fun solveSproutQuestion(question: String): Int {
        val match = Regex("""(\d+)\s*([+−-])\s*(\d+)""").find(question)
            ?: error("Unrecognized Sprout question: \"$question\"")
        val (a, op, b) = match.destructured
        return if (op == "+") a.toInt() + b.toInt() else a.toInt() - b.toInt()
    }
}
