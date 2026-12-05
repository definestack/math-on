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
import androidx.compose.runtime.collectAsState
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
 * An [IncomingConnectionGate] is created as soon as this screen appears -- not only once "Host
 * Game" is tapped -- so an incoming pairing request is always gated behind the confirm dialog
 * rather than auto-connecting, regardless of which button the local player has tapped so far.
 * Tapping "Host Game" or "Join Game" only records which role this device is playing (and, for
 * "Join Game", starts discovery) so that choice can be threaded through to [onConnected] once
 * [ConnectionTransport.connectionStatus] reports [ConnectionStatus.CONNECTED].
 */
@Composable
fun LobbyScreen(transport: ConnectionTransport, onConnected: (isHost: Boolean) -> Unit) {
    val gate = remember { IncomingConnectionGate(transport) }
    val incomingState by gate.state.collectAsState()

    var isHost by remember { mutableStateOf<Boolean?>(null) }
    val discoveredEndpoints = remember { mutableStateListOf<Pair<String, String>>() }

    val connectionStatus by produceState(initialValue = ConnectionStatus.DISCONNECTED, transport) {
        transport.connectionStatus().collect { value = it }
    }

    LaunchedEffect(connectionStatus, isHost) {
        val hostChoice = isHost
        if (connectionStatus == ConnectionStatus.CONNECTED && hostChoice != null) {
            onConnected(hostChoice)
        }
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Button(
            onClick = { isHost = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Host Game")
        }
        Button(
            onClick = {
                if (isHost != false) {
                    isHost = false
                    transport.startDiscovery { endpointId, endpointName ->
                        discoveredEndpoints.add(endpointId to endpointName)
                    }
                }
            },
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

    val pending = incomingState as? IncomingConnectionState.Pending
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { gate.reject() },
            title = { Text("Connection request") },
            text = { Text(pending.endpointName) },
            confirmButton = { TextButton(onClick = { gate.accept() }) { Text("Connect") } },
            dismissButton = { TextButton(onClick = { gate.reject() }) { Text("Cancel") } },
        )
    }
}
