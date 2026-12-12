package com.mathtugofwar.app.ui.lobby

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mathtugofwar.app.net.ConnectionStatus
import com.mathtugofwar.app.net.ConnectionTransport
import com.mathtugofwar.app.net.IncomingConnectionGate
import com.mathtugofwar.app.net.IncomingConnectionState
import com.mathtugofwar.app.net.OutgoingConnectionGate
import com.mathtugofwar.app.net.OutgoingConnectionState
import com.mathtugofwar.app.ui.critter.BouncingWaitCritter
import com.mathtugofwar.app.ui.theme.ChartGlyph
import com.mathtugofwar.app.ui.theme.CodeGlyph
import com.mathtugofwar.app.ui.theme.ComputerGlyph
import com.mathtugofwar.app.ui.theme.ErrorTextOnWood
import com.mathtugofwar.app.ui.theme.ForestDialog
import com.mathtugofwar.app.ui.theme.HomeButton
import com.mathtugofwar.app.ui.theme.JungleBackground
import com.mathtugofwar.app.ui.theme.PeopleGlyph
import com.mathtugofwar.app.ui.theme.PlankButton
import com.mathtugofwar.app.ui.theme.PlankPanel
import com.mathtugofwar.app.ui.theme.SlidersGlyph

private const val PERMISSION_DENIED_MESSAGE =
    "To find your friend's phone, please allow the Nearby devices (or Location) permission, then " +
        "try again. If you aren't asked again, turn it on in Settings > Apps > Math-On > " +
        "Permissions."

private const val START_FAILED_MESSAGE =
    "Couldn't start. Make sure Bluetooth and Wi-Fi are on (and Location, on older phones), then " +
        "try again."

/**
 * The pre-game screen: one device hosts, the other discovers and joins over [transport].
 *
 * The role buttons are mutually exclusive: tapping either "Host Game" or "Join Game" locks in
 * [isHost] and swaps this screen's whole body away from [LobbyMainBody] -- to [HostingBody] when
 * hosting, [ChooseHostBody] when joining -- so the recorded role can never be flipped by a stray
 * tap and a role is only ever registered with [transport] once per attempt. An attempt ends,
 * returning to [LobbyMainBody], when:
 * - the player taps the Home button on [HostingBody]/[ChooseHostBody] (e.g. both kids tapped Host),
 * - [requestPermissions] reports the Nearby permissions were denied, or
 * - the transport reports that advertising/discovery failed to start.
 * Each of those calls [ConnectionTransport.disconnect], which also clears the transport's role,
 * so the next tap starts cleanly in either role. Denials and start failures are explained on
 * screen rather than only in logcat.
 *
 * [localDisplayName], when given, is the name this phone advertises under (see
 * [com.mathtugofwar.app.domain.friendlyDeviceName]): shown as "You are: ..." on [LobbyMainBody] so
 * the player can tell their friend which name to look for, and again as "Host: ..." on
 * [HostingBody] once they've started hosting under it.
 *
 * [requestPermissions] runs before any role is registered with the transport, and must call its
 * callback with whether every Nearby runtime permission is granted. The default grants at once
 * (for tests and previews); MainActivity supplies the real system prompt.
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
 *
 * Both directions of pairing now go through an explicit two-step confirmation showing Nearby's
 * `authenticationDigits` -- a code tied to the specific handshake, identical on both sides, so a
 * stranger or a spoofed name shows a mismatched code: the host's existing "Connection request"
 * dialog ([IncomingConnectionGate]) and a mirrored one for the device tapping a discovered row
 * ([OutgoingConnectionGate]). Neither side completes a connection on a single tap any more.
 *
 * [onPlayComputer] is "Play vs Computer": unlike Host/Join, it never touches [transport] or
 * [requestPermissions] at all -- solo mode needs no pairing, so there is nothing to start here.
 *
 * [onViewStats] opens the Stats screen, and [onOpenSettings] opens the Settings screen (to set the
 * player's own username). Both, like [onPlayComputer], are reachable only from [LobbyMainBody] --
 * once a role is picked, [HostingBody]/[ChooseHostBody] offer only the Home button, so the player
 * must back out of the attempt before reaching Stats or Settings.
 */
@Composable
fun LobbyScreen(
    transport: ConnectionTransport,
    localDisplayName: String? = null,
    requestPermissions: (onResult: (granted: Boolean) -> Unit) -> Unit = { onResult -> onResult(true) },
    onPlayComputer: () -> Unit = {},
    onViewStats: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onConnected: (isHost: Boolean) -> Unit,
) {
    var isHost by remember { mutableStateOf<Boolean?>(null) }
    var gate by remember { mutableStateOf<IncomingConnectionGate?>(null) }
    val discoveredEndpoints = remember { mutableStateListOf<Pair<String, String>>() }
    var awaitingPermission by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    // Bumped whenever an attempt ends, so a late failure callback from an abandoned attempt can't
    // tear down a newer one.
    var attempt by remember { mutableIntStateOf(0) }

    var pendingState by remember { mutableStateOf<IncomingConnectionState>(IncomingConnectionState.Idle) }
    LaunchedEffect(gate) {
        val currentGate = gate
        if (currentGate == null) pendingState = IncomingConnectionState.Idle
        currentGate?.state?.collect { pendingState = it }
    }

    // The discoverer side's mirror of `gate`/`pendingState`: unlike the host's gate, it needs no
    // lazy construction (there's no startHosting-style role commitment to guard), so one is kept
    // for the whole screen instance and reset, like everything else, in endAttempt.
    val outgoingGate = remember(transport) { OutgoingConnectionGate(transport) }
    var outgoingPendingState by remember { mutableStateOf<OutgoingConnectionState>(OutgoingConnectionState.Idle) }
    LaunchedEffect(outgoingGate) { outgoingGate.state.collect { outgoingPendingState = it } }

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

    /** Ends the current attempt: forget the role here and on the transport, and re-enable both buttons. */
    fun endAttempt(message: String?) {
        attempt++
        isHost = null
        gate = null
        outgoingPendingState = OutgoingConnectionState.Idle
        discoveredEndpoints.clear()
        errorMessage = message
        transport.disconnect()
    }

    /** Asks for the Nearby permissions, then runs [start] if they were granted. */
    fun startWithPermissions(start: (thisAttempt: Int) -> Unit) {
        errorMessage = null
        awaitingPermission = true
        requestPermissions { granted ->
            awaitingPermission = false
            if (granted) start(attempt) else errorMessage = PERMISSION_DENIED_MESSAGE
        }
    }

    val canPickRole = isHost == null && !awaitingPermission

    Box(modifier = Modifier.fillMaxSize()) {
        JungleBackground(modifier = Modifier.fillMaxSize())
        when (isHost) {
            null -> LobbyMainBody(
                localDisplayName = localDisplayName,
                canPickRole = canPickRole,
                errorMessage = errorMessage,
                onPlayComputer = onPlayComputer,
                onHostGame = {
                    startWithPermissions { thisAttempt ->
                        isHost = true
                        gate = IncomingConnectionGate(transport, onStartFailed = {
                            if (attempt == thisAttempt) endAttempt(START_FAILED_MESSAGE)
                        })
                    }
                },
                onJoinGame = {
                    startWithPermissions { thisAttempt ->
                        isHost = false
                        transport.startDiscovery(
                            onStartFailed = { if (attempt == thisAttempt) endAttempt(START_FAILED_MESSAGE) },
                        ) { endpointId, endpointName ->
                            if (attempt == thisAttempt) discoveredEndpoints.add(endpointId to endpointName)
                        }
                    }
                },
                onViewStats = onViewStats,
                onOpenSettings = onOpenSettings,
            )
            true -> HostingBody(hostDisplayName = localDisplayName, onHome = { endAttempt(message = null) })
            false -> ChooseHostBody(
                discoveredEndpoints = discoveredEndpoints,
                onEndpointSelected = { endpointId, endpointName -> outgoingGate.request(endpointId, endpointName) },
                onHome = { endAttempt(message = null) },
            )
        }
    }

    val pending = pendingState as? IncomingConnectionState.Pending
    val currentGate = gate
    if (pending != null && currentGate != null) {
        ForestDialog(
            onDismissRequest = { currentGate.reject() },
            title = { Text("Connection request") },
            text = { AuthenticationCodeDialogText(pending.endpointName, pending.authenticationDigits) },
            confirmButton = { PlankButton(onClick = { currentGate.accept() }) { Text("Connect") } },
            dismissButton = { PlankButton(onClick = { currentGate.reject() }) { Text("Cancel") } },
        )
    }

    val outgoingPending = outgoingPendingState as? OutgoingConnectionState.Pending
    if (outgoingPending != null) {
        ForestDialog(
            onDismissRequest = { outgoingGate.reject() },
            title = { Text("Connection request") },
            text = { AuthenticationCodeDialogText(outgoingPending.endpointName, outgoingPending.authenticationDigits) },
            confirmButton = { PlankButton(onClick = { outgoingGate.confirm() }) { Text("Connect") } },
            dismissButton = { PlankButton(onClick = { outgoingGate.reject() }) { Text("Cancel") } },
        )
    }
}

/** The main Lobby body, shown while no role has been picked yet ([LobbyScreen]'s `isHost == null`). */
@Composable
private fun LobbyMainBody(
    localDisplayName: String?,
    canPickRole: Boolean,
    errorMessage: String?,
    onPlayComputer: () -> Unit,
    onHostGame: () -> Unit,
    onJoinGame: () -> Unit,
    onViewStats: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        localDisplayName?.let { name ->
            PlankPanel {
                Text(text = "You are: $name", style = MaterialTheme.typography.titleMedium)
            }
        }
        // Primary actions (start a match) grouped in one row, each as an icon-over-label
        // button, mirroring the reference mockup's icon row -- the secondary actions (Stats,
        // Settings) get their own, smaller row below instead of all five looking identical.
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlankButton(
                onClick = onPlayComputer,
                enabled = canPickRole,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                LobbyActionContent(icon = { ComputerGlyph() }, label = "Play vs Computer")
            }
            PlankButton(
                onClick = onHostGame,
                enabled = canPickRole,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                LobbyActionContent(icon = { PeopleGlyph() }, label = "Host Game")
            }
            PlankButton(
                onClick = onJoinGame,
                enabled = canPickRole,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
                LobbyActionContent(icon = { CodeGlyph() }, label = "Join Game")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlankButton(onClick = onViewStats, modifier = Modifier.weight(1f).fillMaxHeight()) {
                LobbyActionContent(icon = { ChartGlyph() }, label = "Stats")
            }
            PlankButton(onClick = onOpenSettings, modifier = Modifier.weight(1f).fillMaxHeight()) {
                LobbyActionContent(icon = { SlidersGlyph() }, label = "Settings")
            }
        }

        errorMessage?.let { message ->
            PlankPanel {
                Text(text = message, color = ErrorTextOnWood)
            }
        }
    }
}

/**
 * Shown while hosting ([LobbyScreen]'s `isHost == true`): a "Waiting for opponent..." screen that
 * also tells the host what name to tell their friend to look for.
 */
@Composable
private fun HostingBody(hostDisplayName: String?, onHome: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BouncingWaitCritter()
            Text("Waiting for opponent…", style = MaterialTheme.typography.headlineSmall)
            hostDisplayName?.let { name ->
                PlankPanel { Text("Host: $name") }
                PlankPanel { Text("Tell your friend to look for this name") }
            }
        }
        HomeButton(
            onClick = onHome,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).testTag("home-button"),
        )
    }
}

/**
 * Shown while choosing a host ([LobbyScreen]'s `isHost == false`): a searching state before any
 * host is found, then the discovered-host list once one is.
 */
@Composable
private fun ChooseHostBody(
    discoveredEndpoints: List<Pair<String, String>>,
    onEndpointSelected: (endpointId: String, endpointName: String) -> Unit,
    onHome: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (discoveredEndpoints.isEmpty()) {
                BouncingWaitCritter()
                Text("Looking for hosts…", style = MaterialTheme.typography.headlineSmall)
                PlankPanel { Text("Make sure your friend tapped \"Host Game\"") }
            } else {
                Text("Choose a host", style = MaterialTheme.typography.headlineSmall)
                discoveredEndpoints.forEach { (endpointId, endpointName) ->
                    PlankButton(onClick = { onEndpointSelected(endpointId, endpointName) }, modifier = Modifier.fillMaxWidth()) {
                        Text(endpointName)
                    }
                }
            }
        }
        HomeButton(
            onClick = onHome,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).testTag("home-button"),
        )
    }
}

/**
 * Shared body for both the host's and the discoverer's connection-request dialogs: the friend's
 * name on its own line (kept as its own [Text] node, rather than folded into one string, so a
 * test can assert on it exactly) plus the authentication code to confirm against their screen.
 */
@Composable
private fun AuthenticationCodeDialogText(endpointName: String, authenticationDigits: String) {
    Column {
        Text(endpointName)
        Text("Code: $authenticationDigits")
        Text("Make sure it matches your friend's screen.")
    }
}

/** An icon stacked above its label, used for every action button in [LobbyScreen]'s two rows. */
@Composable
private fun LobbyActionContent(icon: @Composable () -> Unit, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        icon()
        Text(label, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 15.sp)
    }
}
