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
}
