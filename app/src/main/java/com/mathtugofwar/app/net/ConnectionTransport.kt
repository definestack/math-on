package com.mathtugofwar.app.net

import kotlinx.coroutines.flow.Flow

enum class ConnectionStatus { CONNECTING, CONNECTED, DISCONNECTED }

interface ConnectionTransport {
    /**
     * Starts advertising this device for a peer to join. [onStartFailed] is called (on the main
     * thread) if advertising could not start at all, e.g. a missing permission or Bluetooth off;
     * [connectionStatus] then falls back to [ConnectionStatus.DISCONNECTED].
     *
     * [onIncomingRequest]'s `authenticationDigits` is a short code tied to this specific handshake
     * (Nearby's `ConnectionInfo.authenticationDigits`): both sides of the same handshake always
     * compute the identical code, so showing it to the player (see [IncomingConnectionGate]) lets
     * them confirm it against their friend's screen before accepting a stranger or a spoofed name.
     */
    fun startHosting(
        onStartFailed: (reason: String) -> Unit = {},
        onIncomingRequest: (endpointId: String, endpointName: String, authenticationDigits: String) -> Unit,
    )

    /** Starts looking for a hosting peer. [onStartFailed] is as for [startHosting]. */
    fun startDiscovery(
        onStartFailed: (reason: String) -> Unit = {},
        onDeviceFound: (endpointId: String, endpointName: String) -> Unit,
    )

    /**
     * Host side: accepts an endpoint's incoming request (surfaced via [startHosting]'s
     * `onIncomingRequest`); [onConnectionPending] is not used on this path.
     *
     * Discoverer side: requests a connection to a discovered endpoint (the player tapping its row)
     * and remembers [onConnectionPending], which fires once Nearby's handshake is pending for this
     * endpoint with this side's own `authenticationDigits` -- identical to what the host sees. The
     * connection is *not* completed yet at that point; the player must explicitly call
     * [confirmConnection] (after checking the code matches) or [rejectConnection].
     */
    fun acceptConnection(endpointId: String, onConnectionPending: (authenticationDigits: String) -> Unit = {})

    /**
     * Discoverer side only: completes a connection whose code the player has confirmed matches
     * (see [acceptConnection]'s `onConnectionPending`). A no-op for an [endpointId] with no such
     * pending confirmation.
     */
    fun confirmConnection(endpointId: String)

    fun rejectConnection(endpointId: String)
    fun send(bytes: ByteArray)
    fun incomingMessages(): Flow<ByteArray>
    fun connectionStatus(): Flow<ConnectionStatus>

    /** Hangs up any connection, stops advertising/discovery, and forgets the hosting/discovery role. */
    fun disconnect()
}
