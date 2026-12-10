# Computer Opponent (Solo Mode) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a "Play vs Computer" mode: a new `ConnectionTransport` implementation that simulates a guest opponent whose pace ramps from fair to hard, reachable from the lobby with no pairing, permissions, or second device.

**Architecture:** `ComputerOpponentTransport` implements the existing `ConnectionTransport` interface, so the unmodified host-authoritative `GameEngine` and `Navigation.kt` message protocol drive it exactly as they would a real guest. It synthesizes the guest's `RosterPick`/`ReadyToStart` handshake on construction and its `CorrectAnswer` pulls on a timer whose interval is owned by a small, separately-testable `ComputerOpponentRamp`. `Navigation.kt` gets a swappable `activeTransport` (defaulting to the real one passed in) so tapping "Play vs Computer" in the lobby can switch the session onto a freshly constructed `ComputerOpponentTransport` without restarting the app.

**Tech Stack:** Kotlin, kotlinx.coroutines (`Channel`, `delay`, `kotlinx-coroutines-test`'s `runTest`/virtual time — same pattern `GameEngineTest` already uses).

**Spec:** `docs/superpowers/specs/2026-12-06-computer-opponent-design.md`

**Note on overlap:** This plan and `docs/superpowers/plans/2026-12-06-ui-polish.md` both touch `Navigation.kt` (that plan adds safe-area insets padding; this one adds `activeTransport`) and `LobbyScreen.kt` (that plan restyles it; this one adds a third button). The edits land in different parts of each file, but whichever plan executes second should re-read the file first rather than assume it matches what this plan quotes below.

## Global Constraints

- Solo mode must never request Bluetooth/location/nearby-device permissions — spec Anti-goals.
- No manual computer-difficulty picker; the computer never displays or solves a visible equation — spec Non-goals.
- `GameEngine` requires zero changes — spec Constraints.
- The ramp resets only at the start of a fresh match, including every Rematch, never mid-match — spec Anti-goals.
- `RosterPickScreen`, `DifficultyPickScreen`, `GameScreen`, and `ResultScreen` are reused exactly as they already exist — spec Goals.

## Review Focus

- The ramp must shorten on *either* side's pulls, not just the computer's own — pinned by Task 2's test asserting the interval shrinks after the host's own `submitCorrectAnswer()`.
- A Rematch must reset the ramp to baseline, not carry over the previous match's hard pace — pinned by Task 4's `NavigationTest` case.
- "Play vs Computer" must never call `requestPermissions` or touch the real `transport` passed into `MathTugOfWarApp` — pinned by a Task 4 test.
- The synthesized opponent animal must always be a valid roster member (a bad random call feeding `critterShapeFor` an invalid value would crash the match screen) — pinned by Task 2's roster-pick test.
- The computer's timer must keep running harmlessly after a match ends, never crashing or leaking unbounded work once nothing is listening for its pulls — pinned by Task 2's post-win test.

---

## File Structure

```
app/src/main/java/com/mathtugofwar/app/net/
  ComputerOpponentRamp.kt       # pure interval math: baseline -> floor, resettable
  ComputerOpponentTransport.kt  # ConnectionTransport impl simulating a computer guest

app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt  # modified: +"Play vs Computer" button
app/src/main/java/com/mathtugofwar/app/Navigation.kt            # modified: +activeTransport, +onPlayComputer wiring, +resetRamp() in startMatch

app/src/test/java/com/mathtugofwar/app/net/ComputerOpponentRampTest.kt       # new
app/src/test/java/com/mathtugofwar/app/net/ComputerOpponentTransportTest.kt  # new
app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt           # modified: +1 test
app/src/test/java/com/mathtugofwar/app/NavigationTest.kt                    # modified: +2 tests
```

---

### Task 1: ComputerOpponentRamp

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/net/ComputerOpponentRamp.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/net/ComputerOpponentRampTest.kt`

**Interfaces:**
- Produces:
  ```kotlin
  class ComputerOpponentRamp(
      baselineMs: Long = DEFAULT_BASELINE_MS,
      floorMs: Long = DEFAULT_FLOOR_MS,
      factor: Double = DEFAULT_FACTOR,
  ) {
      val currentIntervalMs: Long
      fun onPull()
      fun reset()
      companion object {
          const val DEFAULT_BASELINE_MS: Long  // = 2500
          const val DEFAULT_FLOOR_MS: Long     // = 700
          const val DEFAULT_FACTOR: Double     // = 0.92
      }
  }
  ```

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `starts at the baseline interval`() {
    val ramp = ComputerOpponentRamp(baselineMs = 2500, floorMs = 700, factor = 0.9)
    assertEquals(2500L, ramp.currentIntervalMs)
}

@Test
fun `each pull shortens the interval, never below the floor`() {
    val ramp = ComputerOpponentRamp(baselineMs = 2500, floorMs = 700, factor = 0.9)
    ramp.onPull()
    assertEquals(2250L, ramp.currentIntervalMs)
    repeat(50) { ramp.onPull() }
    assertEquals(700L, ramp.currentIntervalMs)
}

@Test
fun `reset returns the interval to baseline after pulls`() {
    val ramp = ComputerOpponentRamp(baselineMs = 2500, floorMs = 700, factor = 0.9)
    ramp.onPull()
    ramp.reset()
    assertEquals(2500L, ramp.currentIntervalMs)
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.ComputerOpponentRampTest"`
Expected: FAIL — `ComputerOpponentRamp` unresolved.

- [ ] **Step 3: Implement `ComputerOpponentRamp`**

`currentIntervalMs` starts at `baselineMs`; `onPull()` sets it to `(currentIntervalMs * factor).toLong().coerceAtLeast(floorMs)`; `reset()` sets it back to `baselineMs`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.ComputerOpponentRampTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/net/ComputerOpponentRamp.kt app/src/test/java/com/mathtugofwar/app/net/ComputerOpponentRampTest.kt
git commit -m "Add ComputerOpponentRamp: fair-to-hard interval math"
```

---

### Task 2: ComputerOpponentTransport

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/net/ComputerOpponentTransport.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/net/ComputerOpponentTransportTest.kt`

**Interfaces:**
- Consumes: `ConnectionTransport`, `ConnectionStatus`, `GameMessage`/`encode`/`decodeGameMessage` (existing), `Animal` (existing), `Side` (existing), `ComputerOpponentRamp` (Task 1).
- Produces:
  ```kotlin
  class ComputerOpponentTransport(
      private val scope: CoroutineScope,
      private val ramp: ComputerOpponentRamp = ComputerOpponentRamp(),
      private val random: Random = Random,
  ) : ConnectionTransport {
      fun resetRamp()
      fun currentRampIntervalMsForTest(): Long  // test-only, mirrors FakeConnectionTransport's *ForTest convention
  }
  ```

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `connects instantly and announces a roster pick and ready-to-start for GUEST`() = runTest {
    val computer = ComputerOpponentTransport(scope = this + Job())
    assertEquals(ConnectionStatus.CONNECTED, computer.connectionStatus().first())

    val messages = mutableListOf<GameMessage>()
    val job = launch { computer.incomingMessages().collect { messages += decodeGameMessage(it) } }
    advanceUntilIdle()
    job.cancel()

    val pick = messages.filterIsInstance<GameMessage.RosterPick>().single()
    assertEquals(Side.GUEST, pick.side)
    assertTrue(pick.animal in Animal.entries)
    assertTrue(messages.contains(GameMessage.ReadyToStart(Side.GUEST)))
}

@Test
fun `scores its own pulls on a timer once wired to a host engine`() = runTest {
    val ramp = ComputerOpponentRamp(baselineMs = 100, floorMs = 20, factor = 0.9)
    val computer = ComputerOpponentTransport(scope = this + Job(), ramp = ramp)
    val engine = GameEngine(computer, isHost = true, scope = this + Job())
    advanceUntilIdle()

    advanceTimeBy(150)
    advanceUntilIdle()

    assertEquals(-1, engine.matchState.value.pullCount) // GUEST pulls move the count negative
}

@Test
fun `the ramp shortens after either side's pull, not just the computer's`() = runTest {
    val ramp = ComputerOpponentRamp(baselineMs = 2500, floorMs = 700, factor = 0.9)
    val computer = ComputerOpponentTransport(scope = this + Job(), ramp = ramp)
    val engine = GameEngine(computer, isHost = true, scope = this + Job())
    advanceUntilIdle()

    val before = computer.currentRampIntervalMsForTest()
    engine.submitCorrectAnswer() // the HOST's own pull
    advanceUntilIdle()

    assertTrue(computer.currentRampIntervalMsForTest() < before)
}

@Test
fun `resetRamp returns the interval to baseline`() = runTest {
    val ramp = ComputerOpponentRamp(baselineMs = 2500, floorMs = 700, factor = 0.9)
    val computer = ComputerOpponentTransport(scope = this + Job(), ramp = ramp)
    val engine = GameEngine(computer, isHost = true, scope = this + Job())
    advanceUntilIdle()
    engine.submitCorrectAnswer()
    advanceUntilIdle()

    computer.resetRamp()
    assertEquals(2500L, computer.currentRampIntervalMsForTest())
}

@Test
fun `keeps running harmlessly after the match is already won`() = runTest {
    val ramp = ComputerOpponentRamp(baselineMs = 50, floorMs = 10, factor = 0.9)
    val computer = ComputerOpponentTransport(scope = this + Job(), ramp = ramp)
    val engine = GameEngine(computer, isHost = true, scope = this + Job())
    advanceUntilIdle()
    repeat(10) { engine.submitCorrectAnswer() }
    advanceUntilIdle()
    assertNotNull(engine.matchState.value.winner)

    advanceTimeBy(500) // several more of the computer's ramped-up ticks fire into a finished match
    advanceUntilIdle()

    assertNotNull(engine.matchState.value.winner) // still a single, unchanged winner -- no crash
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.ComputerOpponentTransportTest"`
Expected: FAIL — `ComputerOpponentTransport` unresolved.

- [ ] **Step 3: Implement `ComputerOpponentTransport`**

`init` pushes `GameMessage.RosterPick(Side.GUEST, Animal.entries.random(random)).encode()` then `GameMessage.ReadyToStart(Side.GUEST).encode()` into an internal `Channel<ByteArray>(Channel.UNLIMITED)`, then launches a repeating loop on `scope`: `delay(ramp.currentIntervalMs)`, then send `GameMessage.CorrectAnswer(Side.GUEST).encode()`, forever. `send(bytes)` decodes the bytes; if the result is a `GameMessage.MatchStateUpdate`, call `ramp.onPull()`. `incomingMessages()` exposes the channel via `receiveAsFlow()`. `connectionStatus()` is a `MutableStateFlow(ConnectionStatus.CONNECTED)` that never changes. `resetRamp()` calls `ramp.reset()` and restarts the delay loop (cancel the running loop job, relaunch it) so the very next tick waits the freshly-reset interval rather than whatever was already in flight. `startHosting`/`startDiscovery`/`acceptConnection`/`rejectConnection` are no-ops (never called on this path); `disconnect()` cancels the loop job.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.ComputerOpponentTransportTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/net/ComputerOpponentTransport.kt app/src/test/java/com/mathtugofwar/app/net/ComputerOpponentTransportTest.kt
git commit -m "Add ComputerOpponentTransport simulating a guest opponent over ConnectionTransport"
```

---

### Task 3: LobbyScreen's "Play vs Computer" entry point

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt`

**Interfaces:**
- `LobbyScreen` gains one new parameter: `onPlayComputer: () -> Unit = {}`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun `Play vs Computer is visible and invokes its callback directly`() {
    var tapped = false
    composeRule.setContent {
        LobbyScreen(transport = FakeConnectionTransport(), onConnected = {}, onPlayComputer = { tapped = true })
    }
    composeRule.onNodeWithText("Play vs Computer").performClick()
    assertTrue(tapped)
}

@Test
fun `Play vs Computer never triggers a permission request`() {
    var permissionsRequested = false
    composeRule.setContent {
        LobbyScreen(
            transport = FakeConnectionTransport(),
            onConnected = {},
            requestPermissions = { permissionsRequested = true },
            onPlayComputer = {},
        )
    }
    composeRule.onNodeWithText("Play vs Computer").performClick()
    assertFalse(permissionsRequested)
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.LobbyScreenTest"`
Expected: FAIL — no "Play vs Computer" node exists yet, and the new parameter is unresolved.

- [ ] **Step 3: Add the button**

Add `onPlayComputer: () -> Unit = {}` to `LobbyScreen`'s signature. Render a third `Button(onClick = onPlayComputer) { Text("Play vs Computer") }` alongside "Host Game"/"Join Game", calling `onPlayComputer` directly — it must not call `startWithPermissions`, `requestPermissions`, or anything on `transport`. (Use a plain `Button` here, not a themed one — matching this button's final look is the UI-polish plan's job, not this one's.)

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.LobbyScreenTest"`
Expected: PASS, including every pre-existing `LobbyScreenTest` case.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt
git commit -m "Add a Play vs Computer entry point to LobbyScreen"
```

---

### Task 4: Wire solo mode into Navigation

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/Navigation.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/NavigationTest.kt`

**Interfaces:**
- Consumes: `ComputerOpponentTransport` (Task 2), `LobbyScreen`'s `onPlayComputer` (Task 3).
- No change to `MathTugOfWarApp`'s own signature.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `Play vs Computer skips pairing and reaches the game screen`() {
    composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

    composeRule.onNodeWithText("Play vs Computer").performClick()
    composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
    composeRule.onNodeWithText("Confirm").performClick()
    composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
    composeRule.onNodeWithText("Confirm").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("equation-text").assertExists()
    composeRule.onNode(hasText("Waiting for", substring = true)).assertDoesNotExist()
}

@Test
fun `Play vs Computer never touches the real transport or requestPermissions`() {
    var permissionsRequested = false
    val realTransport = FakeConnectionTransport()
    composeRule.setContent {
        MathTugOfWarApp(
            transport = realTransport,
            requestPermissions = { _ -> permissionsRequested = true },
        )
    }
    composeRule.onNodeWithText("Play vs Computer").performClick()
    composeRule.waitForIdle()

    assertFalse(permissionsRequested)
    assertEquals(ConnectionStatus.DISCONNECTED, runBlocking { realTransport.connectionStatus().first() })
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.NavigationTest"`
Expected: FAIL — "Play vs Computer" doesn't exist in the composed app yet.

- [ ] **Step 3: Make the transport swappable and wire the new entry point**

In `MathTugOfWarApp`, replace direct uses of the `transport` parameter inside the composable body with a `var activeTransport by remember { mutableStateOf(transport) }`, and re-key `router`/`disconnectWatcher` on `activeTransport` instead of `transport` (every other existing reference to `transport` inside the function body, e.g. in `backToLobby()`, becomes `activeTransport`). In the `Screen.Lobby ->` branch, pass `transport = activeTransport` to `LobbyScreen` and add:

```kotlin
onPlayComputer = {
    activeTransport = ComputerOpponentTransport(scope = appScope)
    mySide = Side.HOST
    screen = Screen.RosterPick
},
```

- [ ] **Step 4: Reset the ramp at the start of every match**

In `startMatch(myAnimal, myTier)`, add one line before constructing the new `ActiveMatch`: `(activeTransport as? ComputerOpponentTransport)?.resetRamp()`. This covers the very first match and every Rematch, since both call `startMatch`.

- [ ] **Step 5: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.NavigationTest"`
Expected: PASS, including every pre-existing `NavigationTest` case.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/Navigation.kt app/src/test/java/com/mathtugofwar/app/NavigationTest.kt
git commit -m "Wire Play vs Computer into Navigation: swappable transport, ramp resets per match"
```

---

### Task 5: Final regression pass and manual playtest

**Files:** none (verification-only).

- [ ] **Step 1: Run the full unit test suite**

Run: `./gradlew :app:testDebugUnitTest`
Expected: PASS — every test from Tasks 1–4 plus the pre-existing suite.

- [ ] **Step 2: Build the debug APK**

Run: `./gradlew :app:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Manually playtest solo mode on a device/emulator**

Install the APK, tap "Play vs Computer," and play a full match. Confirm: (a) no permission prompt ever appears; (b) the match starts immediately after picking your tier, with no visible waiting screen; (c) the computer's pulls feel forgiving early and noticeably tighter by the time either side nears the win threshold; (d) "Play Again" after a result restarts at the easy feel again, not continuing from the previous match's hard pace. If the pace feels wrong, retune `ComputerOpponentRamp`'s default constants (Task 1) rather than changing its shape.

- [ ] **Step 4: Fix forward if any check fails**

If any check in Step 3 fails, fix it in the task that owns the affected file and re-run from Step 1.
