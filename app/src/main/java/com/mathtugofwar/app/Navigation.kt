package com.mathtugofwar.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.DifficultyTier
import com.mathtugofwar.app.domain.Side
import com.mathtugofwar.app.net.ConnectionTransport
import com.mathtugofwar.app.net.GameEngine
import com.mathtugofwar.app.net.GameMessage
import com.mathtugofwar.app.net.decodeGameMessage
import com.mathtugofwar.app.net.encode
import com.mathtugofwar.app.sound.NoOpSoundEffects
import com.mathtugofwar.app.sound.SoundEffects
import com.mathtugofwar.app.ui.difficulty.DifficultyPickScreen
import com.mathtugofwar.app.ui.game.GameScreen
import com.mathtugofwar.app.ui.lobby.LobbyScreen
import com.mathtugofwar.app.ui.result.ResultScreen
import com.mathtugofwar.app.ui.roster.RosterPickScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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
    data class Game(val myAnimal: Animal, val myTier: DifficultyTier) : Screen
    data class Result(val myAnimal: Animal, val myTier: DifficultyTier, val didWin: Boolean) : Screen
}

/**
 * The single navigation host: `Lobby -> RosterPick -> DifficultyPick -> Game -> Result`, all over
 * one [transport] for the whole app lifetime.
 *
 * From [Screen.Result], "Play Again"/"Rematch" goes straight back to [Screen.Game] with a fresh
 * [GameEngine] (and so a fresh match state) on the same [transport], and "Choose New Team" goes back
 * to [Screen.RosterPick] -- neither re-pairs, since the existing connection is reused.
 *
 * Roster picks are exchanged with [GameMessage.RosterPick]: each side sends its own pick as soon as
 * it confirms, and never waits for the opponent's. See [RosterPickRouter] for how the opponent's
 * pick is captured without racing the [GameEngine]'s own collector on [transport].
 */
@Composable
fun MathTugOfWarApp(transport: ConnectionTransport, soundEffects: SoundEffects = NoOpSoundEffects) {
    val appScope = rememberCoroutineScope()
    val router = remember(transport) { RosterPickRouter(transport) }
    LaunchedEffect(router) { router.run() }
    val opponentAnimal by router.opponentAnimal.collectAsState()

    var screen by remember { mutableStateOf<Screen>(Screen.Lobby) }
    var mySide by remember { mutableStateOf(Side.HOST) }
    var activeMatch by remember { mutableStateOf<ActiveMatch?>(null) }

    // A match's engine lives from the moment its game starts until the next match starts (or the
    // players go back to pick a new team), so messages trailing in after the win -- while this
    // device is on the result screen -- land on the finished engine as harmless no-ops.
    fun startMatch(myAnimal: Animal, myTier: DifficultyTier) {
        activeMatch?.cancel()
        activeMatch = ActiveMatch.start(router, isHost = mySide == Side.HOST, parent = appScope)
        screen = Screen.Game(myAnimal, myTier)
    }

    fun endActiveMatch() {
        activeMatch?.cancel()
        activeMatch = null
    }

    when (val current = screen) {
        Screen.Lobby -> LobbyScreen(
            transport = transport,
            onConnected = { isHost ->
                mySide = if (isHost) Side.HOST else Side.GUEST
                screen = Screen.RosterPick
            },
        )

        Screen.RosterPick -> RosterPickScreen(
            onPicked = { animal ->
                router.send(GameMessage.RosterPick(mySide, animal).encode())
                screen = Screen.DifficultyPick(animal)
            },
        )

        is Screen.DifficultyPick -> DifficultyPickScreen(
            onPicked = { tier -> startMatch(current.myAnimal, tier) },
        )

        // startMatch always sets activeMatch before switching to Screen.Game.
        is Screen.Game -> activeMatch?.let { match ->
            GameScreen(
                engine = match.engine,
                mySide = mySide,
                myAnimal = current.myAnimal,
                // Until the opponent's pick arrives, mirror this player's own animal; the trio
                // redraws as soon as their RosterPick lands.
                opponentAnimal = opponentAnimal ?: current.myAnimal,
                myTier = current.myTier,
                onMatchEnded = { winner ->
                    screen = Screen.Result(current.myAnimal, current.myTier, didWin = winner == mySide)
                },
                soundEffects = soundEffects,
            )
        }

        is Screen.Result -> ResultScreen(
            didWin = current.didWin,
            teamName = current.myAnimal.displayName(),
            animal = current.myAnimal,
            onPlayAgain = { startMatch(current.myAnimal, current.myTier) },
            onChooseNewTeam = {
                endActiveMatch()
                screen = Screen.RosterPick
            },
        )
    }
}

private fun Animal.displayName(): String = name.lowercase().replaceFirstChar { it.uppercaseChar() }

/** One match's [GameEngine] together with the scope its coroutines run on, so it can be torn down. */
private class ActiveMatch(val engine: GameEngine, private val scope: CoroutineScope) {
    fun cancel() = scope.cancel()

    companion object {
        fun start(transport: ConnectionTransport, isHost: Boolean, parent: CoroutineScope): ActiveMatch {
            val scope = CoroutineScope(parent.coroutineContext + Job(parent.coroutineContext[Job]))
            return ActiveMatch(GameEngine(transport, isHost, scope), scope)
        }
    }
}

/**
 * A [ConnectionTransport] wrapper that is the *only* collector of the real transport's
 * [ConnectionTransport.incomingMessages], for the whole app lifetime (see [run]).
 *
 * Why this exists: both real and fake transports back [ConnectionTransport.incomingMessages] with
 * a single point-to-point `Channel` (`receiveAsFlow`), so every message is delivered to exactly
 * one of however many collectors are active. [GameEngine] permanently collects that flow and
 * silently drops anything that is not a `CorrectAnswer`/`MatchStateUpdate`. If the opponent's
 * [GameMessage.RosterPick] arrived while an engine was collecting -- which is routine, since
 * neither side waits for the other before starting its game -- the engine would swallow it.
 *
 * So this router takes every incoming message first: a [GameMessage.RosterPick] updates
 * [opponentAnimal], and everything else is forwarded, unchanged, into this wrapper's own
 * [incomingMessages], which is what each [GameEngine] (constructed on this wrapper, not the raw
 * transport) collects. The opponent's pick is therefore captured no matter when it arrives
 * relative to engine construction, and a later pick (after "Choose New Team") replaces it.
 */
private class RosterPickRouter(private val transport: ConnectionTransport) : ConnectionTransport by transport {

    private val _opponentAnimal = MutableStateFlow<Animal?>(null)
    val opponentAnimal: StateFlow<Animal?> = _opponentAnimal.asStateFlow()

    private val forwarded = Channel<ByteArray>(Channel.UNLIMITED)

    /** Routes the real transport's incoming messages until cancelled. */
    suspend fun run() {
        transport.incomingMessages().collect { bytes ->
            val rosterPick = runCatching { decodeGameMessage(bytes) }.getOrNull() as? GameMessage.RosterPick
            if (rosterPick != null) {
                _opponentAnimal.value = rosterPick.animal
            } else {
                forwarded.trySend(bytes)
            }
        }
    }

    override fun incomingMessages(): Flow<ByteArray> = forwarded.receiveAsFlow()
}
