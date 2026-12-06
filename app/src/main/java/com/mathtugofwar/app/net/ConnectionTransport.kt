package com.mathtugofwar.app.net

import kotlinx.coroutines.flow.Flow

enum class ConnectionStatus { CONNECTING, CONNECTED, DISCONNECTED }

interface ConnectionTransport {
    /**
     * Starts advertising this device for a peer to join. [onStartFailed] is called (on the main
     * thread) if advertising could not start at all, e.g. a missing permission or Bluetooth off;
     * [connectionStatus] then falls back to [ConnectionStatus.DISCONNECTED].
     */
    fun startHosting(
        onStartFailed: (reason: String) -> Unit = {},
        onIncomingRequest: (endpointId: String, endpointName: String) -> Unit,
    )

    /** Starts looking for a hosting peer. [onStartFailed] is as for [startHosting]. */
    fun startDiscovery(
        onStartFailed: (reason: String) -> Unit = {},
        onDeviceFound: (endpointId: String, endpointName: String) -> Unit,
    )

    fun acceptConnection(endpointId: String)
    fun rejectConnection(endpointId: String)
    fun send(bytes: ByteArray)
    fun incomingMessages(): Flow<ByteArray>
    fun connectionStatus(): Flow<ConnectionStatus>

    /** Hangs up any connection, stops advertising/discovery, and forgets the hosting/discovery role. */
    fun disconnect()
}
