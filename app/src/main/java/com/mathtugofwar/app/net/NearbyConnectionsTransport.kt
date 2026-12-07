package com.mathtugofwar.app.net

import android.content.Context
import android.util.Log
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
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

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
 * Nearby never auto-connects to anything here -- every connection is the result of an explicit
 * [acceptConnection] call driven by a real user action. Role split between the two devices in a
 * match:
 * - The hosting device calls [startHosting]. Every incoming connection request surfaces through
 *   its `onIncomingRequest` callback (see [IncomingConnectionGate]) so the host can gate it
 *   behind an explicit [acceptConnection]/[rejectConnection] call.
 * - The discovering device calls [startDiscovery]. Finding an endpoint only reports it via
 *   `onDeviceFound`, for UI display (e.g. a list of nearby devices) -- it does **not** request a
 *   connection by itself. A connection to a specific discovered endpoint is only requested when
 *   [acceptConnection] is called for it, in response to the player tapping that device's row.
 *   Nearby's own `onConnectionInitiated` completing on this device then surfaces the handshake's
 *   `authenticationDigits` through that call's `onConnectionPending`, gated behind the player's
 *   explicit [confirmConnection]/[rejectConnection] once they've checked the code matches their
 *   friend's screen -- the same two-step confirmation the host side already goes through.
 */
class NearbyConnectionsTransport(
    context: Context,
    private val serviceId: String,
    // The name this device advertises/requests connections under, i.e. what the other player sees
    // in their device list and connection dialog. Callers should pass a per-launch friendly name
    // (see friendlyDeviceName) or the player's own chosen username; the phone model alone can't
    // tell two identical phones apart. A `var`, not a `val`: see updateLocalEndpointName.
    private var localEndpointName: String,
) : ConnectionTransport {

    /**
     * Changes the name this device advertises/requests connections under from now on (e.g. once
     * the player sets their own username in Settings). Takes effect on the next
     * [startHosting]/[startDiscovery]/[acceptConnection] call -- it does not rename an endpoint
     * already being advertised under the old name.
     */
    fun updateLocalEndpointName(name: String) {
        localEndpointName = name
    }

    private val connectionsClient: ConnectionsClient = Nearby.getConnectionsClient(context)

    // Unbounded, like FakeConnectionTransport's mailbox: send() must never silently drop a
    // message regardless of whether a collector is actively subscribed to incomingMessages() yet.
    private val incoming = Channel<ByteArray>(Channel.UNLIMITED)
    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)

    // Set only by startHosting. Its presence is how onConnectionInitiated (and acceptConnection)
    // tell the two roles apart: non-null means this instance is the host, which must wait for an
    // explicit player decision (surfaced via this callback) before accepting/rejecting; null
    // means this instance is the discoverer, which requests a connection for an endpoint the
    // player themselves picked, then -- like the host -- waits for an explicit confirmation of
    // the handshake's authenticationDigits before completing it.
    private var onIncomingRequest: ((endpointId: String, endpointName: String, authenticationDigits: String) -> Unit)? = null

    // Set only by startDiscovery.
    private var onDeviceFound: ((endpointId: String, endpointName: String) -> Unit)? = null

    // Discoverer side only: the reviewer callback from the most recent acceptConnection() call,
    // and the endpoint it's currently pending for -- set when onConnectionInitiated surfaces the
    // code, consumed by confirmConnection()/rejectConnection().
    private var onConnectionPending: ((authenticationDigits: String) -> Unit)? = null
    private var pendingDiscovererEndpointId: String? = null

    // The endpoint send() currently targets, set once a connection succeeds and cleared on
    // failure/disconnect.
    private var connectedEndpointId: String? = null

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type == Payload.Type.BYTES) {
                payload.asBytes()?.let { incoming.trySend(it) }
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
                // Host side: hand control to the player's explicit accept/reject decision.
                hostRequestCallback(endpointId, connectionInfo.endpointName, connectionInfo.authenticationDigits)
            } else {
                // Discoverer side: the player already tapped a specific discovered device (see
                // acceptConnection below), but the handshake is now held pending -- surface the
                // code for review and wait for an explicit confirmConnection()/rejectConnection().
                pendingDiscovererEndpointId = endpointId
                onConnectionPending?.invoke(connectionInfo.authenticationDigits)
            }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                connectedEndpointId = endpointId
                // One peer per match: stop looking/being found now, which saves radio/battery and
                // stops stray connection requests or found-device reports arriving mid-match.
                connectionsClient.stopAdvertising()
                connectionsClient.stopDiscovery()
                _connectionStatus.value = ConnectionStatus.CONNECTED
            } else if (endpointId == connectedEndpointId || connectedEndpointId == null) {
                // Only clear/overwrite status for the endpoint we actually track (or when nothing
                // is connected yet) -- an unrelated endpoint's failure must not stomp on a status
                // that reflects a different, still-good connection.
                connectedEndpointId = null
                _connectionStatus.value = ConnectionStatus.DISCONNECTED
            }
        }

        override fun onDisconnected(endpointId: String) {
            if (endpointId == connectedEndpointId || connectedEndpointId == null) {
                connectedEndpointId = null
                _connectionStatus.value = ConnectionStatus.DISCONNECTED
            }
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            // Report only -- never auto-connect. A connection is requested only from
            // acceptConnection, in direct response to the player choosing this endpoint.
            onDeviceFound?.invoke(endpointId, info.endpointName)
        }

        override fun onEndpointLost(endpointId: String) {
            // ConnectionTransport has no "device lost" signal, and an endpoint lost before a
            // connection was ever established needs no state cleanup here.
        }
    }

    override fun startHosting(
        onStartFailed: (reason: String) -> Unit,
        onIncomingRequest: (endpointId: String, endpointName: String, authenticationDigits: String) -> Unit,
    ) {
        this.onIncomingRequest = onIncomingRequest
        this.onDeviceFound = null
        _connectionStatus.value = ConnectionStatus.CONNECTING
        connectionsClient.startAdvertising(
            localEndpointName,
            serviceId,
            connectionLifecycleCallback,
            AdvertisingOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build(),
        ).onStartFailureDisconnect("startAdvertising", onStartFailed)
    }

    override fun startDiscovery(
        onStartFailed: (reason: String) -> Unit,
        onDeviceFound: (endpointId: String, endpointName: String) -> Unit,
    ) {
        this.onDeviceFound = onDeviceFound
        // The role is inferred from onIncomingRequest (see its declaration), so a leftover hosting
        // callback from an earlier session would make this discoverer behave as a host forever.
        this.onIncomingRequest = null
        _connectionStatus.value = ConnectionStatus.CONNECTING
        connectionsClient.startDiscovery(
            serviceId,
            endpointDiscoveryCallback,
            DiscoveryOptions.Builder().setStrategy(Strategy.P2P_POINT_TO_POINT).build(),
        ).onStartFailureDisconnect("startDiscovery", onStartFailed)
    }

    override fun acceptConnection(endpointId: String, onConnectionPending: (authenticationDigits: String) -> Unit) {
        if (onIncomingRequest != null) {
            // Host side: onConnectionInitiated already fired for this endpoint and handed the
            // decision to the player via onIncomingRequest; this call is their "accept".
            // onConnectionPending is not used on this path -- the host already got its own code
            // through onIncomingRequest.
            connectionsClient.acceptConnection(endpointId, payloadCallback).logOnFailure("acceptConnection")
        } else {
            // Discoverer side: this is the player's explicit "connect to this device" action
            // (e.g. tapping its row in a discovered-devices list). Nothing was requested for this
            // endpoint before now -- request the connection here. onConnectionInitiated's
            // discoverer-side branch above will surface the resulting authenticationDigits through
            // onConnectionPending, and only confirmConnection actually completes the handshake.
            this.onConnectionPending = onConnectionPending
            connectionsClient.requestConnection(localEndpointName, endpointId, connectionLifecycleCallback)
                .onStartFailureDisconnect("requestConnection")
        }
    }

    override fun confirmConnection(endpointId: String) {
        if (endpointId != pendingDiscovererEndpointId) return
        pendingDiscovererEndpointId = null
        connectionsClient.acceptConnection(endpointId, payloadCallback).logOnFailure("acceptConnection (discoverer confirm)")
    }

    override fun rejectConnection(endpointId: String) {
        pendingDiscovererEndpointId = null
        connectionsClient.rejectConnection(endpointId).logOnFailure("rejectConnection")
    }

    override fun send(bytes: ByteArray) {
        val endpointId = connectedEndpointId ?: return
        connectionsClient.sendPayload(endpointId, Payload.fromBytes(bytes)).logOnFailure("sendPayload")
    }

    override fun incomingMessages(): Flow<ByteArray> = incoming.receiveAsFlow()

    override fun connectionStatus(): Flow<ConnectionStatus> = _connectionStatus

    override fun disconnect() {
        connectionsClient.stopAdvertising()
        connectionsClient.stopDiscovery()
        connectedEndpointId?.let { connectionsClient.disconnectFromEndpoint(it) }
        connectedEndpointId = null
        // Forget this session's role. A player who goes back to the lobby may pick the other role
        // next time; a stale onIncomingRequest would make a former host's "Join" act as a host.
        onIncomingRequest = null
        onDeviceFound = null
        onConnectionPending = null
        pendingDiscovererEndpointId = null
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
    }

    /** Logs a failure of this Nearby [Task] with [label], so a silent failure is at least visible in logcat. */
    private fun <T> Task<T>.logOnFailure(label: String): Task<T> =
        addOnFailureListener { error -> Log.w(TAG, "$label failed", error) }

    /**
     * Like [logOnFailure], but also resets [connectionStatus] to [ConnectionStatus.DISCONNECTED]
     * -- for the start-of-handshake calls (`startAdvertising`/`startDiscovery`/`requestConnection`)
     * where a failure means the attempt never got off the ground, so nothing should be left
     * reporting [ConnectionStatus.CONNECTING] forever. [onFailed] then tells the caller, so the
     * lobby can show the problem and let the player try again instead of failing silently.
     */
    private fun <T> Task<T>.onStartFailureDisconnect(
        label: String,
        onFailed: (reason: String) -> Unit = {},
    ): Task<T> =
        addOnFailureListener { error ->
            Log.w(TAG, "$label failed", error)
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            onFailed(error.message ?: "$label failed")
        }

    private companion object {
        const val TAG = "NearbyConnTransport"
    }
}
