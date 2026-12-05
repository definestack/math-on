package com.mathtugofwar.app.net

import android.content.Context
import android.os.Build
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Real [ConnectionTransport] implementation backed by Google Play Services' Nearby Connections
 * API. This is the only class in the `net` package that talks to the Android SDK/Play Services
 * directly -- everything else in this package (see [ConnectionLifecycle], [GameEngine]) works
 * purely against the [ConnectionTransport] interface, so this class carries all of this app's
 * real Bluetooth/Wi-Fi wiring.
 *
 * Only one peer connection is supported at a time, matching the rest of this package's one-peer
 * design (a two-player match): [send] always targets the most recently connected endpoint.
 *
 * Role split between the two devices in a match:
 * - The hosting device calls [startHosting]. Every incoming connection request surfaces through
 *   its `onIncomingRequest` callback (see [IncomingConnectionGate]) so the host can gate it
 *   behind an explicit [acceptConnection]/[rejectConnection] call -- this class never
 *   auto-accepts on the host's side of the handshake.
 * - The discovering device calls [startDiscovery]. Finding an endpoint reports it via
 *   `onDeviceFound` (for UI display) and immediately requests a connection to it. There is no
 *   separate user-confirmation step on this side of the handshake in this app's design (only the
 *   host gates explicitly), so once Nearby confirms the handshake for an endpoint this device
 *   itself requested, this class accepts automatically.
 */
class NearbyConnectionsTransport(
    context: Context,
    private val serviceId: String,
) : ConnectionTransport {

    private val connectionsClient: ConnectionsClient = Nearby.getConnectionsClient(context)

    // The name this device advertises/requests connections under. Nearby requires some
    // human-readable identifier here; the device model is a reasonable default since nothing
    // upstream of this class supplies a player-chosen name.
    private val localEndpointName: String = Build.MODEL ?: "Player"

    private val _incomingMessages = MutableSharedFlow<ByteArray>(extraBufferCapacity = 16)
    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)

    // Set only by startHosting. Its presence is how onConnectionInitiated tells the two roles
    // apart: non-null means this instance is the host and must wait for an explicit
    // acceptConnection/rejectConnection; null means this instance is the discoverer and should
    // complete the handshake itself.
    private var onIncomingRequest: ((endpointId: String, endpointName: String) -> Unit)? = null

    // Set only by startDiscovery.
    private var onDeviceFound: ((endpointId: String, endpointName: String) -> Unit)? = null

    // The endpoint send() currently targets, set once a connection succeeds and cleared on
    // failure/disconnect.
    private var connectedEndpointId: String? = null

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type == Payload.Type.BYTES) {
                payload.asBytes()?.let { _incomingMessages.tryEmit(it) }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            // This app only ever sends small single-shot BYTES payloads (see GameMessage.encode),
            // never chunked FILE/STREAM payloads, so there is no partial-transfer progress to track.
        }
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            val hostRequestCallback = onIncomingRequest
            if (hostRequestCallback != null) {
                hostRequestCallback(endpointId, connectionInfo.endpointName)
            } else {
                connectionsClient.acceptConnection(endpointId, payloadCallback)
            }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                connectedEndpointId = endpointId
                _connectionStatus.value = ConnectionStatus.CONNECTED
            } else {
                if (connectedEndpointId == endpointId) connectedEndpointId = null
                _connectionStatus.value = ConnectionStatus.DISCONNECTED
            }
        }

        override fun onDisconnected(endpointId: String) {
            if (connectedEndpointId == endpointId) connectedEndpointId = null
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            onDeviceFound?.invoke(endpointId, info.endpointName)
            connectionsClient.requestConnection(localEndpointName, endpointId, connectionLifecycleCallback)
        }

        override fun onEndpointLost(endpointId: String) {
            // ConnectionTransport has no "device lost" signal, and an endpoint lost before a
            // connection was ever established needs no state cleanup here.
        }
    }

    override fun startHosting(onIncomingRequest: (endpointId: String, endpointName: String) -> Unit) {
        this.onIncomingRequest = onIncomingRequest
        connectionsClient.startAdvertising(
            localEndpointName,
            serviceId,
            connectionLifecycleCallback,
            AdvertisingOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build(),
        )
    }

    override fun startDiscovery(onDeviceFound: (endpointId: String, endpointName: String) -> Unit) {
        this.onDeviceFound = onDeviceFound
        connectionsClient.startDiscovery(
            serviceId,
            endpointDiscoveryCallback,
            DiscoveryOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build(),
        )
    }

    override fun acceptConnection(endpointId: String) {
        connectionsClient.acceptConnection(endpointId, payloadCallback)
    }

    override fun rejectConnection(endpointId: String) {
        connectionsClient.rejectConnection(endpointId)
    }

    override fun send(bytes: ByteArray) {
        val endpointId = connectedEndpointId ?: return
        connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes))
    }

    override fun incomingMessages(): Flow<ByteArray> = _incomingMessages.asSharedFlow()

    override fun connectionStatus(): Flow<ConnectionStatus> = _connectionStatus

    override fun disconnect() {
        connectionsClient.stopAdvertising()
        connectionsClient.stopDiscovery()
        connectedEndpointId?.let { connectionsClient.disconnectFromEndpoint(it) }
        connectedEndpointId = null
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
    }
}
