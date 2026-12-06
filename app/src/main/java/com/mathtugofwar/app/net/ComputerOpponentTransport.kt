package com.mathtugofwar.app.net

import com.mathtugofwar.app.domain.Animal
import com.mathtugofwar.app.domain.Side
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Simulates a computer-controlled guest opponent for solo play, entirely through the existing
 * [ConnectionTransport] interface -- [GameEngine] drives this exactly as it would a real guest,
 * with no changes of its own.
 *
 * On construction, this "connects" instantly and synthesizes the guest-side handshake a real
 * guest would send ([GameMessage.RosterPick] with a random [Animal], then
 * [GameMessage.ReadyToStart]), so [GameEngine]/`Navigation.kt`'s host flow proceeds exactly as it
 * would for a real guest who joined and locked in immediately.
 *
 * It then runs a repeating timer (paced by [ramp]) that pushes a synthetic
 * [GameMessage.CorrectAnswer] for [Side.GUEST] into its own incoming flow on every tick --
 * exactly the message a real guest's tap would produce. [send] inspects every outbound
 * [GameMessage.MatchStateUpdate] (the only thing [GameEngine] ever sends after an applied correct
 * answer, host's or guest's) and re-paces [ramp] on each one, so the ramp shortens on either
 * side's pulls, not just the computer's own.
 *
 * [scope]'s ramp timer never completes on its own, by design. In production, [scope] is a
 * long-lived scope (e.g. the app's own) that nothing ever joins on, so this is never an issue. In
 * tests under `runTest`, pass `backgroundScope` rather than `this`/`this + Job()`: `runTest` tries
 * to drain all *foreground* scheduled virtual-time work at the end of the test body, and a live
 * `delay()` loop never satisfies that drain (unlike [GameEngine]'s listeners, which only ever
 * suspend on a channel with nothing scheduled once idle) -- `backgroundScope` is exempt from that
 * drain while still letting explicit `advanceTimeBy`/`runCurrent` calls fire its ticks on demand.
 */
class ComputerOpponentTransport(
    private val scope: CoroutineScope,
    private val ramp: ComputerOpponentRamp = ComputerOpponentRamp(),
    private val random: Random = Random,
) : ConnectionTransport {

    private val incoming = Channel<ByteArray>(Channel.UNLIMITED)
    private val status = MutableStateFlow(ConnectionStatus.CONNECTED)
    private var rampJob: Job? = null

    init {
        incoming.trySend(GameMessage.RosterPick(Side.GUEST, Animal.entries.random(random)).encode())
        incoming.trySend(GameMessage.ReadyToStart(Side.GUEST).encode())
        startRamp()
    }

    override fun send(bytes: ByteArray) {
        val message = runCatching { decodeGameMessage(bytes) }.getOrNull()
        if (message is GameMessage.MatchStateUpdate) {
            ramp.onPull()
        }
    }

    /** Resets [ramp] to its baseline and restarts the timer so the next tick waits the fresh interval. */
    fun resetRamp() {
        ramp.reset()
        rampJob?.cancel()
        startRamp()
    }

    /** Test-only: the ramp's current interval, to assert on its pacing without a real timer. */
    fun currentRampIntervalMsForTest(): Long = ramp.currentIntervalMs

    override fun incomingMessages(): Flow<ByteArray> = incoming.receiveAsFlow()
    override fun connectionStatus(): Flow<ConnectionStatus> = status

    // Never actually called: solo mode skips pairing/discovery entirely (see Navigation.kt).
    override fun startHosting(onStartFailed: (reason: String) -> Unit, onIncomingRequest: (String, String) -> Unit) = Unit
    override fun startDiscovery(onStartFailed: (reason: String) -> Unit, onDeviceFound: (String, String) -> Unit) = Unit
    override fun acceptConnection(endpointId: String) = Unit
    override fun rejectConnection(endpointId: String) = Unit

    override fun disconnect() {
        rampJob?.cancel()
    }

    private fun startRamp() {
        rampJob = scope.launch {
            while (true) {
                delay(ramp.currentIntervalMs)
                incoming.trySend(GameMessage.CorrectAnswer(Side.GUEST).encode())
            }
        }
    }
}
