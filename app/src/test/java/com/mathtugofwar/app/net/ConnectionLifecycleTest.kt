package com.mathtugofwar.app.net

import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectionLifecycleTest {

    @Test
    fun `incoming request moves gate to pending, accept clears it and accepts on transport`() {
        val transport = FakeConnectionTransport()
        val gate = IncomingConnectionGate(transport) // registers itself via transport.startHosting internally
        transport.simulateIncomingRequestForTest("abc", "Alex's Phone")
        assertEquals(IncomingConnectionState.Pending("abc", "Alex's Phone"), gate.state.value)
        gate.accept()
        assertEquals(IncomingConnectionState.Idle, gate.state.value)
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
        host.startHosting { endpointId, _ -> host.acceptConnection(endpointId) }
        guest.startDiscovery { endpointId, _ -> guest.acceptConnection(endpointId) }
    }
}
