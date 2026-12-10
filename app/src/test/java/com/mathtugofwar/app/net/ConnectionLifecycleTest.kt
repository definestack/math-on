package com.mathtugofwar.app.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionLifecycleTest {

    @Test
    fun `incoming request moves gate to pending, accept clears it and accepts on transport`() {
        val transport = FakeConnectionTransport()
        val gate = IncomingConnectionGate(transport) // registers itself via transport.startHosting internally
        transport.simulateIncomingRequestForTest("abc", "Alex's Phone", "1234")
        assertEquals(IncomingConnectionState.Pending("abc", "Alex's Phone", "1234"), gate.state.value)
        gate.accept()
        assertEquals(IncomingConnectionState.Idle, gate.state.value)
    }

    @Test
    fun `requesting a connection moves the outgoing gate to pending with a code, not yet connected`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        host.startHosting { endpointId, _, _ -> host.acceptConnection(endpointId) }
        val gate = OutgoingConnectionGate(guest)

        guest.startDiscovery { endpointId, endpointName -> gate.request(endpointId, endpointName) }

        val pending = gate.state.value as OutgoingConnectionState.Pending
        assertTrue(pending.authenticationDigits.isNotBlank())
        assertEquals(ConnectionUiState.Disconnected, DisconnectWatcher(guest).state.value)
    }

    @Test
    fun `confirming the outgoing gate completes the connection`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        host.startHosting { endpointId, _, _ -> host.acceptConnection(endpointId) }
        val gate = OutgoingConnectionGate(guest)
        guest.startDiscovery { endpointId, endpointName -> gate.request(endpointId, endpointName) }

        gate.confirm()

        assertEquals(OutgoingConnectionState.Idle, gate.state.value)
        assertEquals(ConnectionUiState.Connected, DisconnectWatcher(guest).state.value)
    }

    @Test
    fun `rejecting the outgoing gate leaves the connection disconnected`() {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        host.startHosting { endpointId, _, _ -> host.acceptConnection(endpointId) }
        val gate = OutgoingConnectionGate(guest)
        guest.startDiscovery { endpointId, endpointName -> gate.request(endpointId, endpointName) }

        gate.reject()

        assertEquals(OutgoingConnectionState.Idle, gate.state.value)
        assertEquals(ConnectionUiState.Disconnected, DisconnectWatcher(guest).state.value)
    }

    @Test
    fun `transport disconnection surfaces Disconnected, retry moves to Reconnecting`() {
        val transport = FakeConnectionTransport()
        val peer = FakeConnectionTransport()
        transport.linkTo(peer)
        val watcher = DisconnectWatcher(transport)
        // Drive the link to CONNECTED first: the fake's status starts out DISCONNECTED, so without
        // this the assertion below would pass even if the simulated disconnect never fired.
        connect(transport, peer)
        assertEquals(ConnectionUiState.Connected, watcher.state.value)

        transport.simulateDisconnectForTest()
        assertEquals(ConnectionUiState.Disconnected, watcher.state.value)
        watcher.retryConnection()
        assertEquals(ConnectionUiState.Reconnecting, watcher.state.value)
    }

    @Test
    fun `the peer hanging up surfaces Disconnected on this side too`() {
        val transport = FakeConnectionTransport()
        val peer = FakeConnectionTransport()
        transport.linkTo(peer)
        val watcher = DisconnectWatcher(transport)
        connect(transport, peer)
        assertEquals(ConnectionUiState.Connected, watcher.state.value)

        peer.disconnect()

        assertEquals(ConnectionUiState.Disconnected, watcher.state.value)
    }

    private fun connect(host: FakeConnectionTransport, guest: FakeConnectionTransport) {
        host.startHosting { endpointId, _, _ -> host.acceptConnection(endpointId) }
        guest.startDiscovery { endpointId, _ ->
            guest.acceptConnection(endpointId)
            guest.confirmConnection(endpointId)
        }
    }
}
