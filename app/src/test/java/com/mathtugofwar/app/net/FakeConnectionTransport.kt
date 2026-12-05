package com.mathtugofwar.app.net

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory test double for [ConnectionTransport]. Two instances are wired together with
 * [linkTo] so that bytes sent from one are delivered to the other's [incomingMessages], and so
 * that [connectionStatus] flips to [ConnectionStatus.CONNECTED] once both sides have called
 * [acceptConnection].
 */
class FakeConnectionTransport : ConnectionTransport {

    private val incoming = MutableSharedFlow<ByteArray>(replay = 1)
    private val status = MutableStateFlow(ConnectionStatus.DISCONNECTED)

    private var peer: FakeConnectionTransport? = null
    private var onIncomingRequest: ((endpointId: String, endpointName: String) -> Unit)? = null
    private var onDeviceFound: ((endpointId: String, endpointName: String) -> Unit)? = null

    private var isHosting = false
    private var hasAccepted = false

    /** Wires this fake and [other] together so each can send to the other's incoming flow. */
    fun linkTo(other: FakeConnectionTransport) {
        peer = other
        other.peer = this
    }

    override fun startHosting(onIncomingRequest: (endpointId: String, endpointName: String) -> Unit) {
        this.onIncomingRequest = onIncomingRequest
        isHosting = true
        status.value = ConnectionStatus.CONNECTING
        peer?.notifyPeerStartedHosting()
    }

    override fun startDiscovery(onDeviceFound: (endpointId: String, endpointName: String) -> Unit) {
        this.onDeviceFound = onDeviceFound
        status.value = ConnectionStatus.CONNECTING
        val hostingPeer = peer
        if (hostingPeer != null && hostingPeer.isHosting) {
            notifyDeviceFound(hostingPeer)
        }
    }

    override fun acceptConnection(endpointId: String) {
        hasAccepted = true
        flipToConnectedIfBothAccepted()
    }

    override fun rejectConnection(endpointId: String) {
        status.value = ConnectionStatus.DISCONNECTED
    }

    override fun send(bytes: ByteArray) {
        peer?.incoming?.tryEmit(bytes)
    }

    override fun incomingMessages(): Flow<ByteArray> = incoming

    override fun connectionStatus(): Flow<ConnectionStatus> = status

    override fun disconnect() {
        hasAccepted = false
        status.value = ConnectionStatus.DISCONNECTED
    }

    /** Called on the peer that is already hosting when this transport starts discovering it. */
    private fun notifyPeerStartedHosting() {
        val discoveringPeer = peer ?: return
        if (discoveringPeer.onDeviceFound != null) {
            discoveringPeer.notifyDeviceFound(this)
        }
    }

    private fun notifyDeviceFound(hostingPeer: FakeConnectionTransport) {
        onDeviceFound?.invoke("endpoint-${hostingPeer.hashCode()}", "device-${hostingPeer.hashCode()}")
        hostingPeer.onIncomingRequest?.invoke("endpoint-${hashCode()}", "device-${hashCode()}")
    }

    private fun flipToConnectedIfBothAccepted() {
        val connectedPeer = peer ?: return
        if (hasAccepted && connectedPeer.hasAccepted) {
            status.value = ConnectionStatus.CONNECTED
            connectedPeer.status.value = ConnectionStatus.CONNECTED
        }
    }
}
