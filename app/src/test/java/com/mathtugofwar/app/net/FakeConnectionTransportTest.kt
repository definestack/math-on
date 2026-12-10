package com.mathtugofwar.app.net

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FakeConnectionTransportTest {

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `linked fakes deliver sent bytes to each other and report connected`() = runTest {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)

        var incomingAtGuest: String? = null
        guest.startHosting { _, _, _ -> }
        host.startDiscovery { endpointId, _ -> host.acceptConnection(endpointId); host.confirmConnection(endpointId) }
        guest.acceptConnection("host-endpoint")

        assertEquals(ConnectionStatus.CONNECTED, host.connectionStatus().first { it == ConnectionStatus.CONNECTED })

        val collected = mutableListOf<ByteArray>()
        val job = launch { guest.incomingMessages().collect { collected += it } }
        host.send("hello".toByteArray())
        advanceUntilIdle()
        assertEquals("hello", String(collected.single()))
        job.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `discovery started before the peer starts hosting still connects`() = runTest {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)

        // Reverse of the order above: discovery is started before the peer starts hosting.
        host.startDiscovery { endpointId, _ -> host.acceptConnection(endpointId); host.confirmConnection(endpointId) }
        guest.startHosting { endpointId, _, _ -> guest.acceptConnection(endpointId) }

        assertEquals(ConnectionStatus.CONNECTED, host.connectionStatus().first { it == ConnectionStatus.CONNECTED })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `messages sent before a collector attaches are not dropped`() = runTest {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        guest.startHosting { _, _, _ -> }
        host.startDiscovery { endpointId, _ -> host.acceptConnection(endpointId) }
        guest.acceptConnection("host-endpoint")

        host.send("first".toByteArray())
        host.send("second".toByteArray())

        val collected = mutableListOf<ByteArray>()
        val job = launch { guest.incomingMessages().collect { collected += it } }
        advanceUntilIdle()

        assertEquals(listOf("first", "second"), collected.map { String(it) })
        job.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `disconnect drops the link on both sides`() = runTest {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        host.startHosting { endpointId, _, _ -> host.acceptConnection(endpointId) }
        guest.startDiscovery { endpointId, _ -> guest.acceptConnection(endpointId); guest.confirmConnection(endpointId) }
        assertEquals(ConnectionStatus.CONNECTED, guest.connectionStatus().first())

        host.disconnect()

        assertEquals(ConnectionStatus.DISCONNECTED, host.connectionStatus().first())
        assertEquals(ConnectionStatus.DISCONNECTED, guest.connectionStatus().first())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `disconnect forgets the hosting role, so a former host can rejoin as a discoverer`() = runTest {
        val a = FakeConnectionTransport()
        val b = FakeConnectionTransport()
        a.linkTo(b)
        var staleHostRequests = 0
        a.startHosting { endpointId, _, _ -> staleHostRequests++; a.acceptConnection(endpointId) }
        b.startDiscovery { endpointId, _ -> b.acceptConnection(endpointId) }
        val requestsWhileHosting = staleHostRequests
        a.disconnect()

        // The old hosting callback must not linger past disconnect()...
        a.simulateIncomingRequestForTest("stray", "Stray")
        assertEquals(requestsWhileHosting, staleHostRequests)

        // ...and the roles can swap for a second pairing.
        b.startHosting { endpointId, _, _ -> b.acceptConnection(endpointId) }
        a.startDiscovery { endpointId, _ -> a.acceptConnection(endpointId); a.confirmConnection(endpointId) }
        assertEquals(ConnectionStatus.CONNECTED, a.connectionStatus().first())
        assertEquals(ConnectionStatus.CONNECTED, b.connectionStatus().first())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `both sides of a pairing see the identical authentication code`() = runTest {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)

        var hostSeenCode: String? = null
        var guestSeenCode: String? = null
        host.startHosting { endpointId, _, authenticationDigits ->
            hostSeenCode = authenticationDigits
            host.acceptConnection(endpointId)
        }
        guest.startDiscovery { endpointId, _ ->
            guest.acceptConnection(endpointId) { authenticationDigits -> guestSeenCode = authenticationDigits }
        }

        assertEquals(hostSeenCode, guestSeenCode)
    }
}
