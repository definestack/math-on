package com.mathtugofwar.app.net

import kotlinx.coroutines.flow.Flow

enum class ConnectionStatus { CONNECTING, CONNECTED, DISCONNECTED }

interface ConnectionTransport {
    fun startHosting(onIncomingRequest: (endpointId: String, endpointName: String) -> Unit)
    fun startDiscovery(onDeviceFound: (endpointId: String, endpointName: String) -> Unit)
    fun acceptConnection(endpointId: String)
    fun rejectConnection(endpointId: String)
    fun send(bytes: ByteArray)
    fun incomingMessages(): Flow<ByteArray>
    fun connectionStatus(): Flow<ConnectionStatus>
    fun disconnect()
}
