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
        val watcher = DisconnectWatcher(transport)
        transport.simulateDisconnectForTest()
        assertEquals(ConnectionUiState.Disconnected, watcher.state.value)
        watcher.retryConnection()
        assertEquals(ConnectionUiState.Reconnecting, watcher.state.value)
    }
}
