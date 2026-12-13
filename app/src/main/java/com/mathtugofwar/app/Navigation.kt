package com.mathtugofwar.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.ComputerStrength
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.domain.Side
import com.mathtugofwar.app.net.ComputerOpponentTransport
import com.mathtugofwar.app.net.ConnectionTransport
import com.mathtugofwar.app.net.ConnectionUiState
import com.mathtugofwar.app.net.DisconnectWatcher
import com.mathtugofwar.app.net.GameEngine
import com.mathtugofwar.app.net.GameMessage
import com.mathtugofwar.app.net.decodeGameMessage
import com.mathtugofwar.app.net.encode
import com.mathtugofwar.app.settings.InMemoryUsernameStore
import com.mathtugofwar.app.settings.UsernameStore
import com.mathtugofwar.app.settings.effectiveDisplayName
import com.mathtugofwar.app.sound.NoOpSoundEffects
import com.mathtugofwar.app.sound.SoundEffects
import com.mathtugofwar.app.stats.InMemoryStatsStore
import com.mathtugofwar.app.stats.MatchOutcome
import com.mathtugofwar.app.stats.OpponentKind
import com.mathtugofwar.app.stats.StatsStore
import com.mathtugofwar.app.ui.about.AboutScreen
import com.mathtugofwar.app.ui.difficulty.DifficultyNoticeScreen
import com.mathtugofwar.app.ui.difficulty.DifficultyPickScreen
import com.mathtugofwar.app.ui.game.COUNTDOWN_STEP_MS
import com.mathtugofwar.app.ui.game.GameScreen
import com.mathtugofwar.app.ui.help.HelpScreen
import com.mathtugofwar.app.ui.lobby.LobbyScreen
import com.mathtugofwar.app.ui.privacy.PrivacyPolicyScreen
import com.mathtugofwar.app.ui.result.ResultScreen
import com.mathtugofwar.app.ui.roster.RosterPickScreen
import com.mathtugofwar.app.ui.settings.SettingsScreen
import com.mathtugofwar.app.ui.stats.StatsScreen
import com.mathtugofwar.app.ui.strength.ComputerStrengthPickScreen
import com.mathtugofwar.app.ui.theme.ForestDialog
import com.mathtugofwar.app.ui.theme.PlankButton
import com.mathtugofwar.app.ui.waiting.WaitingForOpponentScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/** The app's screens, in flow order. Each carries exactly the picks made so far. */
private sealed interface Screen {
    data object Lobby : Screen
    data object RosterPick : Screen
    data class DifficultyPick(val myAnimal: Animal) : Screen
    data class ComputerStrengthPick(val myAnimal: Animal, val myTier: DifficultyTier) : Screen
    data class GuestDifficultyNotice(val myAnimal: Animal) : Screen
    data class WaitingForOpponent(val myAnimal: Animal, val myTier: DifficultyTier) : Screen
    data class Game(val myAnimal: Animal, val myTier: DifficultyTier) : Screen
    data class Result(val myAnimal: Animal, val myTier: DifficultyTier, val didWin: Boolean) : Screen
    data object Stats : Screen
    data object Settings : Screen
    data object Help : Screen
    data object About : Screen
    data object PrivacyPolicy : Screen
}

/**
 * The single navigation host: `Lobby -> RosterPick -> DifficultyPick/GuestDifficultyNotice ->
 * ComputerStrengthPick (solo only) -> WaitingForOpponent -> Game -> Result`, all over one
 * [transport] for the whole app lifetime. Nothing after the lobby re-pairs, except going back to
 * the lobby after a lost connection.
 *
 * Roster picks: each side sends [GameMessage.RosterPick] as soon as it confirms, and never waits
 * for the opponent's. Their pick is drawn as soon as it arrives (see [MessageRouter]).
 *
 * Difficulty pick, for a human-vs-human match: only the HOST picks, on [Screen.DifficultyPick].
 * It sends [GameMessage.DifficultyPick] with its choice, and the GUEST -- who never sees
 * [Screen.DifficultyPick] at all -- is shown [Screen.GuestDifficultyNotice] instead, which waits
 * for that message (via [MessageRouter.hostTierChoice]) and displays it. Both sides then use that
 * one shared tier for the match. (Play vs Computer is unaffected: the human is always HOST there,
 * picks on [Screen.DifficultyPick] as normal, and the computer opponent ignores DifficultyPick.)
 * Solo play then continues to [Screen.ComputerStrengthPick], which applies the chosen
 * [ComputerStrength] to the [ComputerOpponentTransport]'s ramp, before proceeding to the normal
 * start-match handshake; two-player mode skips that screen entirely.
 *
 * Start handshake, for a match that follows a difficulty pick (the first match, and the first
 * after "Choose New Team"). Kids pick at different speeds, so neither side may start alone. Like
 * rematches, it follows the host's authority over matches:
 * - After its pick (or notice), each side waits on [Screen.WaitingForOpponent]. The guest sends
 *   [GameMessage.ReadyToStart] (GUEST) at once.
 * - The host starts its match only once it has picked *and* the guest's ReadyToStart has arrived,
 *   in whichever order, and then sends ReadyToStart (HOST) as the start signal.
 * - The guest starts its match when that start signal arrives.
 * So the host's match inbox is always open before the guest can send its first answer, and the
 * guest's inbox is open before the host's first state update arrives. The guest's readiness is
 * forgotten whenever a match starts or the players go back to pick a new team.
 *
 * Post-result handshake, which keeps both devices on the same screen:
 * - "Choose New Team" (either side): go to [Screen.RosterPick] and send
 *   [GameMessage.NewTeamRequest]. Receiving one while in a game or on the result screen pulls this
 *   side to [Screen.RosterPick] too. Receiving one while already picking is a crossed request and
 *   is ignored.
 * - "Play Again"/"Rematch" follows the host's authority over matches. The host starts a fresh
 *   match and sends [GameMessage.RematchRequest]. The guest only *asks*, by sending a
 *   RematchRequest, and starts its fresh match when the host's RematchRequest arrives. So
 *   whichever side taps first, the guest's match always starts after the host's, and both are in
 *   the same match. On receipt:
 *   - Guest: always follows the host into a fresh match from [Screen.Game] or [Screen.Result].
 *     This includes a game the host already finished alone, which would otherwise be a dead end.
 *   - Host: obeys the guest's request (starting a fresh match and confirming it back) only if its
 *     current match has finished. If its match is still running, the request crossed the host's
 *     own RematchRequest in flight; the guest will follow that one, so this is ignored.
 *   - While picking (roster/difficulty), a RematchRequest is ignored: a new-team flow, which wins
 *     over a crossed rematch, is already under way.
 *
 * Stale traffic: each match reads from its own fresh inbox, opened by [MessageRouter.openMatchInbox]
 * at the exact moment the match starts, and closed when the players go back to pick a new team. So
 * nothing the opponent sent before a match started can leak into it.
 *
 * Losing the connection: once past the lobby, a [DisconnectWatcher] watches the link. When an
 * established connection drops (the peer hung up, walked out of range, or its app died), the
 * running match is torn down and a modal "Connection lost" dialog offers "Back to Lobby" (hang up
 * cleanly and pair again) or "Quit" ([onQuit]). Nothing is left running on a frozen screen.
 *
 * Match outcomes are tracked locally via [statsStore] (see
 * [com.mathtugofwar.app.stats.StatsStore]): a clean win/loss is recorded when a match's
 * [GameScreen.onMatchEnded] fires; quitting mid-match (GameScreen's Quit button, via [quitMatch])
 * or losing the connection mid-match records it as Aborted instead. A "match in progress" marker
 * (set in [startMatch], cleared on any of those outcomes) also lets a match cut short by the
 * process dying outright get counted as Aborted retroactively, the next time the app starts (see
 * [StatsStore.reconcileDanglingMatch]). The Lobby's "Stats" button opens [Screen.Stats] to show
 * the running totals, split by opponent kind (human vs. computer, see [currentOpponentKind]).
 *
 * [requestPermissions] is handed to [LobbyScreen], which runs it before hosting or joining.
 * [localDisplayName] is the per-launch random fallback name (the name [transport] advertises
 * under when nothing else has been chosen); the player's own chosen username, from
 * [usernameStore], takes over wherever that name is shown once set (the Lobby's "You are: ..."
 * line, and -- for the real transport -- what the other phone sees in pairing). The Lobby's
 * "Settings" entry opens [Screen.Settings] to set or change it.
 */
@Composable
fun MathTugOfWarApp(
    transport: ConnectionTransport,
    soundEffects: SoundEffects = NoOpSoundEffects,
    statsStore: StatsStore = InMemoryStatsStore(),
    usernameStore: UsernameStore = InMemoryUsernameStore(),
    onQuit: () -> Unit = {},
    localDisplayName: String? = null,
    requestPermissions: (onResult: (granted: Boolean) -> Unit) -> Unit = { onResult -> onResult(true) },
) {
    val appScope = rememberCoroutineScope()
    val chosenUsername by usernameStore.username.collectAsState()
    val displayName = localDisplayName?.let { effectiveDisplayName(chosenUsername, it) } ?: chosenUsername
    // Swappable so "Play vs Computer" can switch the session onto a ComputerOpponentTransport
    // without restarting the app; defaults to the real transport passed in for two-player mode.
    var activeTransport by remember { mutableStateOf(transport) }
    val router = remember(activeTransport) { MessageRouter(activeTransport) }
    val opponentAnimal by router.opponentAnimal.collectAsState()
    // Collects on appScope, so it stops when this composition leaves.
    val disconnectWatcher = remember(activeTransport) { DisconnectWatcher(activeTransport, appScope) }
    var connectionLost by remember { mutableStateOf(false) }

    var screen by remember { mutableStateOf<Screen>(Screen.Lobby) }
    var mySide by remember { mutableStateOf(Side.HOST) }
    var activeMatch by remember { mutableStateOf<ActiveMatch?>(null) }
    // Host only: the guest has picked its difficulty for the upcoming match (start handshake).
    var guestReady by remember { mutableStateOf(false) }

    /** Which opponent kind the current match (or the one about to start) is against -- see [StatsStore]. */
    fun currentOpponentKind(): OpponentKind =
        if (activeTransport is ComputerOpponentTransport) OpponentKind.COMPUTER else OpponentKind.HUMAN

    // A match's engine lives from the moment its game starts until the next match starts (or the
    // players go back to pick a new team). Messages that trail in after the win, while this device
    // is on the result screen, land on the finished engine as harmless no-ops.
    fun startMatch(myAnimal: Animal, myTier: DifficultyTier) {
        activeMatch?.cancel()
        // Covers the first match and every Rematch (both call startMatch): the computer's pace
        // must start fair again at the start of every fresh match, never carrying over the
        // previous match's hard pace.
        (activeTransport as? ComputerOpponentTransport)?.resetRamp()
        activeMatch = ActiveMatch.start(router.openMatchInbox(), isHost = mySide == Side.HOST, parent = appScope)
        statsStore.markMatchInProgress(currentOpponentKind())
        screen = Screen.Game(myAnimal, myTier)
    }

    fun goToNewTeam() {
        activeMatch?.cancel()
        activeMatch = null
        guestReady = false
        router.closeMatchInbox()
        router.clearHostTierChoice()
        screen = Screen.RosterPick
    }

    /** Host only: both sides have picked, so start the match and give the guest the go-ahead. */
    fun hostStartsHandshakeMatch(myAnimal: Animal, myTier: DifficultyTier) {
        guestReady = false
        startMatch(myAnimal, myTier)
        router.send(GameMessage.ReadyToStart(Side.HOST))
    }

    fun onLocalDifficultyPicked(myAnimal: Animal, myTier: DifficultyTier) {
        screen = Screen.WaitingForOpponent(myAnimal, myTier)
        if (mySide == Side.HOST) {
            if (guestReady) hostStartsHandshakeMatch(myAnimal, myTier)
        } else {
            router.send(GameMessage.ReadyToStart(Side.GUEST))
        }
    }

    fun onRemoteReadyToStart(side: Side) {
        val waiting = screen as? Screen.WaitingForOpponent
        if (mySide == Side.HOST) {
            if (side != Side.GUEST) return
            guestReady = true
            if (waiting != null) hostStartsHandshakeMatch(waiting.myAnimal, waiting.myTier)
        } else if (side == Side.HOST && waiting != null) {
            startMatch(waiting.myAnimal, waiting.myTier)
        }
    }

    /** The current picks, if this side is in a game or on its result screen; null while picking. */
    fun currentPicks(): Pair<Animal, DifficultyTier>? = when (val current = screen) {
        is Screen.Game -> current.myAnimal to current.myTier
        is Screen.Result -> current.myAnimal to current.myTier
        else -> null
    }

    fun onLocalPlayAgain(myAnimal: Animal, myTier: DifficultyTier) {
        router.send(GameMessage.RematchRequest)
        // The host starts at once. The guest waits for the host's confirming RematchRequest.
        if (mySide == Side.HOST) startMatch(myAnimal, myTier)
    }

    fun onRemoteRematchRequest() {
        val (myAnimal, myTier) = currentPicks() ?: return
        if (mySide == Side.HOST) {
            val currentMatchFinished = activeMatch?.engine?.matchState?.value?.winner != null
            if (!currentMatchFinished) return
            startMatch(myAnimal, myTier)
            router.send(GameMessage.RematchRequest)
        } else {
            startMatch(myAnimal, myTier)
        }
    }

    fun onRemoteNewTeamRequest() {
        if (currentPicks() != null) goToNewTeam()
    }

    /** The link dropped past the lobby: stop the match dead and ask the player what to do. */
    fun onConnectionLost() {
        // Only a drop with a match actually running counts as a mid-match Aborted -- a drop while
        // still picking (roster/difficulty/waiting) never started a match, so there is nothing to
        // abort.
        if (activeMatch != null) {
            statsStore.recordOutcome(currentOpponentKind(), MatchOutcome.ABORTED)
            statsStore.clearMatchInProgress()
        }
        activeMatch?.cancel()
        activeMatch = null
        guestReady = false
        router.closeMatchInbox()
        connectionLost = true
    }

    /** Hangs up cleanly and starts over at pairing, over the same transport. */
    fun backToLobby() {
        connectionLost = false
        activeMatch?.cancel()
        activeMatch = null
        guestReady = false
        router.resetForNewConnection()
        screen = Screen.Lobby
        // Also clears the transport's hosting/discovery role, so this player may pick either one.
        activeTransport.disconnect()
        // Reset off a computer session back to the real transport, so the Lobby can Host/Join
        // again -- without this, nothing ever returns Play vs Computer to two-player mode.
        activeTransport = transport
    }

    /** The player deliberately ended a match early (GameScreen's Quit): counts as Aborted, not a Win/Loss. */
    fun quitMatch() {
        val opponentKind = currentOpponentKind()
        statsStore.recordOutcome(opponentKind, MatchOutcome.ABORTED)
        statsStore.clearMatchInProgress()
        backToLobby()
    }

    // Only a drop of an *established* link counts. DISCONNECTED is also the starting state (and
    // what a failed lobby attempt falls back to), so a bare DISCONNECTED is not a lost connection.
    LaunchedEffect(disconnectWatcher) {
        var wasConnected = false
        disconnectWatcher.state.collect { state ->
            when (state) {
                ConnectionUiState.Connected -> wasConnected = true
                ConnectionUiState.Disconnected -> {
                    if (wasConnected && screen != Screen.Lobby) onConnectionLost()
                    wasConnected = false
                }
                ConnectionUiState.Reconnecting -> Unit
            }
        }
    }

    // Started once per router. The handlers run synchronously, inside the router's processing of
    // the request message, before the next message is routed. That pins each inbox switch to the
    // request's exact position in the incoming stream. The handlers only read and write the
    // remembered state holders above, so the captured instances always see current values.
    LaunchedEffect(router) {
        router.run(
            onReadyToStart = ::onRemoteReadyToStart,
            onRematchRequest = ::onRemoteRematchRequest,
            onNewTeamRequest = ::onRemoteNewTeamRequest,
        )
    }

    // Runs once, early: if a previous process died mid-match without ever clearing the marker
    // startMatch set, this retroactively counts it as Aborted (see StatsStore.reconcileDanglingMatch).
    LaunchedEffect(Unit) {
        statsStore.reconcileDanglingMatch()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val current = screen) {
            Screen.Lobby -> LobbyScreen(
                transport = activeTransport,
                localDisplayName = displayName,
                requestPermissions = requestPermissions,
                onConnected = { isHost ->
                    mySide = if (isHost) Side.HOST else Side.GUEST
                    screen = Screen.RosterPick
                },
                onPlayComputer = {
                    // Grace matches GameScreen's on-screen 3-2-1 countdown, so the computer's own
                    // real-timer ramp doesn't score a free pull while the human's keypad is still
                    // disabled waiting out that countdown.
                    activeTransport = ComputerOpponentTransport(scope = appScope, startupGraceMs = 3 * COUNTDOWN_STEP_MS)
                    mySide = Side.HOST
                    screen = Screen.RosterPick
                },
                onViewStats = { screen = Screen.Stats },
                onOpenSettings = { screen = Screen.Settings },
            )

            Screen.RosterPick -> RosterPickScreen(
                onPicked = { animal ->
                    router.send(GameMessage.RosterPick(mySide, animal))
                    // Only the host picks the match's difficulty in a human-vs-human match (and
                    // the only player in Play vs Computer is always HOST); the guest is notified
                    // of the host's choice instead (see Screen.GuestDifficultyNotice).
                    screen = if (mySide == Side.HOST) {
                        Screen.DifficultyPick(animal)
                    } else {
                        Screen.GuestDifficultyNotice(animal)
                    }
                },
                onBack = ::backToLobby,
            )

            is Screen.DifficultyPick -> DifficultyPickScreen(
                onPicked = { tier ->
                    router.send(GameMessage.DifficultyPick(Side.HOST, tier))
                    if (activeTransport is ComputerOpponentTransport) {
                        screen = Screen.ComputerStrengthPick(current.myAnimal, tier)
                    } else {
                        onLocalDifficultyPicked(current.myAnimal, tier)
                    }
                },
                onHome = ::backToLobby,
            )

            is Screen.ComputerStrengthPick -> ComputerStrengthPickScreen(
                onPicked = { strength ->
                    (activeTransport as ComputerOpponentTransport).applyStrength(strength)
                    onLocalDifficultyPicked(current.myAnimal, current.myTier)
                },
                onHome = ::backToLobby,
            )

            is Screen.GuestDifficultyNotice -> {
                val hostTier by router.hostTierChoice.collectAsState()
                DifficultyNoticeScreen(
                    tier = hostTier,
                    onContinue = {
                        hostTier?.let { tier -> onLocalDifficultyPicked(current.myAnimal, tier) }
                    },
                    onHome = ::backToLobby,
                )
            }

            is Screen.WaitingForOpponent -> WaitingForOpponentScreen(onHome = ::backToLobby)

            // startMatch always sets activeMatch before switching to Screen.Game. Keying on the
            // match gives every match a fresh GameScreen (fresh equation, fresh "match ended"
            // latch), even when one game replaces another directly (a guest pulled out of a game
            // into a rematch).
            is Screen.Game -> activeMatch?.let { match ->
                key(match) {
                    GameScreen(
                        engine = match.engine,
                        mySide = mySide,
                        myAnimal = current.myAnimal,
                        // Until the opponent's pick arrives, mirror this player's own animal. The
                        // trio redraws as soon as their RosterPick lands.
                        opponentAnimal = opponentAnimal ?: current.myAnimal,
                        myTier = current.myTier,
                        onMatchEnded = { winner ->
                            val outcome = if (winner == mySide) MatchOutcome.WIN else MatchOutcome.LOSS
                            statsStore.recordOutcome(currentOpponentKind(), outcome)
                            statsStore.clearMatchInProgress()
                            screen = Screen.Result(current.myAnimal, current.myTier, didWin = winner == mySide)
                        },
                        soundEffects = soundEffects,
                        onQuit = ::quitMatch,
                    )
                }
            }

            is Screen.Result -> ResultScreen(
                didWin = current.didWin,
                teamName = if (mySide == Side.HOST) "1" else "2",
                animal = current.myAnimal,
                onPlayAgain = { onLocalPlayAgain(current.myAnimal, current.myTier) },
                onChooseNewTeam = {
                    goToNewTeam()
                    router.send(GameMessage.NewTeamRequest)
                },
                onHome = ::backToLobby,
            )

            Screen.Stats -> {
                val stats by statsStore.stats.collectAsState()
                StatsScreen(stats = stats, onBack = { screen = Screen.Lobby })
            }

            Screen.Settings -> SettingsScreen(
                currentUsername = displayName.orEmpty(),
                onSave = { name ->
                    usernameStore.setUsername(name)
                    screen = Screen.Lobby
                },
                onHelp = { screen = Screen.Help },
                onAbout = { screen = Screen.About },
                onPrivacyPolicy = { screen = Screen.PrivacyPolicy },
                onHome = { screen = Screen.Lobby },
            )

            Screen.Help -> HelpScreen(onHome = ::backToLobby)
            Screen.About -> AboutScreen(onHome = ::backToLobby)
            Screen.PrivacyPolicy -> PrivacyPolicyScreen(onHome = ::backToLobby)
        }
    }

    if (connectionLost) {
        ForestDialog(
            // Modal on purpose: back/outside taps don't dismiss it; there is no screen to go back to.
            onDismissRequest = {},
            title = { Text("Connection lost") },
            text = { Text("The other phone disconnected.") },
            confirmButton = { PlankButton(onClick = { backToLobby() }) { Text("Back to Lobby") } },
            dismissButton = { PlankButton(onClick = onQuit) { Text("Quit") } },
        )
    }
}

/** One match's [GameEngine] together with the scope its coroutines run on, so it can be torn down. */
private class ActiveMatch(val engine: GameEngine, private val scope: CoroutineScope) {
    fun cancel() = scope.cancel()

    companion object {
        fun start(transport: ConnectionTransport, isHost: Boolean, parent: CoroutineScope): ActiveMatch {
            // A SupervisorJob child of the app scope: structurally, a failed coroutine in one
            // match's engine cancels only that match's scope, never the app scope (so later
            // matches and the router keep working). It does NOT make failures harmless: an
            // uncaught exception still goes to the thread's default handler and can crash the
            // process. Today that can't happen only because MessageRouter drops undecodable bytes
            // before they reach an engine.
            val scope = CoroutineScope(parent.coroutineContext + SupervisorJob(parent.coroutineContext[Job]))
            return ActiveMatch(GameEngine(transport, isHost, scope), scope)
        }
    }
}

/**
 * The *only* collector of the real transport's [ConnectionTransport.incomingMessages], for the
 * whole app lifetime (see [run]).
 *
 * Why this exists: both real and fake transports back [ConnectionTransport.incomingMessages] with
 * a single point-to-point `Channel` (`receiveAsFlow`), so every message reaches exactly one of
 * however many collectors are active. [GameEngine] collects that flow permanently and silently
 * drops anything that is not a `CorrectAnswer`/`MatchStateUpdate`. So any other message (a
 * RosterPick, a rematch/new-team request) would be lost if it arrived while an engine was
 * collecting the raw flow.
 *
 * So this router decodes every message first and dispatches it:
 * - [GameMessage.RosterPick] updates [opponentAnimal]. A later pick (after "Choose New Team")
 *   replaces the earlier one.
 * - [GameMessage.DifficultyPick] (sent only by the host, in a human-vs-human match) updates
 *   [hostTierChoice], for [Screen.GuestDifficultyNotice] to display.
 * - [GameMessage.ReadyToStart]/[GameMessage.RematchRequest]/[GameMessage.NewTeamRequest] go to
 *   the navigation callbacks.
 * - Match traffic is forwarded to the current match's inbox, or dropped when no match is running.
 * - Undecodable bytes are dropped, so they can never crash an engine.
 *
 * Draining stale traffic: each match gets a brand-new inbox from [openMatchInbox] at the moment it
 * starts, and its engine reads only that inbox (through [MatchTransport]). Anything that arrived
 * before then went to the previous, now abandoned and closed inbox, or was dropped. So no
 * buffered `CorrectAnswer`/`MatchStateUpdate` is ever replayed into a later match. Swapping the
 * inbox makes the cut-off exact; draining one shared channel in place could not do that, because
 * a still-running old engine could take post-cut-off messages.
 *
 * Threading: [run] collects on the composition's (main) dispatcher, and [openMatchInbox] and
 * [closeMatchInbox] are called from UI callbacks or from [run]'s own handlers, so all access to
 * [matchInbox] happens on one thread.
 */
private class MessageRouter(private val transport: ConnectionTransport) {

    private val _opponentAnimal = MutableStateFlow<Animal?>(null)
    val opponentAnimal: StateFlow<Animal?> = _opponentAnimal.asStateFlow()

    private val _hostTierChoice = MutableStateFlow<DifficultyTier?>(null)
    val hostTierChoice: StateFlow<DifficultyTier?> = _hostTierChoice.asStateFlow()

    private var matchInbox: Channel<ByteArray>? = null

    fun send(message: GameMessage) = transport.send(message.encode())

    /** Forgets the host's last-announced tier, so a stale value can't flash before a fresh pick arrives. */
    fun clearHostTierChoice() {
        _hostTierChoice.value = null
    }

    /**
     * Abandons any previous match's inbox and opens a fresh, empty one. Returns a transport view for
     * the new match's [GameEngine] whose incoming messages come only from that inbox.
     */
    fun openMatchInbox(): ConnectionTransport {
        matchInbox?.close()
        val inbox = Channel<ByteArray>(Channel.UNLIMITED)
        matchInbox = inbox
        return MatchTransport(transport, inbox)
    }

    /** Forgets everything about the previous connection's opponent, ready to pair again. */
    fun resetForNewConnection() {
        closeMatchInbox()
        _opponentAnimal.value = null
        clearHostTierChoice()
    }

    /** Closes the current match's inbox. Match traffic is dropped until the next [openMatchInbox]. */
    fun closeMatchInbox() {
        matchInbox?.close()
        matchInbox = null
    }

    /** Routes the real transport's incoming messages until cancelled. */
    suspend fun run(
        onReadyToStart: (Side) -> Unit,
        onRematchRequest: () -> Unit,
        onNewTeamRequest: () -> Unit,
    ) {
        transport.incomingMessages().collect { bytes ->
            when (val message = runCatching { decodeGameMessage(bytes) }.getOrNull()) {
                null -> Unit
                is GameMessage.RosterPick -> _opponentAnimal.value = message.animal
                is GameMessage.DifficultyPick -> _hostTierChoice.value = message.tier
                is GameMessage.ReadyToStart -> onReadyToStart(message.side)
                GameMessage.RematchRequest -> onRematchRequest()
                GameMessage.NewTeamRequest -> onNewTeamRequest()
                else -> matchInbox?.trySend(bytes)
            }
        }
    }
}

/** One match's view of the transport: sends go out as normal, but incoming reads only the match's inbox. */
private class MatchTransport(
    transport: ConnectionTransport,
    private val inbox: Channel<ByteArray>,
) : ConnectionTransport by transport {
    override fun incomingMessages(): Flow<ByteArray> = inbox.receiveAsFlow()
}
