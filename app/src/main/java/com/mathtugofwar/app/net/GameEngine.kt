package com.mathtugofwar.app.net

import com.mathtugofwar.app.domain.MatchState
import com.mathtugofwar.app.domain.Side
import com.mathtugofwar.app.domain.applyCorrectAnswer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/**
 * Host-authoritative match engine.
 *
 * The HOST device is the single source of truth for [MatchState]. Both the host player's own
 * correct answers (via [submitCorrectAnswer]) and `CorrectAnswer` messages received from the
 * guest are pushed onto one [Channel], which is drained by exactly one coroutine launched on
 * [scope]. Because that coroutine applies [applyCorrectAnswer] and publishes the resulting
 * [MatchState] one event at a time -- never concurrently -- two near-simultaneous correct answers
 * from either side are always resolved in some definite order, so the match converges on exactly
 * one winner, never a draw or a crash. After every change the host broadcasts a
 * `MatchStateUpdate` to the guest.
 *
 * The GUEST never computes [MatchState] itself: [submitCorrectAnswer] just sends a
 * `CorrectAnswer` message to the host, and [matchState] mirrors whatever `MatchStateUpdate` the
 * host most recently broadcast.
 *
 * [scope] is where this engine launches its long-lived coroutines (the channel-draining loop and
 * the incoming-message collector). They never complete on their own; they stop when [scope] is
 * cancelled. Production callers should pass a scope tied to the owning component's lifecycle.
 * Tests should pass a scope that uses the test's dispatcher so `advanceUntilIdle()` drives the
 * engine deterministically (see GameEngineTest for why that is `this + Job()`, not
 * `backgroundScope`).
 */
class GameEngine(
    private val transport: ConnectionTransport,
    private val isHost: Boolean,
    private val scope: CoroutineScope,
) {

    private val _matchState = MutableStateFlow(MatchState())
    val matchState: StateFlow<MatchState> = _matchState.asStateFlow()

    // Host-only: the single sequential funnel for both local and remote correct answers.
    // Exactly one coroutine (started below) drains this, so events are always applied one at a
    // time, in some definite order -- never concurrently.
    private val pendingCorrectAnswers = Channel<Side>(Channel.UNLIMITED)

    init {
        if (isHost) {
            scope.launch {
                for (side in pendingCorrectAnswers) {
                    val current = _matchState.value
                    val updated = current.applyCorrectAnswer(side)
                    // After a winner, applyCorrectAnswer is a no-op; only broadcast real changes.
                    if (updated != current) {
                        _matchState.value = updated
                        transport.send(GameMessage.MatchStateUpdate(updated.pullCount, updated.winner).encode())
                    }
                }
            }
            transport.incomingMessages()
                .onEach { bytes ->
                    val message = decodeGameMessage(bytes)
                    if (message is GameMessage.CorrectAnswer) {
                        pendingCorrectAnswers.trySend(message.side)
                    }
                }
                .launchIn(scope)
        } else {
            transport.incomingMessages()
                .onEach { bytes ->
                    val message = decodeGameMessage(bytes)
                    if (message is GameMessage.MatchStateUpdate) {
                        _matchState.value = MatchState(pullCount = message.pullCount, winner = message.winner)
                    }
                }
                .launchIn(scope)
        }
    }

    /**
     * Registers a correct answer for this device's player.
     *
     * On the host, this is funneled through [pendingCorrectAnswers] alongside any correct
     * answers received from the guest. On the guest, this just notifies the host.
     */
    fun submitCorrectAnswer() {
        if (isHost) {
            pendingCorrectAnswers.trySend(Side.HOST)
        } else {
            transport.send(GameMessage.CorrectAnswer(Side.GUEST).encode())
        }
    }
}
