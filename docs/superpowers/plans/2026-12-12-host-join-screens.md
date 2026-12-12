# Host/Join Dedicated Screens Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the Lobby's inline Host/Join handling (buttons stay visible-but-disabled, discovered names append below them) with two dedicated full-screen bodies -- a Hosting screen ("Waiting for opponent...", "Host: `<name>`") and a Choose-a-host screen (searching state, then a list) -- using only the app's existing wood/jungle components.

**Architecture:** `LobbyScreen` keeps its current state machine (`isHost`/`gate`/`outgoingGate`/`discoveredEndpoints`/`errorMessage`/`attempt`/`endAttempt`) untouched. Its rendering becomes a three-way `when (isHost)` over one shared `JungleBackground`: `null` renders the existing main body (extracted verbatim into `LobbyMainBody`), `true` renders a new `HostingBody`, `false` renders a new `ChooseHostBody`. No change to `Navigation.kt` -- `Screen.Lobby` still covers all three.

**Tech Stack:** Kotlin, Jetpack Compose (Material3), Robolectric + `ui-test-junit4` for Compose UI tests.

**Spec:** `docs/superpowers/specs/2026-12-12-host-join-screens-design.md`

## Global Constraints

- Reuse only existing composables: `JungleBackground`, `PlankButton`, `PlankPanel`, `HomeButton`, `ForestDialog`, `Critter`/`BouncingWaitCritter`. No new visual primitive (spinner, progress bar, etc.).
- `LobbyScreen`'s pairing state machine (`isHost`, `gate`, `outgoingGate`, `discoveredEndpoints`, `errorMessage`, `attempt`, `endAttempt`, `startWithPermissions`) keeps its exact current semantics -- only what's rendered, and when, changes.
- `IncomingConnectionGate` is still constructed lazily, only when "Host Game" is tapped (never unconditionally) -- see `LobbyScreen`'s existing docstring on why.
- No change to `Navigation.kt` / `MathTugOfWarApp`'s `Screen` sealed interface.
- No change to `WaitingForOpponentScreen`'s rendered text or behavior (only its bounce-animation helper is relocated to a shared file).
- Stats, Settings, and Play vs Computer are reachable only when `isHost == null` (the main Lobby body) -- not during Hosting or Choose-a-host.
- The bottom full-width "Back" text button is retired for the icon-only `HomeButton` (`testTag("home-button")`), matching every other screen in the app.
- Development happens on a feature branch/worktree, never on `main` (project `CLAUDE.md`) -- set one up via `superpowers:using-git-worktrees` before Task 1.

## Review Focus

- `LobbyScreen`'s `localDisplayName` parameter defaults to `null` -- the Hosting screen must render without crashing and simply omit the "Host: `<name>`" panel when it's null, not just when called from `MathTugOfWarApp` (which always supplies a name). Covered in Task 2.
- A start-failure callback can fire from an attempt the player already abandoned via Home -- it must not surface an error or flip any state for the *current* attempt. Covered in Task 2 (existing `attempt`-bump/`transport.disconnect()` machinery should already handle this; the gap is that nothing tests it directly).
- Backing out of Hosting via Home and then tapping "Join Game" must really start discovery (not leave the transport still thinking it's hosting). Covered in Task 2.
- The Choose-a-host screen's searching (zero-hosts) state must look deliberately "still looking," not like a broken empty list. Covered in Task 3.
- Tapping Home must fully release the transport (`endAttempt` -> `transport.disconnect()`) so the same screen can immediately host or join again. Covered by the Task 2 and Task 3 "Home backs out..." tests, which only pass if that release is complete.

---

### Task 1: Extract the shared bouncing-critter animation

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/critter/BouncingWaitCritter.kt`
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/waiting/WaitingForOpponentScreen.kt:1-36,67-87`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/waiting/WaitingForOpponentScreenTest.kt` (no new test -- pure refactor, existing tests pin the behavior)

**Interfaces:**
- Produces: `@Composable fun BouncingWaitCritter()` (no parameters) in package `com.mathtugofwar.app.ui.critter` -- a gray, bouncing `Critter(Animal.FOX, ...)` at 72.dp. Tasks 2 and 3 call this directly.

- [ ] **Step 1: Run the baseline test to confirm it's green before touching anything**

Run: `./gradlew :app:testDebugUnitTest --tests "*.WaitingForOpponentScreenTest"`
Expected: PASS (all existing tests green)

- [ ] **Step 2: Create `BouncingWaitCritter.kt`**

Move `WaitingForOpponentScreen.kt`'s private `WAITING_CRITTER_COLOR`, `WAITING_CRITTER_SIZE` constants and private `BouncingWaitCritter()` function verbatim into the new file, making the function public:

```kotlin
package com.mathtugofwar.app.ui.critter

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mathtugofwar.app.domain.Animal

/** Neutral neckerchief color for a waiting animation, before any team color is assigned. */
private val WAITING_CRITTER_COLOR = Color.Gray

private val WAITING_CRITTER_SIZE = 72.dp

/**
 * A single critter that bounces in an endless loop -- shared by every screen that waits on a peer
 * before a team color is assigned (pairing, and the pre-match handshake).
 */
@Composable
fun BouncingWaitCritter() {
    val transition = rememberInfiniteTransition(label = "wait-bounce")
    val bounce by transition.animateFloat(
        initialValue = 0f,
        targetValue = -16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "wait-bounce-offset",
    )
    Critter(
        animal = Animal.FOX,
        teamColor = WAITING_CRITTER_COLOR,
        modifier = Modifier
            .size(WAITING_CRITTER_SIZE)
            .offset(y = bounce.dp),
    )
}
```

- [ ] **Step 3: Update `WaitingForOpponentScreen.kt`**

Delete its private `WAITING_CRITTER_COLOR`/`WAITING_CRITTER_SIZE` constants and private `BouncingWaitCritter()` function (the call site `BouncingWaitCritter()` inside `WaitingForOpponentScreen` stays as-is). Add `import com.mathtugofwar.app.ui.critter.BouncingWaitCritter`. Remove any imports that are now unused in this file as a result (check `Color`, `Animal`, `Critter`, and the `androidx.compose.animation.core.*` imports -- keep only what the rest of the file still uses).

- [ ] **Step 4: Run the test again to confirm nothing broke**

Run: `./gradlew :app:testDebugUnitTest --tests "*.WaitingForOpponentScreenTest"`
Expected: PASS (unchanged)

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/critter/BouncingWaitCritter.kt app/src/main/java/com/mathtugofwar/app/ui/waiting/WaitingForOpponentScreen.kt
git commit -m "refactor: share the bouncing wait-critter animation"
```

---

### Task 2: Body-swap skeleton + Hosting screen

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt`

**Interfaces:**
- Consumes: `BouncingWaitCritter()` from Task 1 (`com.mathtugofwar.app.ui.critter`); `HomeButton(onClick, modifier)` from `com.mathtugofwar.app.ui.theme`.
- Produces: private `LobbyMainBody(...)` and private `HostingBody(hostDisplayName: String?, onHome: () -> Unit)` composables inside `LobbyScreen.kt`. Task 3 adds a sibling `ChooseHostBody` in the same file and relies on the `when (isHost)` skeleton this task introduces.

This task also moves the existing `false ->` (Join) rendering into the `when` as an interim, unstyled block -- its device-row behavior is unchanged from today; Task 3 replaces only that block's visuals (heading, searching state, `HomeButton`), not its wiring.

- [ ] **Step 1: Write/update the failing tests in `LobbyScreenTest.kt`**

Add `import androidx.compose.ui.test.onNodeWithTag` to the file's imports.

Change the existing `a hosting start failure is shown and Host and Join are enabled again` test's second line from `composeRule.onNodeWithText("Host Game").assertIsNotEnabled()` to:

```kotlin
composeRule.onNodeWithText("Host Game").assertDoesNotExist()
```

Replace the existing `Back backs out of a chosen role so the other one can be picked` test with:

```kotlin
@Test
fun `Home backs out of hosting so the other role can be picked`() {
    val transport = FakeConnectionTransport()
    composeRule.setContent { LobbyScreen(transport = transport) {} }
    composeRule.onNodeWithTag("home-button").assertDoesNotExist()
    composeRule.onNodeWithText("Host Game").performClick()

    composeRule.onNodeWithTag("home-button").performClick()

    composeRule.onNodeWithText("Host Game").assertIsEnabled()
    composeRule.onNodeWithText("Join Game").assertIsEnabled()
    transport.simulateIncomingRequestForTest("id1", "Alex's Phone")
    composeRule.onNodeWithText("Connect").assertDoesNotExist()
}
```

Replace the existing `Play vs Computer is disabled while a Host or Join attempt is in progress` test with:

```kotlin
@Test
fun `Play vs Computer is not reachable while hosting`() {
    val transport = FakeConnectionTransport()
    composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onPlayComputer = {}) }
    composeRule.onNodeWithText("Host Game").performClick()

    composeRule.onNodeWithText("Play vs Computer").assertDoesNotExist()
}

@Test
fun `Play vs Computer is not reachable while choosing a host`() {
    val transport = FakeConnectionTransport()
    composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onPlayComputer = {}) }
    composeRule.onNodeWithText("Join Game").performClick()

    composeRule.onNodeWithText("Play vs Computer").assertDoesNotExist()
}
```

Replace the existing `Settings stays enabled while a Host or Join attempt is in progress` test with:

```kotlin
@Test
fun `Settings is not reachable while hosting`() {
    val transport = FakeConnectionTransport()
    composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onOpenSettings = {}) }
    composeRule.onNodeWithText("Host Game").performClick()

    composeRule.onNodeWithText("Settings").assertDoesNotExist()
}

@Test
fun `Settings is not reachable while choosing a host`() {
    val transport = FakeConnectionTransport()
    composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onOpenSettings = {}) }
    composeRule.onNodeWithText("Join Game").performClick()

    composeRule.onNodeWithText("Settings").assertDoesNotExist()
}
```

Add these new tests:

```kotlin
@Test
fun `Stats is not reachable while hosting`() {
    val transport = FakeConnectionTransport()
    composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onViewStats = {}) }
    composeRule.onNodeWithText("Host Game").performClick()

    composeRule.onNodeWithText("Stats").assertDoesNotExist()
}

@Test
fun `Stats is not reachable while choosing a host`() {
    val transport = FakeConnectionTransport()
    composeRule.setContent { LobbyScreen(transport = transport, onConnected = {}, onViewStats = {}) }
    composeRule.onNodeWithText("Join Game").performClick()

    composeRule.onNodeWithText("Stats").assertDoesNotExist()
}

@Test
fun `the hosting screen shows a waiting heading and this phone's name`() {
    composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport(), localDisplayName = "Fox 42") {} }
    composeRule.onNodeWithText("Host Game").performClick()

    composeRule.onNodeWithText("Waiting for opponent…").assertExists()
    composeRule.onNodeWithText("Host: Fox 42").assertExists()
}

@Test
fun `the hosting screen renders without a name when none is given`() {
    composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport()) {} }
    composeRule.onNodeWithText("Host Game").performClick()

    composeRule.onNodeWithText("Waiting for opponent…").assertExists()
}

@Test
fun `a start failure from an abandoned hosting attempt is ignored after Home`() {
    val transport = FakeConnectionTransport()
    composeRule.setContent { LobbyScreen(transport = transport) {} }
    composeRule.onNodeWithText("Host Game").performClick()
    composeRule.onNodeWithTag("home-button").performClick()

    transport.simulateStartFailureForTest()
    composeRule.waitForIdle()

    composeRule.onNode(hasText("Couldn't start", substring = true)).assertDoesNotExist()
    composeRule.onNodeWithText("Host Game").assertIsEnabled()
}

@Test
fun `after backing out of hosting via Home, Join really joins`() {
    val transport = FakeConnectionTransport()
    val hostingPeer = FakeConnectionTransport()
    transport.linkTo(hostingPeer)
    var connectedAsHost: Boolean? = null
    composeRule.setContent { LobbyScreen(transport = transport) { connectedAsHost = it } }
    composeRule.onNodeWithText("Host Game").performClick()
    composeRule.onNodeWithTag("home-button").performClick()

    hostingPeer.startHosting { endpointId, _, _ -> hostingPeer.acceptConnection(endpointId) }
    composeRule.onNodeWithText("Join Game").performClick()
    composeRule.onNode(hasText("device-", substring = true)).performScrollTo().performClick()
    composeRule.onNodeWithText("Connect").performClick()
    composeRule.waitForIdle()

    assertEquals(false, connectedAsHost)
}
```

- [ ] **Step 2: Run the suite to verify the new/changed assertions fail for the right reason**

Run: `./gradlew :app:testDebugUnitTest --tests "*.LobbyScreenTest"`
Expected: FAIL on the tests just added/changed (e.g. `Home backs out...` fails because no `testTag("home-button")` exists yet; `the hosting screen shows a waiting heading...` fails because no such text exists yet); other, untouched tests still PASS.

- [ ] **Step 3: Implement the body-swap skeleton and `HostingBody` in `LobbyScreen.kt`**

Extract the current main-body `Column` (the `localDisplayName` panel, the two action rows, the error panel -- everything currently inside the single `Column` *except* the `isHost != null` Back button and the `discoveredEndpoints.forEach` block) into:

```kotlin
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
)
```

Body is a verbatim move of the existing rendering -- same `Column` modifiers, same `PlankButton`s, same `LobbyActionContent` calls, same `errorMessage?.let { PlankPanel { ... } }`.

Add:

```kotlin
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
```

In `LobbyScreen`'s own body, replace the single `Box { JungleBackground(...); Column { ... } }` with:

```kotlin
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
        false -> Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            discoveredEndpoints.forEach { (endpointId, endpointName) ->
                PlankButton(onClick = { outgoingGate.request(endpointId, endpointName) }, modifier = Modifier.fillMaxWidth()) {
                    Text(endpointName)
                }
            }
            PlankButton(onClick = { endAttempt(message = null) }, modifier = Modifier.fillMaxWidth()) {
                Text("Back")
            }
        }
    }
}
```

(The `false` branch is intentionally the old Join rendering, relocated as-is -- Task 3 replaces its body, not this task.)

Add imports: `com.mathtugofwar.app.ui.critter.BouncingWaitCritter`, `com.mathtugofwar.app.ui.theme.HomeButton`, `androidx.compose.ui.platform.testTag`.

- [ ] **Step 4: Run the suite to verify everything passes**

Run: `./gradlew :app:testDebugUnitTest --tests "*.LobbyScreenTest"`
Expected: PASS (all tests, old and new)

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt
git commit -m "feat: dedicated Hosting screen, retire disabled-button pairing UI"
```

---

### Task 3: Choose-a-host screen

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt`

**Interfaces:**
- Consumes: `BouncingWaitCritter()` (Task 1), `HomeButton` (Task 2 already imported it), the `when (isHost)` skeleton and `LobbyMainBody`/`HostingBody` from Task 2.
- Produces: private `ChooseHostBody(discoveredEndpoints: List<Pair<String, String>>, onEndpointSelected: (endpointId: String, endpointName: String) -> Unit, onHome: () -> Unit)`, replacing the `false ->` branch's inline `Column` from Task 2.

- [ ] **Step 1: Write the failing tests**

Add:

```kotlin
@Test
fun `the choose-host screen shows a searching state before any host is found`() {
    composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport()) {} }
    composeRule.onNodeWithText("Join Game").performClick()

    composeRule.onNodeWithText("Looking for hosts…").assertExists()
    composeRule.onNodeWithText("Choose a host").assertDoesNotExist()
}

@Test
fun `the choose-host screen lists a discovered host once found`() {
    val transport = FakeConnectionTransport()
    val hostingPeer = FakeConnectionTransport()
    transport.linkTo(hostingPeer)
    hostingPeer.startHosting { endpointId, _, _ -> hostingPeer.acceptConnection(endpointId) }

    composeRule.setContent { LobbyScreen(transport = transport) {} }
    composeRule.onNodeWithText("Join Game").performClick()

    composeRule.onNodeWithText("Choose a host").assertExists()
    composeRule.onNodeWithText("Looking for hosts…").assertDoesNotExist()
    composeRule.onNode(hasText("device-", substring = true)).assertExists()
}

@Test
fun `Home backs out of choosing a host so the other role can be picked`() {
    val transport = FakeConnectionTransport()
    composeRule.setContent { LobbyScreen(transport = transport) {} }
    composeRule.onNodeWithText("Join Game").performClick()

    composeRule.onNodeWithTag("home-button").performClick()

    composeRule.onNodeWithText("Host Game").assertIsEnabled()
    composeRule.onNodeWithText("Join Game").assertIsEnabled()
}
```

- [ ] **Step 2: Run the suite to verify these fail for the right reason**

Run: `./gradlew :app:testDebugUnitTest --tests "*.LobbyScreenTest"`
Expected: FAIL on the three new tests (no "Looking for hosts…"/"Choose a host" text or `home-button` tag exists yet on the Join side); all other tests still PASS.

- [ ] **Step 3: Implement `ChooseHostBody` and wire it into the `false ->` branch**

```kotlin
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
```

Replace the `false ->` branch in `LobbyScreen`'s `when (isHost)` (the interim block from Task 2) with:

```kotlin
false -> ChooseHostBody(
    discoveredEndpoints = discoveredEndpoints,
    onEndpointSelected = { endpointId, endpointName -> outgoingGate.request(endpointId, endpointName) },
    onHome = { endAttempt(message = null) },
)
```

- [ ] **Step 4: Run the full suite**

Run: `./gradlew :app:testDebugUnitTest --tests "*.LobbyScreenTest"`
Expected: PASS (all tests, old and new)

- [ ] **Step 5: Run the full app test suite as a final regression check**

Run: `./gradlew :app:testDebugUnitTest`
Expected: PASS (no unrelated regressions, e.g. `NavigationTest`, `GameScreenTest`)

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt
git commit -m "feat: dedicated Choose-a-host screen with a searching state"
```
