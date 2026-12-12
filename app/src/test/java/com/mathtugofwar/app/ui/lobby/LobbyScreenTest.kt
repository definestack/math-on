package com.mathtugofwar.app.ui.lobby

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.mathtugofwar.app.net.FakeConnectionTransport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun `content is vertically centered, not pinned to the top`() {
        composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport()) {} }
        val rootHeight = composeRule.onRoot().fetchSemanticsNode().size.height
        val buttonTop = composeRule.onNodeWithText("Host Game").fetchSemanticsNode().boundsInRoot.top
        assertTrue(buttonTop > rootHeight / 8)
    }

    @Test
    fun `the lobby shows this phone's friendly name so the friend knows what to look for`() {
        composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport(), localDisplayName = "Fox 42") {} }
        composeRule.onNodeWithText("You are: Fox 42").assertExists()
    }

    @Test
    fun `a hosting start failure is shown and Host and Join are enabled again`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport) {} }
        composeRule.onNodeWithText("Host Game").performClick()
        composeRule.onNodeWithText("Host Game").assertDoesNotExist()

        transport.simulateStartFailureForTest()
        composeRule.waitForIdle()

        composeRule.onNode(hasText("Couldn't start", substring = true)).assertExists()
        composeRule.onNodeWithText("Host Game").assertIsEnabled()
        composeRule.onNodeWithText("Join Game").assertIsEnabled()
    }

    @Test
    fun `after a failed host attempt, Join really joins instead of hosting`() {
        val transport = FakeConnectionTransport()
        val hostingPeer = FakeConnectionTransport()
        transport.linkTo(hostingPeer)
        var connectedAsHost: Boolean? = null
        composeRule.setContent { LobbyScreen(transport = transport) { connectedAsHost = it } }
        composeRule.onNodeWithText("Host Game").performClick()
        transport.simulateStartFailureForTest()
        composeRule.waitForIdle()

        hostingPeer.startHosting { endpointId, _, _ -> hostingPeer.acceptConnection(endpointId) }
        composeRule.onNodeWithText("Join Game").performClick()
        composeRule.onNode(hasText("device-", substring = true)).performScrollTo().performClick()
        composeRule.onNodeWithText("Connect").performClick()
        composeRule.waitForIdle()

        assertEquals(false, connectedAsHost)
        composeRule.onNode(hasText("Couldn't start", substring = true)).assertDoesNotExist()
    }

    @Test
    fun `a discovery start failure is shown and Host and Join are enabled again`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport) {} }
        composeRule.onNodeWithText("Join Game").performClick()

        transport.simulateStartFailureForTest()
        composeRule.waitForIdle()

        composeRule.onNode(hasText("Couldn't start", substring = true)).assertExists()
        composeRule.onNodeWithText("Host Game").assertIsEnabled()
        composeRule.onNodeWithText("Join Game").assertIsEnabled()
    }

    @Test
    fun `Nearby permissions are requested before hosting starts`() {
        val transport = FakeConnectionTransport()
        var pendingRequest: ((Boolean) -> Unit)? = null
        composeRule.setContent {
            LobbyScreen(transport = transport, requestPermissions = { pendingRequest = it }) {}
        }

        composeRule.onNodeWithText("Host Game").performClick()
        // Nothing is registered with the transport while the permission prompt is up.
        transport.simulateIncomingRequestForTest("id1", "Alex's Phone")
        composeRule.onNodeWithText("Connect").assertDoesNotExist()

        pendingRequest!!.invoke(true)
        composeRule.waitForIdle()
        transport.simulateIncomingRequestForTest("id1", "Alex's Phone")
        composeRule.onNodeWithText("Connect").assertExists()
    }

    @Test
    fun `denied Nearby permissions are explained and nothing starts`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent {
            LobbyScreen(transport = transport, requestPermissions = { it(false) }) {}
        }

        composeRule.onNodeWithText("Host Game").performClick()

        composeRule.onNode(hasText("permission", substring = true, ignoreCase = true)).assertExists()
        composeRule.onNodeWithText("Host Game").assertIsEnabled()
        composeRule.onNodeWithText("Join Game").assertIsEnabled()
        transport.simulateIncomingRequestForTest("id1", "Alex's Phone")
        composeRule.onNodeWithText("Connect").assertDoesNotExist()
    }

    @Test
    fun `Home backs out of hosting so the other role can be picked`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport) {} }
        composeRule.onNodeWithTag("home-button").assertDoesNotExist()
        composeRule.onNodeWithText("Host Game").performClick()

        composeRule.onNodeWithTag("home-button").performClick()

        composeRule.onNodeWithText("Host Game").assertIsEnabled()
        composeRule.onNodeWithText("Join Game").assertIsEnabled()
        transport.simulateIncomingRequestForTest("id1", "Alex's Phone")
        composeRule.onNodeWithText("Connect").assertDoesNotExist()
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
    fun `the host's dialog shows the authentication code to confirm against the friend's screen`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport) {} }
        composeRule.onNodeWithText("Host Game").performClick()
        transport.simulateIncomingRequestForTest("id1", "Alex's Phone", "7-42")

        composeRule.onNode(hasText("7-42", substring = true)).assertExists()
    }

    @Test
    fun `tapping a discovered device shows a confirm dialog with a code instead of connecting immediately`() {
        val transport = FakeConnectionTransport()
        val hostingPeer = FakeConnectionTransport()
        transport.linkTo(hostingPeer)
        hostingPeer.startHosting { endpointId, _, _ -> hostingPeer.acceptConnection(endpointId) }

        var connectedAsHost: Boolean? = null
        composeRule.setContent { LobbyScreen(transport = transport) { connectedAsHost = it } }
        composeRule.onNodeWithText("Join Game").performClick()
        composeRule.onNode(hasText("device-", substring = true)).performScrollTo().performClick()

        // Not connected yet -- a code must be confirmed first.
        composeRule.onNodeWithText("Connect").assertExists()
        assertEquals(null, connectedAsHost)

        composeRule.onNodeWithText("Connect").performClick()
        composeRule.waitForIdle()

        assertEquals(false, connectedAsHost)
    }

    @Test
    fun `canceling the discoverer's confirm dialog does not connect`() {
        val transport = FakeConnectionTransport()
        val hostingPeer = FakeConnectionTransport()
        transport.linkTo(hostingPeer)
        hostingPeer.startHosting { endpointId, _, _ -> hostingPeer.acceptConnection(endpointId) }

        var connectedAsHost: Boolean? = null
        composeRule.setContent { LobbyScreen(transport = transport) { connectedAsHost = it } }
        composeRule.onNodeWithText("Join Game").performClick()
        composeRule.onNode(hasText("device-", substring = true)).performScrollTo().performClick()

        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Connect").assertDoesNotExist()
        assertEquals(null, connectedAsHost)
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
        // the discovered host's row, then confirmed its own code dialog) -- FakeConnectionTransport
        // only flips to CONNECTED once both sides have called acceptConnection/confirmConnection.
        joiningPeer.acceptConnection("irrelevant-from-this-side")
        joiningPeer.confirmConnection("irrelevant-from-this-side")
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
        hostingPeer.startHosting { endpointId, _, _ -> hostingPeer.acceptConnection(endpointId) }

        var connectedAsHost: Boolean? = null
        composeRule.setContent {
            LobbyScreen(transport = transport) { isHost -> connectedAsHost = isHost }
        }

        composeRule.onNodeWithText("Join Game").performClick()
        composeRule.onNode(hasText("device-", substring = true)).performScrollTo().performClick()
        composeRule.onNodeWithText("Connect").performClick()
        composeRule.waitForIdle()

        assertEquals(false, connectedAsHost)
    }

    @Test
    fun `Play vs Computer is visible and invokes its callback directly`() {
        var tapped = false
        composeRule.setContent {
            LobbyScreen(transport = FakeConnectionTransport(), onConnected = {}, onPlayComputer = { tapped = true })
        }
        composeRule.onNodeWithText("Play vs Computer").performClick()
        assertTrue(tapped)
    }

    @Test
    fun `Play vs Computer never triggers a permission request`() {
        var permissionsRequested = false
        composeRule.setContent {
            LobbyScreen(
                transport = FakeConnectionTransport(),
                onConnected = {},
                requestPermissions = { permissionsRequested = true },
                onPlayComputer = {},
            )
        }
        composeRule.onNodeWithText("Play vs Computer").performClick()
        assertFalse(permissionsRequested)
    }

    // Regression for a review finding: without this, a kid could tap Host Game, give up waiting,
    // then tap Play vs Computer -- leaving the real transport advertising/discovering with
    // nothing listening, and still visible to nearby phones.
    @Test
    fun `Play vs Computer is not reachable while hosting`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onPlayComputer = {}) }
        composeRule.onNodeWithText("Host Game").performClick()

        composeRule.onNodeWithText("Play vs Computer").assertDoesNotExist()
    }

    @Test
    fun `Play vs Computer is not reachable while choosing a host`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onPlayComputer = {}) }
        composeRule.onNodeWithText("Join Game").performClick()

        composeRule.onNodeWithText("Play vs Computer").assertDoesNotExist()
    }

    @Test
    fun `Settings is visible and invokes its callback directly`() {
        var tapped = false
        composeRule.setContent {
            LobbyScreen(transport = FakeConnectionTransport(), onConnected = {}, onOpenSettings = { tapped = true })
        }
        composeRule.onNodeWithText("Settings").performClick()
        assertTrue(tapped)
    }

    @Test
    fun `Settings is not reachable while hosting`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onOpenSettings = {}) }
        composeRule.onNodeWithText("Host Game").performClick()

        composeRule.onNodeWithText("Settings").assertDoesNotExist()
    }

    @Test
    fun `Settings is not reachable while choosing a host`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onOpenSettings = {}) }
        composeRule.onNodeWithText("Join Game").performClick()

        composeRule.onNodeWithText("Settings").assertDoesNotExist()
    }

    @Test
    fun `Stats is not reachable while hosting`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onViewStats = {}) }
        composeRule.onNodeWithText("Host Game").performClick()

        composeRule.onNodeWithText("Stats").assertDoesNotExist()
    }

    @Test
    fun `Stats is not reachable while choosing a host`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onViewStats = {}) }
        composeRule.onNodeWithText("Join Game").performClick()

        composeRule.onNodeWithText("Stats").assertDoesNotExist()
    }

    @Test
    fun `the hosting screen shows a waiting heading and this phone's name`() {
        composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport(), localDisplayName = "Fox 42") {} }
        composeRule.onNodeWithText("Host Game").performClick()

        composeRule.onNodeWithText("Waiting for opponent…").assertExists()
        composeRule.onNodeWithText("Host: Fox 42").assertExists()
    }

    @Test
    fun `the hosting screen renders without a name when none is given`() {
        composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport()) {} }
        composeRule.onNodeWithText("Host Game").performClick()

        composeRule.onNodeWithText("Waiting for opponent…").assertExists()
    }

    // A stale callback from an abandoned attempt can still fire in production: the real
    // NearbyConnectionsTransport's Task failure listener keeps its captured onFailed closure
    // regardless of a later disconnect()/startDiscovery() call (see its onStartFailureDisconnect).
    // So this captures the Host attempt's callback *before* backing out via Home, then fires it
    // after a newer (Join) attempt is already under way, to prove the `attempt` guard -- not just
    // disconnect() clearing the fake's own callback field -- is what protects the newer attempt.
    @Test
    fun `a stale start failure from an abandoned hosting attempt does not disrupt a later attempt`() {
        val transport = FakeConnectionTransport()
        val hostingPeer = FakeConnectionTransport()
        transport.linkTo(hostingPeer)
        composeRule.setContent { LobbyScreen(transport = transport) {} }

        composeRule.onNodeWithText("Host Game").performClick()
        val staleOnStartFailed = transport.currentOnStartFailedForTest
        composeRule.onNodeWithTag("home-button").performClick()

        hostingPeer.startHosting { endpointId, _, _ -> hostingPeer.acceptConnection(endpointId) }
        composeRule.onNodeWithText("Join Game").performClick()

        staleOnStartFailed?.invoke("MISSING_PERMISSION")
        composeRule.waitForIdle()

        composeRule.onNode(hasText("Couldn't start", substring = true)).assertDoesNotExist()
        composeRule.onNodeWithText("Choose a host").assertExists()
    }

    @Test
    fun `after backing out of hosting via Home, Join really joins`() {
        val transport = FakeConnectionTransport()
        val hostingPeer = FakeConnectionTransport()
        transport.linkTo(hostingPeer)
        var connectedAsHost: Boolean? = null
        composeRule.setContent { LobbyScreen(transport = transport) { connectedAsHost = it } }
        composeRule.onNodeWithText("Host Game").performClick()
        composeRule.onNodeWithTag("home-button").performClick()

        hostingPeer.startHosting { endpointId, _, _ -> hostingPeer.acceptConnection(endpointId) }
        composeRule.onNodeWithText("Join Game").performClick()
        composeRule.onNode(hasText("device-", substring = true)).performScrollTo().performClick()
        composeRule.onNodeWithText("Connect").performClick()
        composeRule.waitForIdle()

        assertEquals(false, connectedAsHost)
    }

    @Test
    fun `the choose-host screen shows a searching state before any host is found`() {
        composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport()) {} }
        composeRule.onNodeWithText("Join Game").performClick()

        composeRule.onNodeWithText("Looking for hosts…").assertExists()
        composeRule.onNodeWithText("Choose a host").assertDoesNotExist()
    }

    @Test
    fun `the choose-host screen lists a discovered host once found`() {
        val transport = FakeConnectionTransport()
        val hostingPeer = FakeConnectionTransport()
        transport.linkTo(hostingPeer)
        hostingPeer.startHosting { endpointId, _, _ -> hostingPeer.acceptConnection(endpointId) }

        composeRule.setContent { LobbyScreen(transport = transport) {} }
        composeRule.onNodeWithText("Join Game").performClick()

        composeRule.onNodeWithText("Choose a host").assertExists()
        composeRule.onNodeWithText("Looking for hosts…").assertDoesNotExist()
        composeRule.onNode(hasText("device-", substring = true)).assertExists()
    }

    @Test
    fun `Home backs out of choosing a host so the other role can be picked`() {
        val transport = FakeConnectionTransport()
        composeRule.setContent { LobbyScreen(transport = transport) {} }
        composeRule.onNodeWithText("Join Game").performClick()

        composeRule.onNodeWithTag("home-button").performClick()

        composeRule.onNodeWithText("Host Game").assertIsEnabled()
        composeRule.onNodeWithText("Join Game").assertIsEnabled()
    }
}
