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
        guest.startHosting { _, _ -> }
        host.startDiscovery { endpointId, _ -> host.acceptConnection(endpointId) }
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
        host.startDiscovery { endpointId, _ -> host.acceptConnection(endpointId) }
        guest.startHosting { endpointId, _ -> guest.acceptConnection(endpointId) }

        assertEquals(ConnectionStatus.CONNECTED, host.connectionStatus().first { it == ConnectionStatus.CONNECTED })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `messages sent before a collector attaches are not dropped`() = runTest {
        val host = FakeConnectionTransport()
        val guest = FakeConnectionTransport()
        host.linkTo(guest)
        guest.startHosting { _, _ -> }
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
}
