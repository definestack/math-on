package com.mathtugofwar.app.ui.lobby

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.net.FakeConnectionTransport
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LobbyScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `host and join buttons are both visible initially`() {
        composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport()) {} }
        composeRule.onNodeWithText("Host Game").assertExists()
        composeRule.onNodeWithText("Join Game").assertExists()
    }

    // NOTE: amended from the brief's literal version, which called
    // transport.simulateIncomingRequestForTest(...) with no prior button tap. That only worked
    // against an implementation that registers transport.startHosting's callback unconditionally
    // on composition. A code review (see task-12-report.md, "Fix round" section) found that shape
    // breaks the real NearbyConnectionsTransport: it infers host-vs-discoverer role purely from
    // whether `onIncomingRequest` is non-null, so a device that only ever intends to "Join Game"
    // would wrongly be treated as the host and could never request a connection. The gate is now
    // constructed lazily, only when "Host Game" is tapped -- so this test taps it first.
    @Test
    fun `incoming request shows the device name and a confirm dialog, not an auto-connect`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport) {} }
        composeRule.onNodeWithText("Host Game").performClick()
        transport.simulateIncomingRequestForTest("id1", "Alex's Phone")
        composeRule.onNodeWithText("Alex's Phone").assertExists()
        composeRule.onNodeWithText("Connect").assertExists()
    }

    @Test
    fun `host flow calls onConnected with isHost true once the peer accepts too`() {
        val transport = FakeConnectionTransport()
        val joiningPeer = FakeConnectionTransport()
        transport.linkTo(joiningPeer)

        var connectedAsHost: Boolean? = null
        composeRule.setContent {
            LobbyScreen(transport = transport) { isHost -> connectedAsHost = isHost }
        }

        composeRule.onNodeWithText("Host Game").performClick()
        transport.simulateIncomingRequestForTest("id1", "Alex's Phone")
        composeRule.onNodeWithText("Connect").performClick()
        // Simulates the joining device's own side of the handshake completing (its player tapped
        // the discovered host's row) -- FakeConnectionTransport only flips to CONNECTED once both
        // sides have called acceptConnection.
        joiningPeer.acceptConnection("irrelevant-from-this-side")
        composeRule.waitForIdle()

        assertEquals(true, connectedAsHost)
    }

    @Test
    fun `join flow calls onConnected with isHost false once a discovered device is accepted`() {
        val transport = FakeConnectionTransport()
        val hostingPeer = FakeConnectionTransport()
        transport.linkTo(hostingPeer)
        // Simulates the other device having already tapped "Host Game" and then "Connect" on its
        // own incoming-request dialog -- both are a different screen instance's concern, not this
        // one's, so they're driven directly on the fake here.
        hostingPeer.startHosting { endpointId, _ -> hostingPeer.acceptConnection(endpointId) }

        var connectedAsHost: Boolean? = null
        composeRule.setContent {
            LobbyScreen(transport = transport) { isHost -> connectedAsHost = isHost }
        }

        composeRule.onNodeWithText("Join Game").performClick()
        composeRule.onNode(hasText("device-", substring = true)).performClick()
        composeRule.waitForIdle()

        assertEquals(false, connectedAsHost)
    }
}
