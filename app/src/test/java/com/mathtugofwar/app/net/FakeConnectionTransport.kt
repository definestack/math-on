package com.mathtugofwar.app.net

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * In-memory test double for [ConnectionTransport]. Two instances are wired together with
 * [linkTo] so that bytes sent from one are delivered to the other's [incomingMessages], and so
 * that [connectionStatus] flips to [ConnectionStatus.CONNECTED] once both sides have called
 * [acceptConnection].
 */
class FakeConnectionTransport : ConnectionTransport {

    // Point-to-point mailbox: one producer (the peer's send), one consumer (this side's
    // collector). Unbounded so send() never silently drops a message regardless of whether a
    // collector is actively subscribed yet.
    private val incoming = Channel<ByteArray>(Channel.UNLIMITED)
    private val status = MutableStateFlow(ConnectionStatus.DISCONNECTED)

    private var peer: FakeConnectionTransport? = null
    private var onIncomingRequest: ((endpointId: String, endpointName: String) -> Unit)? = null
    private var onDeviceFound: ((endpointId: String, endpointName: String) -> Unit)? = null
    private var onStartFailed: ((reason: String) -> Unit)? = null

    private var isHosting = false
    private var hasAccepted = false

    /** Wires this fake and [other] together so each can send to the other's incoming flow. */
    fun linkTo(other: FakeConnectionTransport) {
        peer = other
        other.peer = this
    }

    override fun startHosting(
        onStartFailed: (reason: String) -> Unit,
        onIncomingRequest: (endpointId: String, endpointName: String) -> Unit,
    ) {
        this.onStartFailed = onStartFailed
        this.onIncomingRequest = onIncomingRequest
        this.onDeviceFound = null
        isHosting = true
        status.value = ConnectionStatus.CONNECTING
        peer?.let { discoveringPeer -> tryFireDiscovery(hostingSide = this, discoveringSide = discoveringPeer) }
    }

    override fun startDiscovery(
        onStartFailed: (reason: String) -> Unit,
        onDeviceFound: (endpointId: String, endpointName: String) -> Unit,
    ) {
        this.onStartFailed = onStartFailed
        this.onDeviceFound = onDeviceFound
        this.onIncomingRequest = null
        isHosting = false
        status.value = ConnectionStatus.CONNECTING
        peer?.let { hostingPeer -> tryFireDiscovery(hostingSide = hostingPeer, discoveringSide = this) }
    }

    override fun acceptConnection(endpointId: String) {
        hasAccepted = true
        flipToConnectedIfBothAccepted()
    }

    override fun rejectConnection(endpointId: String) {
        status.value = ConnectionStatus.DISCONNECTED
    }

    override fun send(bytes: ByteArray) {
        peer?.incoming?.trySend(bytes)
    }

    override fun incomingMessages(): Flow<ByteArray> = incoming.receiveAsFlow()

    override fun connectionStatus(): Flow<ConnectionStatus> = status

    /**
     * Hangs up: drops this side's link *and* the peer's, as a real disconnect would, and forgets
     * this side's hosting/discovery role (mirroring NearbyConnectionsTransport.disconnect()), so
     * the same instance can later pair again in either role.
     */
    override fun disconnect() {
        val wasConnected = status.value == ConnectionStatus.CONNECTED
        onIncomingRequest = null
        onDeviceFound = null
        onStartFailed = null
        isHosting = false
        dropLink()
        if (wasConnected) peer?.dropLink()
    }

    private fun dropLink() {
        hasAccepted = false
        status.value = ConnectionStatus.DISCONNECTED
    }

    /**
     * Simulates discovery: once [hostingSide] is hosting and [discoveringSide] has registered a
     * discovery callback, notifies the discoverer of the found device and the host of the
     * resulting incoming connection request. Called from both [startHosting] and
     * [startDiscovery] so it fires regardless of which one happens first.
     */
    private fun tryFireDiscovery(hostingSide: FakeConnectionTransport, discoveringSide: FakeConnectionTransport) {
        val onDeviceFound = discoveringSide.onDeviceFound
        if (hostingSide.isHosting && onDeviceFound != null) {
            onDeviceFound("endpoint-${hostingSide.hashCode()}", "device-${hostingSide.hashCode()}")
            hostingSide.onIncomingRequest?.invoke(
                "endpoint-${discoveringSide.hashCode()}",
                "device-${discoveringSide.hashCode()}",
            )
        }
    }

    private fun flipToConnectedIfBothAccepted() {
        val connectedPeer = peer ?: return
        if (hasAccepted && connectedPeer.hasAccepted) {
            status.value = ConnectionStatus.CONNECTED
            connectedPeer.status.value = ConnectionStatus.CONNECTED
        }
    }

    /** Test-only: invokes the callback registered via [startHosting], as if a peer had requested to connect. */
    fun simulateIncomingRequestForTest(endpointId: String, endpointName: String) {
        onIncomingRequest?.invoke(endpointId, endpointName)
    }

    /**
     * Test-only: fails the pending [startHosting]/[startDiscovery] call, as Nearby does when a
     * permission is missing or Bluetooth is off -- status falls back to DISCONNECTED first.
     */
    fun simulateStartFailureForTest(reason: String = "MISSING_PERMISSION") {
        status.value = ConnectionStatus.DISCONNECTED
        onStartFailed?.invoke(reason)
    }

    /** Test-only: flips [connectionStatus] straight to [ConnectionStatus.DISCONNECTED], as if the peer dropped. */
    fun simulateDisconnectForTest() {
        status.value = ConnectionStatus.DISCONNECTED
    }
}
