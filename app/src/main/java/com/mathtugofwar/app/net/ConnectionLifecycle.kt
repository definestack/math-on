package com.mathtugofwar.app.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** UI-facing state for an incoming pairing request the local device has not yet responded to. */
sealed class IncomingConnectionState {
    object Idle : IncomingConnectionState()

    /**
     * [authenticationDigits] is Nearby's short code for this specific handshake, identical to
     * what the other side sees (via [OutgoingConnectionState.Pending]) -- shown to the player so
     * they can confirm it against their friend's screen before accepting.
     */
    data class Pending(val endpointId: String, val endpointName: String, val authenticationDigits: String) :
        IncomingConnectionState()
}

/**
 * Gates an incoming connection request behind an explicit accept/reject from the player instead
 * of auto-accepting whatever [ConnectionTransport] discovers.
 *
 * Registers itself as the transport's `onIncomingRequest` callback as soon as it is constructed
 * (via [ConnectionTransport.startHosting]), so a caller only needs to construct this and observe
 * [state] -- there is no separate wiring step. [onStartFailed] is forwarded to `startHosting`.
 */
class IncomingConnectionGate(
    private val transport: ConnectionTransport,
    onStartFailed: (reason: String) -> Unit = {},
) {

    private val _state = MutableStateFlow<IncomingConnectionState>(IncomingConnectionState.Idle)
    val state: StateFlow<IncomingConnectionState> = _state.asStateFlow()

    init {
        transport.startHosting(onStartFailed) { endpointId, endpointName, authenticationDigits ->
            _state.value = IncomingConnectionState.Pending(endpointId, endpointName, authenticationDigits)
        }
    }

    /** Accepts the pending request (if any) on [transport] and returns [state] to [IncomingConnectionState.Idle]. */
    fun accept() {
        val pending = _state.value as? IncomingConnectionState.Pending ?: return
        transport.acceptConnection(pending.endpointId)
        _state.value = IncomingConnectionState.Idle
    }

    /** Rejects the pending request (if any) on [transport] and returns [state] to [IncomingConnectionState.Idle]. */
    fun reject() {
        val pending = _state.value as? IncomingConnectionState.Pending ?: return
        transport.rejectConnection(pending.endpointId)
        _state.value = IncomingConnectionState.Idle
    }
}

/** UI-facing state for a connection the local device requested but has not yet confirmed. */
sealed class OutgoingConnectionState {
    object Idle : OutgoingConnectionState()

    /** [authenticationDigits] is identical to what [IncomingConnectionState.Pending] shows the other side. */
    data class Pending(val endpointId: String, val endpointName: String, val authenticationDigits: String) :
        OutgoingConnectionState()
}

/**
 * The discoverer-side mirror of [IncomingConnectionGate]: gates a requested connection behind an
 * explicit confirm/reject of its [ConnectionTransport.acceptConnection] `onConnectionPending`
 * code, instead of completing the handshake the instant the player taps a discovered device.
 *
 * Unlike [IncomingConnectionGate], this doesn't register anything at construction -- there is
 * nothing to wait for until the player actually taps a device row. Call [request] for that tap;
 * it forwards to [ConnectionTransport.acceptConnection] and moves [state] to `Pending` once the
 * code is ready.
 */
class OutgoingConnectionGate(private val transport: ConnectionTransport) {

    private val _state = MutableStateFlow<OutgoingConnectionState>(OutgoingConnectionState.Idle)
    val state: StateFlow<OutgoingConnectionState> = _state.asStateFlow()

    /** Requests a connection to [endpointId]/[endpointName] (the player's tap on its row). */
    fun request(endpointId: String, endpointName: String) {
        transport.acceptConnection(endpointId) { authenticationDigits ->
            _state.value = OutgoingConnectionState.Pending(endpointId, endpointName, authenticationDigits)
        }
    }

    /** Confirms the pending request (if any) on [transport] and returns [state] to [OutgoingConnectionState.Idle]. */
    fun confirm() {
        val pending = _state.value as? OutgoingConnectionState.Pending ?: return
        transport.confirmConnection(pending.endpointId)
        _state.value = OutgoingConnectionState.Idle
    }

    /** Rejects the pending request (if any) on [transport] and returns [state] to [OutgoingConnectionState.Idle]. */
    fun reject() {
        val pending = _state.value as? OutgoingConnectionState.Pending ?: return
        transport.rejectConnection(pending.endpointId)
        _state.value = OutgoingConnectionState.Idle
    }
}

/** UI-facing state for the health of an established (or previously established) connection. */
sealed class ConnectionUiState {
    object Connected : ConnectionUiState()
    object Disconnected : ConnectionUiState()
    object Reconnecting : ConnectionUiState()
}

/**
 * Watches [ConnectionTransport.connectionStatus] and surfaces it as [ConnectionUiState], so a
 * screen can show a recoverable "connection lost" dialog instead of freezing on a stale screen.
 *
 * [scope] defaults to a bare [Dispatchers.Unconfined] scope with no owner, so the brief's mandated
 * `DisconnectWatcher(transport)` call site keeps compiling unchanged: that dispatcher resumes the
 * collector inline, on whatever thread updates the status, so [state] reflects every change
 * synchronously -- no dependency on a test dispatcher or `advanceUntilIdle()`. A caller that does
 * have a lifecycle-scoped [CoroutineScope] (e.g. a ViewModel's `viewModelScope`) should pass it in
 * instead, so cancelling that scope stops this collector -- otherwise, since nothing else here can
 * cancel it, every instance leaks a collector for the process lifetime.
 */
class DisconnectWatcher(
    private val transport: ConnectionTransport,
    scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined),
) {

    private val _state = MutableStateFlow<ConnectionUiState>(ConnectionUiState.Disconnected)
    val state: StateFlow<ConnectionUiState> = _state.asStateFlow()

    init {
        scope.launch {
            transport.connectionStatus().collect { status ->
                when (status) {
                    ConnectionStatus.DISCONNECTED -> _state.value = ConnectionUiState.Disconnected
                    ConnectionStatus.CONNECTED -> _state.value = ConnectionUiState.Connected
                    ConnectionStatus.CONNECTING -> Unit
                }
            }
        }
    }

    /**
     * Signals the player's intent to reconnect. This only updates [state] for now and calls
     * [ConnectionTransport.disconnect] to make sure the transport is in a clean, known state
     * before trying again -- actually re-establishing a connection (re-discovery/re-hosting)
     * requires the discovery role and parameters, which are owned by a later task's screen, not
     * this class.
     */
    fun retryConnection() {
        _state.value = ConnectionUiState.Reconnecting
        transport.disconnect()
    }
}
