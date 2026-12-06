# Math Tug-of-War Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the Android app described in the design doc — two phones pair locally via Nearby Connections, each team picks one critter from a 7-animal roster and a difficulty tier, then play a math tug-of-war where correct answers pull a shared rope.

**Architecture:** Pure-Kotlin domain logic (difficulty tiers, equation generation, match/pull state, critter geometry) sits below a thin networking layer (`ConnectionTransport` interface, backed by a `FakeConnectionTransport` for tests and a real `NearbyConnectionsTransport` for the device). A single host-authoritative `GameEngine` consumes transport messages and local events to produce the one `MatchState` both phones render; the guest device never computes match state itself, only displays what the host broadcasts. Jetpack Compose screens sit on top, each backed by its own small, independently testable state holder.

**Tech Stack:** Kotlin, Jetpack Compose (Material3) for UI and `Canvas` for critter art, kotlinx.serialization for the wire protocol, Google Play Services Nearby Connections for transport, JUnit + Robolectric + `androidx.compose.ui.test` for tests (no physical device required except for the one task that wraps the real Nearby Connections API, which is verified manually). minSdk 26, targetSdk 35.

**Spec:** `docs/superpowers/specs/2026-12-05-math-tug-of-war-design.md`

## Global Constraints

- Android only, native app (no backend/server, no login/accounts, no internet dependency) — spec Constraints.
- Connectivity exclusively via Google Play Services Nearby Connections API — spec Approaches/Decided.
- Never auto-connect: an incoming connection always requires a one-tap confirmation showing the discovered device's name — spec Decided (Pairing safety).
- The Nearby Connections link stays alive across consecutive games in one sitting; "Play Again"/"Rematch" reuse it, only a fresh session re-discovers — spec Decided (Connection lifetime).
- Each player picks their own difficulty tier independently; there is no single shared/host-chosen difficulty — spec Decided (Difficulty tiers).
- Four difficulty tiers, exact definitions: 🌱 Sprout (add/subtract within 10, non-negative results), 🌿 Sapling (add/subtract within 100, non-negative results), 🌳 Timber (× tables 1–12 and matching no-remainder ÷), 🌲 Forest (mixed operations, bigger numbers, two-step problems) — spec Decided.
- Each team is built from exactly one animal picked from the shared roster of seven: fox, bunny, bear, raccoon, chipmunk, koala, penguin; duplicate picks by both teams are allowed — spec Decided (Team roster).
- A critter's body keeps its species' natural coloring; the only team-specific color is the neckerchief (triangle + wooden toggle ring) — spec Decided (Team identity).
- Win threshold: first team to 10 correct answers (pulls) wins the round — this plan's concrete choice for the spec's open "win condition specifics."
- Tie-breaking: the host device is authoritative; it processes correct-answer events off one sequential queue, so near-simultaneous events from both sides always resolve to exactly one winner — this plan's concrete choice for the spec's open "tie-breaking."
- Losing never shows sad imagery, confetti, or harsh language; winner gets full celebration (confetti, trophy, star-eyes, bounce), loser gets a neutral "Good game" tone with a Rematch button — spec Decided (Win/loss screens).
- Exact win banner: `"🎉 Team {name} Wins! 🎉"` / subtext `"{Species} squad pulled it all the way across!"`. Exact loss banner: `"Good game! So close, Team {name}"` / subtext `"{Species} squad put up a real fight — rematch?"` — this plan's concrete choice for the spec's open "banner copy," taken verbatim from the approved mockups.
- Equation input is a numeric keypad (digits, backspace, submit), not multiple choice — this plan's concrete choice for the spec's open "equation input," matching every mockup shown.

## Review Focus

- A Sapling/Sprout subtraction equation must never produce a negative answer — kids expect `small − big` to simply not be asked.
- A Timber/Forest division equation must never have a remainder or a zero divisor — "72 ÷ 9" must always divide evenly.
- Both sides reaching the win threshold in the same tick must resolve to exactly one winner, never a crash, a draw, or two winners.
- A dropped connection mid-match must surface a recoverable dialog (reconnect/quit), never crash the app or leave it frozen on a stale screen.
- Starting a Rematch or Choose-New-Team after a result must not trigger re-pairing/re-discovery — the existing transport connection is reused.

---

## File Structure

```
app/src/main/java/com/mathtugofwar/app/
  domain/
    Difficulty.kt              # DifficultyTier enum + per-tier bounds
    Equation.kt                # Equation data class, Operator enum
    EquationGenerator.kt       # next(tier, history): Equation
    MatchState.kt              # MatchState, Side, applyCorrectAnswer()
    Animal.kt                  # Animal enum (roster of 7)
    CritterShape.kt            # pure geometry: critterShapeFor(animal, teamColor)
  net/
    GameMessage.kt             # sealed GameMessage, kotlinx.serialization
    ConnectionTransport.kt     # interface + ConnectionStatus enum
    NearbyConnectionsTransport.kt  # real Play Services implementation
    GameEngine.kt              # host-authoritative match engine
    ConnectionLifecycle.kt     # IncomingConnectionGate, ConnectionUiState
  ui/
    critter/CritterCanvas.kt   # Composable drawing a CritterShape
    input/AnswerInputBuffer.kt # pure keypad buffer logic
    lobby/LobbyScreen.kt
    roster/RosterPickScreen.kt
    difficulty/DifficultyPickScreen.kt
    game/GameScreen.kt
    result/ResultScreen.kt
  sound/
    SoundEffects.kt            # interface
    AndroidSoundEffects.kt     # ToneGenerator/Vibrator implementation
  Navigation.kt
  MainActivity.kt

app/src/test/java/com/mathtugofwar/app/
  (mirrors the above package-by-package; FakeConnectionTransport lives in
  net/ alongside its test since it's a shared test double used by multiple
  task tests)
```

---

### Task 1: Project scaffolding + difficulty tiers

**Files:**
- Create: `app/build.gradle.kts`, `settings.gradle.kts`, `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/mathtugofwar/app/domain/Difficulty.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/domain/DifficultyTest.kt`

**Interfaces:**
- Produces: `enum class DifficultyTier { SPROUT, SAPLING, TIMBER, FOREST }` with properties `emoji: String`, `displayName: String`, `ageHint: String`.

- [ ] **Step 1: Scaffold the Gradle Android project**

New application module, package `com.mathtugofwar.app`, `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`. Add dependencies: Jetpack Compose (Material3) BOM, kotlinx.serialization-json, play-services-nearby, JUnit, Robolectric, `androidx.compose.ui:ui-test-junit4`. Verify the module builds with `./gradlew :app:assembleDebug` (a stub empty `MainActivity.kt` with a blank `Surface` is enough to compile).

- [ ] **Step 2: Write the failing test for `DifficultyTier`**

```kotlin
@Test
fun `four tiers exist with correct emoji and name`() {
    assertEquals("🌱", DifficultyTier.SPROUT.emoji)
    assertEquals("Sprout", DifficultyTier.SPROUT.displayName)
    assertEquals("🌿", DifficultyTier.SAPLING.emoji)
    assertEquals("🌳", DifficultyTier.TIMBER.emoji)
    assertEquals("🌲", DifficultyTier.FOREST.emoji)
    assertEquals(4, DifficultyTier.entries.size)
}
```

- [ ] **Step 3: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "*.DifficultyTest"`
Expected: FAIL — `DifficultyTier` unresolved.

- [ ] **Step 4: Implement `DifficultyTier` in `domain/Difficulty.kt`**

Enum with the four values above, each carrying `emoji`, `displayName`, and `ageHint` (free text, e.g. "Ages 5–6" for Sprout) as constructor properties.

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "*.DifficultyTest"`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add app/build.gradle.kts settings.gradle.kts app/src/main/AndroidManifest.xml app/src/main/java/com/mathtugofwar/app/domain/Difficulty.kt app/src/test/java/com/mathtugofwar/app/domain/DifficultyTest.kt app/src/main/java/com/mathtugofwar/app/MainActivity.kt
git commit -m "Scaffold Android project and add DifficultyTier"
```

---

### Task 2: Equation and EquationGenerator

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/domain/Equation.kt`
- Create: `app/src/main/java/com/mathtugofwar/app/domain/EquationGenerator.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/domain/EquationGeneratorTest.kt`

**Interfaces:**
- Consumes: `DifficultyTier` (Task 1).
- Produces: `enum class Operator { ADD, SUBTRACT, MULTIPLY, DIVIDE }`; `data class Equation(val operand1: Int, val operator1: Operator, val operand2: Int, val operator2: Operator? = null, val operand3: Int? = null, val answer: Int)`; `class EquationGenerator { fun next(tier: DifficultyTier, recentHistory: List<Equation> = emptyList()): Equation }`.

- [ ] **Step 1: Write failing tests pinning the exact invariants per tier**

```kotlin
@Test
fun `sprout equations use add or subtract within 10 with non-negative answers`() {
    val gen = EquationGenerator()
    repeat(500) {
        val eq = gen.next(DifficultyTier.SPROUT)
        assertTrue(eq.operand1 in 0..10 && eq.operand2 in 0..10)
        assertTrue(eq.operator1 == Operator.ADD || eq.operator1 == Operator.SUBTRACT)
        assertTrue(eq.answer in 0..10)
        assertNull(eq.operator2)
    }
}

@Test
fun `sapling subtraction never goes negative and sums stay within 100`() {
    val gen = EquationGenerator()
    repeat(500) {
        val eq = gen.next(DifficultyTier.SAPLING)
        assertTrue(eq.answer in 0..100)
    }
}

@Test
fun `timber division always divides evenly with divisor 1 to 12`() {
    val gen = EquationGenerator()
    repeat(500) {
        val eq = gen.next(DifficultyTier.TIMBER)
        if (eq.operator1 == Operator.DIVIDE) {
            assertTrue(eq.operand2 in 1..12)
            assertEquals(eq.operand1, eq.answer * eq.operand2)
        }
        if (eq.operator1 == Operator.MULTIPLY) {
            assertTrue(eq.operand1 in 1..12 && eq.operand2 in 1..12)
        }
    }
}

@Test
fun `forest equations never go negative, divisions are exact, two-step results are exact integers`() {
    val gen = EquationGenerator()
    repeat(500) {
        val eq = gen.next(DifficultyTier.FOREST)
        assertTrue(eq.answer >= 0)
        if (eq.operator1 == Operator.DIVIDE) {
            assertTrue(eq.operand2 != 0)
            assertEquals(eq.operand1, eq.answer * eq.operand2)
        }
        if (eq.operator2 != null) {
            assertNotNull(eq.operand3)
        }
    }
}

@Test
fun `generator avoids repeating the immediately preceding equation`() {
    val gen = EquationGenerator()
    val first = gen.next(DifficultyTier.SPROUT)
    val second = gen.next(DifficultyTier.SPROUT, recentHistory = listOf(first))
    assertNotEquals(first, second)
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.EquationGeneratorTest"`
Expected: FAIL — `Equation`/`EquationGenerator` unresolved.

- [ ] **Step 3: Implement `Equation`, `Operator`, and `EquationGenerator`**

Per-tier generation rules: Sprout — operand1 random 0..10; for SUBTRACT, operand2 random 0..operand1 (never negative); for ADD, operand2 random 0..(10 - operand1). Sapling — same shape, operand range 0..100. Timber — MULTIPLY: operand1, operand2 each random 1..12; DIVIDE: pick divisor 1..12 and quotient 1..12, set operand1 = divisor × quotient so it divides evenly. Forest — pick one of the four operators with Sapling/Timber-sized ranges per operator, then with ~50% probability add a second operator (`ADD`/`SUBTRACT` only) and `operand3` (1..20), re-rolling if any intermediate or final value would be negative. If `recentHistory` is non-empty and the newly generated `Equation` equals its last element, regenerate once more.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.EquationGeneratorTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/domain/Equation.kt app/src/main/java/com/mathtugofwar/app/domain/EquationGenerator.kt app/src/test/java/com/mathtugofwar/app/domain/EquationGeneratorTest.kt
git commit -m "Add Equation model and per-tier EquationGenerator"
```

---

### Task 3: MatchState (pull/win logic)

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/domain/MatchState.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/domain/MatchStateTest.kt`

**Interfaces:**
- Produces: `enum class Side { HOST, GUEST }`; `const val WIN_THRESHOLD = 10`; `data class MatchState(val pullCount: Int = 0, val winner: Side? = null)`; `fun MatchState.applyCorrectAnswer(side: Side): MatchState`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `correct answer moves pull count toward the scoring side`() {
    val state = MatchState().applyCorrectAnswer(Side.HOST)
    assertEquals(1, state.pullCount)
    val state2 = state.applyCorrectAnswer(Side.GUEST)
    assertEquals(0, state2.pullCount)
}

@Test
fun `host wins at positive threshold, guest wins at negative threshold`() {
    var state = MatchState()
    repeat(WIN_THRESHOLD) { state = state.applyCorrectAnswer(Side.HOST) }
    assertEquals(Side.HOST, state.winner)
    assertEquals(WIN_THRESHOLD, state.pullCount)
}

@Test
fun `once a winner is set, further correct answers are ignored`() {
    var state = MatchState()
    repeat(WIN_THRESHOLD) { state = state.applyCorrectAnswer(Side.HOST) }
    val after = state.applyCorrectAnswer(Side.GUEST)
    assertEquals(state, after)
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.MatchStateTest"`
Expected: FAIL — unresolved references.

- [ ] **Step 3: Implement `Side`, `MatchState`, and `applyCorrectAnswer`**

`applyCorrectAnswer` is a no-op (returns `this`) once `winner != null`; otherwise it moves `pullCount` by +1 for `HOST` / −1 for `GUEST`, clamped to `[-WIN_THRESHOLD, WIN_THRESHOLD]`, and sets `winner` when the magnitude hits `WIN_THRESHOLD`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.MatchStateTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/domain/MatchState.kt app/src/test/java/com/mathtugofwar/app/domain/MatchStateTest.kt
git commit -m "Add MatchState pull/win logic with 10-point threshold"
```

---

### Task 4: Animal roster and CritterShape geometry

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/domain/Animal.kt`
- Create: `app/src/main/java/com/mathtugofwar/app/domain/CritterShape.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/domain/CritterShapeTest.kt`

**Interfaces:**
- Produces: `enum class Animal { FOX, BUNNY, BEAR, RACCOON, CHIPMUNK, KOALA, PENGUIN }`; `data class CritterShape(val bodyColor: Color, val earShape: EarShape, val tailShape: TailShape?, val neckerchiefColor: Color, val features: List<FeatureSpec>)`; `fun critterShapeFor(animal: Animal, teamColor: Color): CritterShape`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `all seven animals produce a shape`() {
    Animal.entries.forEach { animal ->
        val shape = critterShapeFor(animal, teamColor = Color.Red)
        assertNotNull(shape)
    }
}

@Test
fun `team color only ever changes the neckerchief, never the body`() {
    Animal.entries.forEach { animal ->
        val greenTeam = critterShapeFor(animal, teamColor = Color(0xFF3E7D44))
        val amberTeam = critterShapeFor(animal, teamColor = Color(0xFFD99A2B))
        assertEquals(greenTeam.bodyColor, amberTeam.bodyColor)
        assertEquals(Color(0xFF3E7D44), greenTeam.neckerchiefColor)
        assertEquals(Color(0xFFD99A2B), amberTeam.neckerchiefColor)
    }
}

@Test
fun `fox body color is fixed regardless of team color`() {
    val shape = critterShapeFor(Animal.FOX, teamColor = Color.Blue)
    assertEquals(Color(0xFFE8702B), shape.bodyColor)
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.CritterShapeTest"`
Expected: FAIL — unresolved references.

- [ ] **Step 3: Implement `Animal`, `EarShape`, `TailShape`, `FeatureSpec`, `CritterShape`, and `critterShapeFor`**

`critterShapeFor` is a `when (animal)` mapping each species to one fixed `bodyColor` constant (never affected by `teamColor`, which is only ever assigned to `neckerchiefColor`) plus its ear shape, optional tail, and extra features. Use these exact body colors, taken from the approved mockups:

| Animal | bodyColor | earShape | notable feature |
|---|---|---|---|
| FOX | `0xFFE8702B` | pointy, black tips | white muzzle patch |
| BUNNY | `0xFFC9A876` | long floppy, pink inner | buck teeth |
| BEAR | `0xFF8A5A3C` | round | round tan muzzle patch |
| RACCOON | `0xFF8A8678` | small round | dark eye mask, ringed tail |
| CHIPMUNK | `0xFFCF9A5C` | small round | two back stripes, puffed cheeks |
| KOALA | `0xFF9A9A9A` | large round, fluffy | big dark nose |
| PENGUIN | `0xFF2A2A2A` | none | white belly patch, orange beak |

- [ ] **Step 4: Add a body-color test per animal**

Extend `CritterShapeTest` with one assertion per row of the table above (the FOX case is already written; add the other six the same way) so every species' color is pinned, not left to the implementer's taste.

- [ ] **Step 5: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.CritterShapeTest"`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/domain/Animal.kt app/src/main/java/com/mathtugofwar/app/domain/CritterShape.kt app/src/test/java/com/mathtugofwar/app/domain/CritterShapeTest.kt
git commit -m "Add 7-animal roster and team-color-safe CritterShape geometry"
```

---

### Task 5: GameMessage wire protocol

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/net/GameMessage.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/net/GameMessageTest.kt`

**Interfaces:**
- Consumes: `Side` (Task 3), `Animal` (Task 4), `DifficultyTier` (Task 1).
- Produces: `@Serializable sealed interface GameMessage` with variants `RosterPick(side: Side, animal: Animal)`, `DifficultyPick(side: Side, tier: DifficultyTier)`, `ReadyToStart(side: Side)`, `CorrectAnswer(side: Side)`, `MatchStateUpdate(pullCount: Int, winner: Side?)`, `RematchRequest`, `NewTeamRequest`; `fun GameMessage.encode(): ByteArray`; `fun decodeGameMessage(bytes: ByteArray): GameMessage`.

- [ ] **Step 1: Write the failing round-trip tests**

```kotlin
@Test
fun `every message variant survives an encode-decode round trip`() {
    val messages = listOf(
        GameMessage.RosterPick(Side.HOST, Animal.FOX),
        GameMessage.DifficultyPick(Side.GUEST, DifficultyTier.TIMBER),
        GameMessage.ReadyToStart(Side.HOST),
        GameMessage.CorrectAnswer(Side.GUEST),
        GameMessage.MatchStateUpdate(pullCount = 4, winner = null),
        GameMessage.MatchStateUpdate(pullCount = 10, winner = Side.HOST),
        GameMessage.RematchRequest,
        GameMessage.NewTeamRequest,
    )
    messages.forEach { original ->
        assertEquals(original, decodeGameMessage(original.encode()))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "*.GameMessageTest"`
Expected: FAIL — unresolved references.

- [ ] **Step 3: Implement `GameMessage` and its kotlinx.serialization codec**

Use `kotlinx.serialization.json.Json` with a polymorphic sealed-interface setup; `encode()` serializes to a JSON string then `.toByteArray()`, `decodeGameMessage` reverses it.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "*.GameMessageTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/net/GameMessage.kt app/src/test/java/com/mathtugofwar/app/net/GameMessageTest.kt
git commit -m "Add GameMessage protocol with kotlinx.serialization codec"
```

---

### Task 6: ConnectionTransport interface and FakeConnectionTransport

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/net/ConnectionTransport.kt`
- Create: `app/src/test/java/com/mathtugofwar/app/net/FakeConnectionTransport.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/net/FakeConnectionTransportTest.kt`

**Interfaces:**
- Produces: `enum class ConnectionStatus { CONNECTING, CONNECTED, DISCONNECTED }`; `interface ConnectionTransport { fun startHosting(onIncomingRequest: (endpointId: String, endpointName: String) -> Unit); fun startDiscovery(onDeviceFound: (endpointId: String, endpointName: String) -> Unit); fun acceptConnection(endpointId: String); fun rejectConnection(endpointId: String); fun send(bytes: ByteArray); fun incomingMessages(): Flow<ByteArray>; fun connectionStatus(): Flow<ConnectionStatus>; fun disconnect() }`; `class FakeConnectionTransport` with a `fun linkTo(other: FakeConnectionTransport)` test helper that wires two fakes' `send` to each other's `incomingMessages` and flips both to `CONNECTED` once both sides have called `acceptConnection`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun `linked fakes deliver sent bytes to each other and report connected`() = runTest {
    val host = FakeConnectionTransport()
    val guest = FakeConnectionTransport()
    host.linkTo(guest)

    var incomingAtGuest: String? = null
    guest.startHosting { _, _ -> }
    host.startDiscovery { endpointId, _ -> host.acceptConnection(endpointId) }
    guest.acceptConnection("host-endpoint")

    assertEquals(ConnectionStatus.CONNECTED, host.connectionStatus().first { it == ConnectionStatus.CONNECTED })

    val collected = mutableListOf<ByteArray>()
    val job = launch { guest.incomingMessages().collect { collected += it } }
    host.send("hello".toByteArray())
    advanceUntilIdle()
    assertEquals("hello", String(collected.single()))
    job.cancel()
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "*.FakeConnectionTransportTest"`
Expected: FAIL — unresolved references.

- [ ] **Step 3: Implement `ConnectionTransport`, `ConnectionStatus`, and `FakeConnectionTransport`**

`FakeConnectionTransport` holds a `MutableSharedFlow<ByteArray>` for incoming messages and a `MutableStateFlow<ConnectionStatus>`; `linkTo` stores a reference to the peer so `send` can push bytes directly into the peer's incoming flow.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "*.FakeConnectionTransportTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/net/ConnectionTransport.kt app/src/test/java/com/mathtugofwar/app/net/FakeConnectionTransport.kt app/src/test/java/com/mathtugofwar/app/net/FakeConnectionTransportTest.kt
git commit -m "Add ConnectionTransport interface and FakeConnectionTransport test double"
```

---

### Task 7: GameEngine (host-authoritative match engine)

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/net/GameEngine.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/net/GameEngineTest.kt`

**Interfaces:**
- Consumes: `ConnectionTransport`, `GameMessage` (Task 5/6), `MatchState`/`applyCorrectAnswer` (Task 3).
- Produces: `class GameEngine(private val transport: ConnectionTransport, private val isHost: Boolean) { val matchState: StateFlow<MatchState>; fun submitCorrectAnswer() }`.

- [ ] **Step 1: Write the failing tie-break test and a basic sync test**

```kotlin
@Test
fun `host and guest converge on the same winner even when both near the threshold together`() = runTest {
    val hostTransport = FakeConnectionTransport()
    val guestTransport = FakeConnectionTransport()
    hostTransport.linkTo(guestTransport)
    hostTransport.startHosting { _, _ -> }
    guestTransport.startDiscovery { id, _ -> guestTransport.acceptConnection(id) }
    hostTransport.acceptConnection("guest-endpoint")

    val hostEngine = GameEngine(hostTransport, isHost = true)
    val guestEngine = GameEngine(guestTransport, isHost = false)

    repeat(9) { hostEngine.submitCorrectAnswer() }
    repeat(9) { guestEngine.submitCorrectAnswer() }
    hostEngine.submitCorrectAnswer()
    guestEngine.submitCorrectAnswer()
    advanceUntilIdle()

    val hostFinal = hostEngine.matchState.value
    val guestFinal = guestEngine.matchState.value
    assertNotNull(hostFinal.winner)
    assertEquals(hostFinal, guestFinal)
}

@Test
fun `further correct answers after a winner do not change the state`() = runTest {
    val hostTransport = FakeConnectionTransport()
    val guestTransport = FakeConnectionTransport()
    hostTransport.linkTo(guestTransport)
    hostTransport.startHosting { _, _ -> }
    guestTransport.acceptConnection("x")
    hostTransport.acceptConnection("y")
    val hostEngine = GameEngine(hostTransport, isHost = true)

    repeat(10) { hostEngine.submitCorrectAnswer() }
    advanceUntilIdle()
    val afterWin = hostEngine.matchState.value
    hostEngine.submitCorrectAnswer()
    advanceUntilIdle()
    assertEquals(afterWin, hostEngine.matchState.value)
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.GameEngineTest"`
Expected: FAIL — unresolved references.

- [ ] **Step 3: Implement `GameEngine`**

On the host: `submitCorrectAnswer()` and every received `CorrectAnswer` message are both pushed onto one `Channel<Side>` that a single coroutine drains sequentially, calling `applyCorrectAnswer` and updating a `MutableStateFlow<MatchState>`, then sending a `MatchStateUpdate` over the transport after each change. On the guest: `submitCorrectAnswer()` sends a `CorrectAnswer(side = GUEST)` message over the transport instead of touching local state; the guest's `matchState` flow simply reflects the latest received `MatchStateUpdate`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.GameEngineTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/net/GameEngine.kt app/src/test/java/com/mathtugofwar/app/net/GameEngineTest.kt
git commit -m "Add host-authoritative GameEngine with deterministic tie-break"
```

---

### Task 8: Connection lifecycle UI state (pairing confirmation + disconnect handling)

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/net/ConnectionLifecycle.kt`
- Modify: `app/src/test/java/com/mathtugofwar/app/net/FakeConnectionTransport.kt` (store the callbacks passed to `startHosting`/`startDiscovery`; add `simulateIncomingRequestForTest(endpointId: String, endpointName: String)` and `simulateDisconnectForTest()` test helpers that invoke them / flip `connectionStatus()` to `DISCONNECTED`)
- Test: `app/src/test/java/com/mathtugofwar/app/net/ConnectionLifecycleTest.kt`

**Interfaces:**
- Consumes: `ConnectionTransport`, `ConnectionStatus` (Task 6).
- Produces: `sealed class IncomingConnectionState { object Idle; data class Pending(val endpointId: String, val endpointName: String) }`; `class IncomingConnectionGate(private val transport: ConnectionTransport) { val state: StateFlow<IncomingConnectionState>; fun accept(); fun reject() }`; `sealed class ConnectionUiState { object Connected; object Disconnected; object Reconnecting }`; `class DisconnectWatcher(private val transport: ConnectionTransport) { val state: StateFlow<ConnectionUiState>; fun retryConnection() }`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `incoming request moves gate to pending, accept clears it and accepts on transport`() {
    val transport = FakeConnectionTransport()
    val gate = IncomingConnectionGate(transport) // registers itself via transport.startHosting internally
    transport.simulateIncomingRequestForTest("abc", "Alex's Phone")
    assertEquals(IncomingConnectionState.Pending("abc", "Alex's Phone"), gate.state.value)
    gate.accept()
    assertEquals(IncomingConnectionState.Idle, gate.state.value)
}

@Test
fun `transport disconnection surfaces Disconnected, retry moves to Reconnecting`() {
    val transport = FakeConnectionTransport()
    val watcher = DisconnectWatcher(transport)
    transport.simulateDisconnectForTest()
    assertEquals(ConnectionUiState.Disconnected, watcher.state.value)
    watcher.retryConnection()
    assertEquals(ConnectionUiState.Reconnecting, watcher.state.value)
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.ConnectionLifecycleTest"`
Expected: FAIL — unresolved references (including the two `*ForTest` helpers on `FakeConnectionTransport`, which this step adds).

- [ ] **Step 3: Add the two `*ForTest` helpers to `FakeConnectionTransport`, then implement `IncomingConnectionGate` and `DisconnectWatcher`**

In `FakeConnectionTransport`: store the lambda passed to `startHosting` in a field; `simulateIncomingRequestForTest(endpointId, endpointName)` invokes that stored lambda with those arguments; `simulateDisconnectForTest()` sets its `connectionStatus` flow to `DISCONNECTED`. Then: `IncomingConnectionGate` registers itself as the `onIncomingRequest` callback via `transport.startHosting(...)` in its constructor/init, sets `Pending` on a call, and calls `transport.acceptConnection`/`rejectConnection` plus resets to `Idle` on `accept()`/`reject()`. `DisconnectWatcher` subscribes to `transport.connectionStatus()` and maps `DISCONNECTED` to `ConnectionUiState.Disconnected`; `retryConnection()` sets `Reconnecting` and calls a reconnect hook on the transport.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.ConnectionLifecycleTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/net/ConnectionLifecycle.kt app/src/test/java/com/mathtugofwar/app/net/FakeConnectionTransport.kt app/src/test/java/com/mathtugofwar/app/net/ConnectionLifecycleTest.kt
git commit -m "Add pairing confirmation gate and disconnect watcher"
```

---

### Task 9: AnswerInputBuffer (keypad logic)

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/input/AnswerInputBuffer.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/input/AnswerInputBufferTest.kt`

**Interfaces:**
- Produces: `class AnswerInputBuffer { val text: StateFlow<String>; fun digit(d: Int); fun backspace(); fun clear(); fun currentValue(): Int? }`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `digits accumulate, backspace removes last, clear empties`() {
    val buffer = AnswerInputBuffer()
    buffer.digit(1); buffer.digit(2)
    assertEquals("12", buffer.text.value)
    assertEquals(12, buffer.currentValue())
    buffer.backspace()
    assertEquals("1", buffer.text.value)
    buffer.clear()
    assertEquals("", buffer.text.value)
    assertNull(buffer.currentValue())
}

@Test
fun `buffer caps at a reasonable max length so huge inputs cannot overflow`() {
    val buffer = AnswerInputBuffer()
    repeat(10) { buffer.digit(9) }
    assertTrue(buffer.text.value.length <= 5)
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.AnswerInputBufferTest"`
Expected: FAIL — unresolved reference.

- [ ] **Step 3: Implement `AnswerInputBuffer`**

Backed by a `MutableStateFlow<String>`; `digit` appends only while `text.value.length < 5`; `currentValue()` returns `text.value.toIntOrNull()`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.AnswerInputBufferTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/input/AnswerInputBuffer.kt app/src/test/java/com/mathtugofwar/app/ui/input/AnswerInputBufferTest.kt
git commit -m "Add AnswerInputBuffer for the numeric keypad"
```

---

### Task 10: NearbyConnectionsTransport (real device wiring)

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/net/NearbyConnectionsTransport.kt`
- Modify: `app/src/main/AndroidManifest.xml:1` (add `BLUETOOTH_ADVERTISE`, `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN`, `ACCESS_FINE_LOCATION`, `NEARBY_WIFI_DEVICES` permissions required by Nearby Connections)

**Interfaces:**
- Consumes: `ConnectionTransport` interface (Task 6).
- Produces: `class NearbyConnectionsTransport(context: Context, serviceId: String) : ConnectionTransport`.

- [ ] **Step 1: Add required permissions to the manifest**

Add the five permissions above with a comment noting they are required by `play-services-nearby`, not collected/used otherwise (relevant for the Play Console data-safety form noted in the spec's Distribution decision).

- [ ] **Step 2: Implement `NearbyConnectionsTransport`**

Wrap `com.google.android.gms.nearby.Nearby.getConnectionsClient(context)`: `startHosting` calls `startAdvertising` with a `ConnectionLifecycleCallback` whose `onConnectionInitiated` invokes the `onIncomingRequest` lambda; `startDiscovery` calls `startDiscovery` with an `EndpointDiscoveryCallback`; `acceptConnection`/`rejectConnection` call `acceptConnection`/`rejectConnection` on the client; `send` calls `sendPayload` with `Payload.fromBytes`; `incomingMessages()` is backed by a `MutableSharedFlow` fed from the client's `PayloadCallback`; `connectionStatus()` is backed by a `MutableStateFlow` updated from `onConnectionResult`/`onDisconnected`.

- [ ] **Step 3: Manually verify on two physical Android devices**

Install the (still screen-less at this point) app on two phones, call `startHosting`/`startDiscovery` from a temporary debug entry point, and confirm in logcat that both devices report `ConnectionStatus.CONNECTED` and that bytes sent from one arrive at the other. This class has no automated test — Nearby Connections requires real radios — so this manual check is the task's pass/fail gate.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/net/NearbyConnectionsTransport.kt app/src/main/AndroidManifest.xml
git commit -m "Add real NearbyConnectionsTransport implementation"
```

---

### Task 11: CritterCanvas composable

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/critter/CritterCanvas.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/critter/CritterCanvasTest.kt`

**Interfaces:**
- Consumes: `CritterShape` (Task 4).
- Produces: `@Composable fun Critter(shape: CritterShape, leaning: Boolean = false, modifier: Modifier = Modifier)`.

- [ ] **Step 1: Write the failing smoke test**

```kotlin
@get:Rule val composeRule = createComposeRule()

@Test
fun `critter renders without throwing for every animal`() {
    Animal.entries.forEach { animal ->
        composeRule.setContent {
            Critter(shape = critterShapeFor(animal, teamColor = Color.Red))
        }
        composeRule.onRoot().assertExists()
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "*.CritterCanvasTest"`
Expected: FAIL — `Critter` unresolved.

- [ ] **Step 3: Implement `Critter`**

A `Canvas` that draws the bean/blob body, ears, tail, and neckerchief from `shape` using `drawPath`/`drawOval`/`drawCircle`, translating the exact path coordinates worked out in the brainstormed SVG mockups (body ellipse, stub arm/leg lines, neckerchief triangle + toggle ring). When `leaning` is true, wrap the draw calls in a `rotate(degrees = -9f, pivot = gripPointOffset)` to match the "bracing" lean used in the match scene; when false, draw upright (used by roster-pick and result screens).

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "*.CritterCanvasTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/critter/CritterCanvas.kt app/src/test/java/com/mathtugofwar/app/ui/critter/CritterCanvasTest.kt
git commit -m "Add Critter composable drawing CritterShape via Canvas"
```

---

### Task 12: LobbyScreen

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt`

**Interfaces:**
- Consumes: `IncomingConnectionGate`, `ConnectionTransport` (Task 6/8).
- Produces: `@Composable fun LobbyScreen(transport: ConnectionTransport, onConnected: (isHost: Boolean) -> Unit)` — `isHost` is `true` when the player reached the connected state via "Host Game", `false` via "Join Game"; this is the only place that role is known, so downstream tasks (`GameEngine`'s `isHost`, `GameScreen`'s `mySide`) depend on it being threaded through here.

- [ ] **Step 1: Write the failing Compose tests**

```kotlin
@get:Rule val composeRule = createComposeRule()

@Test
fun `host and join buttons are both visible initially`() {
    composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport()) {} }
    composeRule.onNodeWithText("Host Game").assertExists()
    composeRule.onNodeWithText("Join Game").assertExists()
}

@Test
fun `incoming request shows the device name and a confirm dialog, not an auto-connect`() {
    val transport = FakeConnectionTransport()
    composeRule.setContent { LobbyScreen(transport = transport) {} }
    transport.simulateIncomingRequestForTest("id1", "Alex's Phone")
    composeRule.onNodeWithText("Alex's Phone").assertExists()
    composeRule.onNodeWithText("Connect").assertExists()
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.LobbyScreenTest"`
Expected: FAIL — `LobbyScreen` unresolved.

- [ ] **Step 3: Implement `LobbyScreen`**

"Host Game" calls `transport.startHosting` via an `IncomingConnectionGate` and records that this device is hosting; "Join Game" calls `transport.startDiscovery` and lists found endpoints as tappable rows that call `acceptConnection`, recording that this device is joining. An `IncomingConnectionState.Pending` value renders an `AlertDialog` showing the endpoint name with "Connect"/"Cancel" buttons wired to `gate.accept()`/`gate.reject()`. Calls `onConnected(isHost)` once `transport.connectionStatus()` emits `CONNECTED`, using the recorded host/join choice.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.LobbyScreenTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt
git commit -m "Add LobbyScreen with host/join flow and connect confirmation dialog"
```

---

### Task 13: RosterPickScreen

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/roster/RosterPickScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/roster/RosterPickScreenTest.kt`

**Interfaces:**
- Consumes: `Animal` (Task 4), `Critter` (Task 11).
- Produces: `@Composable fun RosterPickScreen(onPicked: (Animal) -> Unit)`.

- [ ] **Step 1: Write the failing Compose tests**

```kotlin
@get:Rule val composeRule = createComposeRule()

@Test
fun `all seven animals are shown and tapping one selects only that one`() {
    composeRule.setContent { RosterPickScreen(onPicked = {}) }
    Animal.entries.forEach { animal ->
        composeRule.onNodeWithTag("roster-card-$animal").assertExists()
    }
    composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
    composeRule.onNodeWithTag("roster-card-${Animal.FOX}").assertIsSelected()
    composeRule.onNodeWithTag("roster-card-${Animal.BUNNY}").assertIsNotSelected()
}

@Test
fun `confirm is disabled until a pick is made, then invokes onPicked with that animal`() {
    var picked: Animal? = null
    composeRule.setContent { RosterPickScreen(onPicked = { picked = it }) }
    composeRule.onNodeWithText("Confirm").assertIsNotEnabled()
    composeRule.onNodeWithTag("roster-card-${Animal.KOALA}").performClick()
    composeRule.onNodeWithText("Confirm").assertIsEnabled().performClick()
    assertEquals(Animal.KOALA, picked)
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.RosterPickScreenTest"`
Expected: FAIL — `RosterPickScreen` unresolved.

- [ ] **Step 3: Implement `RosterPickScreen`**

A grid of 7 `Critter` cards tagged `"roster-card-$animal"`, selection held in local `remember { mutableStateOf<Animal?>(null) }`, a "Confirm" button enabled only when non-null, calling `onPicked(selected)`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.RosterPickScreenTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/roster/RosterPickScreen.kt app/src/test/java/com/mathtugofwar/app/ui/roster/RosterPickScreenTest.kt
git commit -m "Add RosterPickScreen with single-select 7-animal grid"
```

---

### Task 14: DifficultyPickScreen

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/difficulty/DifficultyPickScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/difficulty/DifficultyPickScreenTest.kt`

**Interfaces:**
- Consumes: `DifficultyTier` (Task 1).
- Produces: `@Composable fun DifficultyPickScreen(onPicked: (DifficultyTier) -> Unit)`.

- [ ] **Step 1: Write the failing Compose tests**

```kotlin
@get:Rule val composeRule = createComposeRule()

@Test
fun `four tiers are shown with emoji and age hint, single-select, confirm gated`() {
    var picked: DifficultyTier? = null
    composeRule.setContent { DifficultyPickScreen(onPicked = { picked = it }) }
    DifficultyTier.entries.forEach { tier ->
        composeRule.onNodeWithTag("tier-card-$tier").assertExists()
    }
    composeRule.onNodeWithText("Confirm").assertIsNotEnabled()
    composeRule.onNodeWithTag("tier-card-${DifficultyTier.TIMBER}").performClick()
    composeRule.onNodeWithText("Confirm").performClick()
    assertEquals(DifficultyTier.TIMBER, picked)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "*.DifficultyPickScreenTest"`
Expected: FAIL — `DifficultyPickScreen` unresolved.

- [ ] **Step 3: Implement `DifficultyPickScreen`**

Same single-select + gated-confirm structure as `RosterPickScreen`, cards tagged `"tier-card-$tier"` showing `emoji`, `displayName`, `ageHint`.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "*.DifficultyPickScreenTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/difficulty/DifficultyPickScreen.kt app/src/test/java/com/mathtugofwar/app/ui/difficulty/DifficultyPickScreenTest.kt
git commit -m "Add DifficultyPickScreen with single-select 4-tier grid"
```

---

### Task 15: GameScreen

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/game/GameScreenTest.kt`

**Interfaces:**
- Consumes: `GameEngine` (Task 7), `EquationGenerator`/`Equation` (Task 2), `AnswerInputBuffer` (Task 9), `Critter` (Task 11).
- Produces: `@Composable fun GameScreen(engine: GameEngine, mySide: Side, myAnimal: Animal, myTier: DifficultyTier, onMatchEnded: (winner: Side) -> Unit)`.

- [ ] **Step 1: Write the failing Compose tests**

```kotlin
@get:Rule val composeRule = createComposeRule()

@Test
fun `typing the correct answer and submitting calls submitCorrectAnswer and clears input`() {
    val transport = FakeConnectionTransport()
    val engine = GameEngine(transport, isHost = true)
    composeRule.setContent {
        GameScreen(engine, Side.HOST, Animal.FOX, DifficultyTier.SPROUT, onMatchEnded = {})
    }
    val question = composeRule.onNodeWithTag("equation-text").fetchSemanticsNode()
        .config[SemanticsProperties.Text].first().text
    // parse the two operands shown in `question`, type the correct sum via the keypad
    composeRule.onNodeWithTag("keypad-digit-1").performClick()
    composeRule.onNodeWithTag("keypad-submit").performClick()
    composeRule.onNodeWithTag("answer-input").assertTextEquals("")
}

@Test
fun `onMatchEnded fires once the engine's match state reports a winner`() {
    val transport = FakeConnectionTransport()
    val engine = GameEngine(transport, isHost = true)
    var ended: Side? = null
    composeRule.setContent {
        GameScreen(engine, Side.HOST, Animal.FOX, DifficultyTier.SPROUT, onMatchEnded = { ended = it })
    }
    repeat(10) { engine.submitCorrectAnswer() }
    composeRule.waitForIdle()
    assertEquals(Side.HOST, ended)
}

@Test
fun `the custom-drawn flag marker is present on the rope, not an emoji glyph`() {
    val transport = FakeConnectionTransport()
    val engine = GameEngine(transport, isHost = true)
    composeRule.setContent {
        GameScreen(engine, Side.HOST, Animal.FOX, DifficultyTier.SPROUT, onMatchEnded = {})
    }
    composeRule.onNodeWithTag("flag-marker").assertExists()
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.GameScreenTest"`
Expected: FAIL — `GameScreen` unresolved.

- [ ] **Step 3: Implement `GameScreen`**

Holds one `EquationGenerator` and the current `Equation` for `mySide` in local state, regenerating on correct submit; an `AnswerInputBuffer` drives a numeric keypad (tags `keypad-digit-$d`, `keypad-submit`, `answer-input`); on submit, if `buffer.currentValue() == currentEquation.answer`, calls `engine.submitCorrectAnswer()` and `buffer.clear()`, else just `buffer.clear()` (wrong answer costs time only, per spec). Renders two `Critter` trios (mine and theirs) positioned along a rope, over the forest/wood-plank background from the approved mockups, with a hand-drawn flag-on-a-pole (tagged `"flag-marker"`, not an emoji) whose horizontal offset is driven by `engine.matchState.collectAsState().value.pullCount`. Observes `matchState.winner` and calls `onMatchEnded(winner)` the first time it becomes non-null.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.GameScreenTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt app/src/test/java/com/mathtugofwar/app/ui/game/GameScreenTest.kt
git commit -m "Add GameScreen wiring equations, keypad, critters, and rope to GameEngine"
```

---

### Task 16: ResultScreen

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/result/ResultScreen.kt`
- Modify: `app/src/main/java/com/mathtugofwar/app/domain/CritterShape.kt` (add an `eyeStyle` field, default `EyeStyle.NORMAL`, plus `EyeStyle.STAR`)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/critter/CritterCanvas.kt` (draw star-shaped eyes when `shape.eyeStyle == EyeStyle.STAR`)
- Test: `app/src/test/java/com/mathtugofwar/app/ui/result/ResultScreenTest.kt`

**Interfaces:**
- Consumes: `Animal` (Task 4), `Critter` (Task 11).
- Produces: `@Composable fun ResultScreen(didWin: Boolean, teamName: String, animal: Animal, onPlayAgain: () -> Unit, onChooseNewTeam: () -> Unit)`.

- [ ] **Step 1: Write the failing Compose tests**

```kotlin
@get:Rule val composeRule = createComposeRule()

@Test
fun `winner banner, trophy, and confetti show the exact decided copy`() {
    composeRule.setContent {
        ResultScreen(didWin = true, teamName = "1", animal = Animal.FOX, onPlayAgain = {}, onChooseNewTeam = {})
    }
    composeRule.onNodeWithText("🎉 Team 1 Wins! 🎉").assertExists()
    composeRule.onNodeWithText("Fox squad pulled it all the way across!").assertExists()
    composeRule.onNodeWithTag("confetti").assertExists()
    composeRule.onNodeWithText("Play Again").assertExists()
}

@Test
fun `loser banner is warm, never shows confetti or a sad icon`() {
    composeRule.setContent {
        ResultScreen(didWin = false, teamName = "2", animal = Animal.PENGUIN, onPlayAgain = {}, onChooseNewTeam = {})
    }
    composeRule.onNodeWithText("Good game! So close, Team 2").assertExists()
    composeRule.onNodeWithText("Penguin squad put up a real fight — rematch?").assertExists()
    composeRule.onNodeWithTag("confetti").assertDoesNotExist()
    composeRule.onNodeWithText("Rematch").assertExists()
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.ResultScreenTest"`
Expected: FAIL — `ResultScreen` unresolved.

- [ ] **Step 3: Implement `ResultScreen`**

Two branches on `didWin`. Winner branch renders the exact banner/subtext strings from Global Constraints, a `"confetti"`-tagged falling-leaf animation, a trophy icon, three bouncing `Critter(animal, leaning = false)` with star-shaped eyes (an `eyeStyle` parameter added to `CritterShape`/`Critter` for this), and "Play Again"/"Choose New Team" buttons. Loser branch renders the loss banner/subtext, the same trio with normal eyes, no confetti node at all, and "Rematch"/"Choose New Team" buttons.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.ResultScreenTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/result/ResultScreen.kt app/src/main/java/com/mathtugofwar/app/domain/CritterShape.kt app/src/main/java/com/mathtugofwar/app/ui/critter/CritterCanvas.kt app/src/test/java/com/mathtugofwar/app/ui/result/ResultScreenTest.kt
git commit -m "Add ResultScreen with decided win/loss copy and confetti-only-on-win"
```

---

### Task 17: SoundEffects

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/sound/SoundEffects.kt`
- Create: `app/src/main/java/com/mathtugofwar/app/sound/AndroidSoundEffects.kt`
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt` (add a `soundEffects: SoundEffects` parameter and call sites)
- Test: `app/src/test/java/com/mathtugofwar/app/sound/SoundEffectsWiringTest.kt`

**Interfaces:**
- Consumes: `GameEngine.matchState` (Task 7).
- Produces: `interface SoundEffects { fun onCorrectAnswer(); fun onWrongAnswer(); fun onMatchWon(); fun onMatchLost() }`; `object NoOpSoundEffects : SoundEffects`; `class AndroidSoundEffects(context: Context) : SoundEffects`.

- [ ] **Step 1: Write the failing test using a fake `SoundEffects`**

```kotlin
class RecordingSoundEffects : SoundEffects {
    val events = mutableListOf<String>()
    override fun onCorrectAnswer() { events += "correct" }
    override fun onWrongAnswer() { events += "wrong" }
    override fun onMatchWon() { events += "won" }
    override fun onMatchLost() { events += "lost" }
}

@Test
fun `GameScreen triggers correct and wrong sound events on submit`() {
    // Reuses the GameScreen test setup from Task 15, passing a RecordingSoundEffects
    // and asserting events == listOf("wrong") after a wrong submit, then
    // events == listOf("wrong", "correct") after a correct submit.
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "*.SoundEffectsWiringTest"`
Expected: FAIL — `SoundEffects` unresolved and `GameScreen` has no sound parameter yet.

- [ ] **Step 3: Implement `SoundEffects`, `AndroidSoundEffects`, and thread a `soundEffects: SoundEffects` parameter through `GameScreen`**

Add `object NoOpSoundEffects : SoundEffects` (all four methods empty) and give `GameScreen`'s new parameter the default `soundEffects: SoundEffects = NoOpSoundEffects`, so every existing call site from Task 15's tests still compiles unchanged. `GameScreen` calls `onCorrectAnswer()`/`onWrongAnswer()` on submit, and observes `matchState.winner` to call `onMatchWon()`/`onMatchLost()` once based on whether `winner == mySide`. `AndroidSoundEffects` uses `android.media.ToneGenerator` for short placeholder tones (a distinct tone per event) and `android.os.Vibrator` for a light haptic tick on `onCorrectAnswer()` only (per the spec's "wrong answers cost time, not standing" — no haptic punishment on a miss). Composed audio assets are explicitly out of scope for this task; `ToneGenerator` tones are the shipped placeholder.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "*.SoundEffectsWiringTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/sound/SoundEffects.kt app/src/main/java/com/mathtugofwar/app/sound/AndroidSoundEffects.kt app/src/test/java/com/mathtugofwar/app/sound/SoundEffectsWiringTest.kt app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt
git commit -m "Wire SoundEffects into GameScreen with placeholder ToneGenerator audio"
```

---

### Task 18: Navigation and end-to-end wiring

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/Navigation.kt`
- Modify: `app/src/main/java/com/mathtugofwar/app/MainActivity.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/NavigationTest.kt`

**Interfaces:**
- Consumes: every screen and state holder from Tasks 6–17, including `SoundEffects`/`NoOpSoundEffects` (Task 17) and `LobbyScreen`'s `onConnected(isHost: Boolean)` (Task 12).
- Produces: `@Composable fun MathTugOfWarApp(transport: ConnectionTransport, soundEffects: SoundEffects = NoOpSoundEffects)` as the single navigation host.

- [ ] **Step 1: Write the failing end-to-end tests**

```kotlin
@get:Rule val composeRule = createComposeRule()

@Test
fun `full flow from lobby through roster and difficulty reaches the game screen`() {
    val host = FakeConnectionTransport()
    val guest = FakeConnectionTransport()
    host.linkTo(guest)
    composeRule.setContent { MathTugOfWarApp(transport = host) }

    composeRule.onNodeWithText("Host Game").performClick()
    host.simulateIncomingRequestForTest("guest-endpoint", "Guest's Phone")
    composeRule.onNodeWithText("Connect").performClick()
    composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
    composeRule.onNodeWithText("Confirm").performClick()
    composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
    composeRule.onNodeWithText("Confirm").performClick()

    composeRule.onNodeWithTag("equation-text").assertExists()
}

@Test
fun `Rematch after a result reuses the existing transport instead of returning to the lobby`() {
    // Drive a GameEngine to a win (as in Task 15/16's setup), reach ResultScreen,
    // tap "Play Again", and assert the composition shows GameScreen again directly
    // (no "Host Game"/"Join Game" node present) — proving no re-pairing occurred.
}

@Test
fun `Choose New Team after a result returns to roster pick, not the lobby`() {
    // Same setup, tap "Choose New Team", assert roster-card nodes reappear and
    // no "Host Game"/"Join Game" node is present.
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "*.NavigationTest"`
Expected: FAIL — `MathTugOfWarApp` unresolved.

- [ ] **Step 3: Implement `MathTugOfWarApp` and wire it into `MainActivity`**

A simple `when`-driven navigation state machine (`Lobby -> RosterPick -> DifficultyPick -> Game -> Result`) holding the single `transport` and `GameEngine` instance for the whole app lifetime. `Lobby`'s `onConnected(isHost)` stores `isHost` and derives `mySide = if (isHost) Side.HOST else Side.GUEST`, used both for `GameEngine(transport, isHost)` and as `GameScreen`'s `mySide` parameter. `GameScreen` receives the `soundEffects` parameter passed into `MathTugOfWarApp`. `Result`'s "Play Again" transitions straight back to `Game` with a fresh `GameEngine`/`MatchState` built on the *same* `transport` (no call to `startHosting`/`startDiscovery` again); "Choose New Team" transitions back to `RosterPick` on the same `transport`. `MainActivity.onCreate` constructs a real `NearbyConnectionsTransport` and a real `AndroidSoundEffects(this)`, and sets `setContent { MathTugOfWarApp(transport, soundEffects) }`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "*.NavigationTest"`
Expected: PASS

- [ ] **Step 5: Run the full test suite**

Run: `./gradlew :app:testDebugUnitTest`
Expected: PASS (all tasks' tests green together)

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/Navigation.kt app/src/main/java/com/mathtugofwar/app/MainActivity.kt app/src/test/java/com/mathtugofwar/app/NavigationTest.kt
git commit -m "Wire full navigation flow; rematch and new-team reuse the existing transport"
```
