package com.mathtugofwar.app.ui.lobby

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.net.ConnectionStatus
import com.mathtugofwar.app.net.ConnectionTransport
import com.mathtugofwar.app.net.IncomingConnectionGate
import com.mathtugofwar.app.net.IncomingConnectionState

/**
 * The pre-game screen: one device hosts, the other discovers and joins over [transport].
 *
 * The role buttons are mutually exclusive and one-shot: tapping either "Host Game" or "Join
 * Game" locks in [isHost] and disables both buttons, so the recorded role can never be flipped by
 * a later tap and a role is only ever registered with [transport] once.
 *
 * "Host Game" is the only thing that constructs an [IncomingConnectionGate] (which is what
 * actually calls [ConnectionTransport.startHosting]). This matters beyond this screen: the real
 * [com.mathtugofwar.app.net.NearbyConnectionsTransport] decides its own host/discoverer role
 * purely from whether `onIncomingRequest` (set by `startHosting`) is non-null -- so a device must
 * never call `startHosting` unless the player actually chose to host, or a "Join Game" tap would
 * always be mistaken for hosting and could never request a connection.
 *
 * [onConnected] fires at most once per screen instance, the first time
 * [ConnectionTransport.connectionStatus] reports [ConnectionStatus.CONNECTED] after a role has
 * been chosen.
 */
@Composable
fun LobbyScreen(transport: ConnectionTransport, onConnected: (isHost: Boolean) -> Unit) {
    var isHost by remember { mutableStateOf<Boolean?>(null) }
    var gate by remember { mutableStateOf<IncomingConnectionGate?>(null) }
    val discoveredEndpoints = remember { mutableStateListOf<Pair<String, String>>() }

    var pendingState by remember { mutableStateOf<IncomingConnectionState>(IncomingConnectionState.Idle) }
    LaunchedEffect(gate) {
        gate?.state?.collect { pendingState = it }
    }

    val connectionStatus by produceState(initialValue = ConnectionStatus.DISCONNECTED, transport) {
        transport.connectionStatus().collect { value = it }
    }

    var hasFiredOnConnected by remember { mutableStateOf(false) }
    LaunchedEffect(connectionStatus, isHost) {
        val hostChoice = isHost
        if (!hasFiredOnConnected && connectionStatus == ConnectionStatus.CONNECTED && hostChoice != null) {
            hasFiredOnConnected = true
            onConnected(hostChoice)
        }
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Button(
            onClick = {
                isHost = true
                gate = IncomingConnectionGate(transport)
            },
            enabled = isHost == null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Host Game")
        }
        Button(
            onClick = {
                isHost = false
                transport.startDiscovery { endpointId, endpointName ->
                    discoveredEndpoints.add(endpointId to endpointName)
                }
            },
            enabled = isHost == null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Join Game")
        }

        if (isHost == false) {
            discoveredEndpoints.forEach { (endpointId, endpointName) ->
                Text(
                    text = endpointName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clickable { transport.acceptConnection(endpointId) },
                )
            }
        }
    }

    val pending = pendingState as? IncomingConnectionState.Pending
    val currentGate = gate
    if (pending != null && currentGate != null) {
        AlertDialog(
            onDismissRequest = { currentGate.reject() },
            title = { Text("Connection request") },
            text = { Text(pending.endpointName) },
            confirmButton = { TextButton(onClick = { currentGate.accept() }) { Text("Connect") } },
            dismissButton = { TextButton(onClick = { currentGate.reject() }) { Text("Cancel") } },
        )
    }
}
