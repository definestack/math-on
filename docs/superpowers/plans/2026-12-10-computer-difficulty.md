# Computer Difficulty Levels Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a "Computer Strength" choice (Beginner/Intermediate/Hard) to Play vs Computer that controls only how fast the computer pulls, fully independent of the existing math-level (`DifficultyTier`) choice.

**Architecture:** A new `ComputerStrength` domain enum maps to `ComputerOpponentRamp` pacing via a new `ComputerOpponentRamp.forStrength` factory. `ComputerOpponentTransport` gains an `applyStrength` method that swaps its ramp and resets the timer. A new `ComputerStrengthPickScreen`, modeled on the existing `DifficultyPickScreen`, is inserted into `Navigation.kt`'s flow only when playing solo (`activeTransport is ComputerOpponentTransport`), right after the existing math-level pick and before the match starts.

**Tech Stack:** Kotlin, Jetpack Compose, JUnit4, Robolectric compose tests, kotlinx-coroutines-test.

**Spec:** `docs/superpowers/specs/2026-12-10-computer-difficulty-design.md`

## Global Constraints

- Hard strength must reproduce today's existing ramp exactly: baseline 4000ms, floor 2000ms, factor 0.95 (`ComputerOpponentRamp.DEFAULT_BASELINE_MS`/`DEFAULT_FLOOR_MS`/`DEFAULT_FACTOR`) — no regression to the already-tuned "unwinnable ramp" fix.
- The new screen appears only in solo play (`activeTransport is ComputerOpponentTransport`); two-player mode's screens, protocol, and behavior are untouched.
- No changes to `GameEngine`, `GameMessage`/the wire protocol, or `MessageRouter` — strength is a purely local, solo-only setting.
- Strength is picked fresh every "Choose New Team"; carried over unchanged through "Play Again" — same lifecycle as the existing `DifficultyTier` pick.
- Tapping a strength card picks it immediately and advances — no separate Confirm step, consistent with `DifficultyPickScreen`.
- Beginner/Intermediate numeric values are a first playtesting pass (not yet validated with real kids): `BEGINNER` = baseline 9000ms / floor 5000ms / factor 0.97; `INTERMEDIATE` = baseline 6000ms / floor 3000ms / factor 0.96.

## Review Focus

- Two-player matches must never show the new screen — a wrong branch here breaks multiplayer, the app's primary mode. Covered in Task 5.
- Hard must be bit-for-bit identical to today's default ramp — a copy/paste slip in the new factory would silently re-introduce the "unwinnable ramp" regression. Covered in Task 2.
- The chosen strength must survive "Play Again" across repeated rematches (ramp resets to the *chosen* baseline, not back to a default). Covered in Task 3 and Task 5.
- "Choose New Team" must re-show the strength screen on the next match, not silently reuse the previous pick without asking. Covered in Task 5.
- The strength screen must have no Confirm step (tap = pick), matching `DifficultyPickScreen`'s existing UX so the two screens feel like the same family of choice. Covered in Task 4.

---

### Task 1: `ComputerStrength` domain enum

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/domain/ComputerStrength.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/domain/ComputerStrengthTest.kt`

**Interfaces:**
- Produces: `enum class ComputerStrength(val emoji: String, val displayName: String, val description: String) { BEGINNER, INTERMEDIATE, HARD }`, in declared order Beginner, Intermediate, Hard.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.mathtugofwar.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ComputerStrengthTest {

    @Test
    fun `three strengths exist with correct emoji and name, in Beginner-Intermediate-Hard order`() {
        assertEquals("🐢", ComputerStrength.BEGINNER.emoji)
        assertEquals("Beginner", ComputerStrength.BEGINNER.displayName)
        assertEquals("🦊", ComputerStrength.INTERMEDIATE.emoji)
        assertEquals("Intermediate", ComputerStrength.INTERMEDIATE.displayName)
        assertEquals("🐆", ComputerStrength.HARD.emoji)
        assertEquals("Hard", ComputerStrength.HARD.displayName)
        assertEquals(
            listOf(ComputerStrength.BEGINNER, ComputerStrength.INTERMEDIATE, ComputerStrength.HARD),
            ComputerStrength.entries,
        )
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.domain.ComputerStrengthTest"`
Expected: FAIL (compile error — `ComputerStrength` does not exist)

- [ ] **Step 3: Implement `ComputerStrength` in `app/src/main/java/com/mathtugofwar/app/domain/ComputerStrength.kt`**

Mirror `DifficultyTier`'s shape in `Difficulty.kt` (package `com.mathtugofwar.app.domain`, same KDoc style), but with only `emoji`/`displayName`/`description` (no `ageHint` — strength isn't age-scoped). Use these exact descriptions:
- `BEGINNER`: "A slow, forgiving opponent to help you learn the ropes."
- `INTERMEDIATE`: "A steady opponent that picks up the pace as the match goes on."
- `HARD`: "The full-speed computer — tightens fast, no mercy."

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.domain.ComputerStrengthTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/domain/ComputerStrength.kt app/src/test/java/com/mathtugofwar/app/domain/ComputerStrengthTest.kt
git commit -m "feat: add ComputerStrength domain enum"
```

---

### Task 2: `ComputerOpponentRamp.forStrength` factory

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/net/ComputerOpponentRamp.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/net/ComputerOpponentRampTest.kt`

**Interfaces:**
- Consumes: `ComputerStrength` (Task 1) — `BEGINNER`/`INTERMEDIATE`/`HARD`.
- Produces: `companion object fun forStrength(strength: ComputerStrength): ComputerOpponentRamp`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `forStrength HARD matches today's existing default ramp exactly`() {
    val hard = ComputerOpponentRamp.forStrength(ComputerStrength.HARD)
    assertEquals(ComputerOpponentRamp.DEFAULT_BASELINE_MS, hard.currentIntervalMs)
    hard.onPull()
    val default = ComputerOpponentRamp()
    default.onPull()
    assertEquals(default.currentIntervalMs, hard.currentIntervalMs)
}

@Test
fun `forStrength BEGINNER starts slower than INTERMEDIATE, which starts slower than HARD`() {
    val beginner = ComputerOpponentRamp.forStrength(ComputerStrength.BEGINNER)
    val intermediate = ComputerOpponentRamp.forStrength(ComputerStrength.INTERMEDIATE)
    val hard = ComputerOpponentRamp.forStrength(ComputerStrength.HARD)
    assertEquals(9000L, beginner.currentIntervalMs)
    assertEquals(6000L, intermediate.currentIntervalMs)
    assertEquals(4000L, hard.currentIntervalMs)
}

@Test
fun `forStrength BEGINNER floors at a slower pace than HARD after many pulls`() {
    val beginner = ComputerOpponentRamp.forStrength(ComputerStrength.BEGINNER)
    repeat(200) { beginner.onPull() }
    assertEquals(5000L, beginner.currentIntervalMs)
}
```

Add an `import com.mathtugofwar.app.domain.ComputerStrength` to the test file.

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.net.ComputerOpponentRampTest"`
Expected: FAIL (compile error — `forStrength` does not exist)

- [ ] **Step 3: Implement `forStrength` in `ComputerOpponentRamp.kt`'s existing `companion object`**

```kotlin
fun forStrength(strength: ComputerStrength): ComputerOpponentRamp = when (strength) {
    ComputerStrength.BEGINNER -> ComputerOpponentRamp(baselineMs = 9000, floorMs = 5000, factor = 0.97)
    ComputerStrength.INTERMEDIATE -> ComputerOpponentRamp(baselineMs = 6000, floorMs = 3000, factor = 0.96)
    ComputerStrength.HARD -> ComputerOpponentRamp()
}
```

Add the matching import for `ComputerStrength` at the top of `ComputerOpponentRamp.kt`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.net.ComputerOpponentRampTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/net/ComputerOpponentRamp.kt app/src/test/java/com/mathtugofwar/app/net/ComputerOpponentRampTest.kt
git commit -m "feat: map ComputerStrength to ComputerOpponentRamp pacing"
```

---

### Task 3: `ComputerOpponentTransport.applyStrength`

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/net/ComputerOpponentTransport.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/net/ComputerOpponentTransportTest.kt`

**Interfaces:**
- Consumes: `ComputerOpponentRamp.forStrength` (Task 2).
- Produces: `fun applyStrength(strength: ComputerStrength)` on `ComputerOpponentTransport` — replaces its ramp with `ComputerOpponentRamp.forStrength(strength)` and restarts the timer at that ramp's baseline.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `applyStrength swaps to the new strength's baseline`() = runTest {
    val computer = ComputerOpponentTransport(scope = backgroundScope)
    computer.applyStrength(ComputerStrength.BEGINNER)
    assertEquals(9000L, computer.currentRampIntervalMsForTest())
}

@Test
fun `a strength applied once survives a later resetRamp, as Play Again triggers`() = runTest {
    val computer = ComputerOpponentTransport(scope = backgroundScope)
    computer.applyStrength(ComputerStrength.BEGINNER)
    val engine = GameEngine(computer, isHost = true, scope = this + Job())
    runCurrent()
    engine.submitCorrectAnswer() // tightens the ramp away from baseline
    runCurrent()

    computer.resetRamp() // what startMatch() calls on every match/rematch

    assertEquals(9000L, computer.currentRampIntervalMsForTest()) // back to BEGINNER's baseline, not HARD's
}
```

Add an `import com.mathtugofwar.app.domain.ComputerStrength` to the test file.

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.net.ComputerOpponentTransportTest"`
Expected: FAIL (compile error — `applyStrength` does not exist)

- [ ] **Step 3: Implement `applyStrength` in `ComputerOpponentTransport.kt`**

Change the constructor's `private val ramp: ComputerOpponentRamp = ComputerOpponentRamp()` to `private var ramp: ComputerOpponentRamp = ComputerOpponentRamp()`. Add, near `resetRamp()`:

```kotlin
/** Swaps to the ramp for [strength], replacing whatever was configured before, and restarts the timer at its baseline. */
fun applyStrength(strength: ComputerStrength) {
    ramp = ComputerOpponentRamp.forStrength(strength)
    resetRamp()
}
```

Add the matching import for `ComputerStrength`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.net.ComputerOpponentTransportTest"`
Expected: PASS (and the full existing suite in this file still passes — confirms the `val` → `var` change is safe)

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/net/ComputerOpponentTransport.kt app/src/test/java/com/mathtugofwar/app/net/ComputerOpponentTransportTest.kt
git commit -m "feat: let ComputerOpponentTransport apply a chosen strength"
```

---

### Task 4: `ComputerStrengthPickScreen`

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/strength/ComputerStrengthPickScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/strength/ComputerStrengthPickScreenTest.kt`

**Interfaces:**
- Consumes: `ComputerStrength` (Task 1).
- Produces: `@Composable fun ComputerStrengthPickScreen(onPicked: (ComputerStrength) -> Unit, onHome: () -> Unit = {})`. Test tags: `"strength-card-$strength"` per `ComputerStrength` entry, `"home-button"`. Heading text: exactly `"Choose the computer's strength"`.

- [ ] **Step 1: Write the failing tests**

```kotlin
package com.mathtugofwar.app.ui.strength

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.domain.ComputerStrength
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ComputerStrengthPickScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `three strengths are shown, and tapping one picks it immediately`() {
        var picked: ComputerStrength? = null
        composeRule.setContent { ComputerStrengthPickScreen(onPicked = { picked = it }) }
        ComputerStrength.entries.forEach { strength ->
            composeRule.onNodeWithTag("strength-card-$strength").assertExists()
        }
        composeRule.onNodeWithText("Confirm").assertDoesNotExist()
        composeRule.onNodeWithTag("strength-card-${ComputerStrength.INTERMEDIATE}").performClick()
        assertEquals(ComputerStrength.INTERMEDIATE, picked)
    }

    @Test
    fun `shows a heading distinct from the math-level screen's`() {
        composeRule.setContent { ComputerStrengthPickScreen(onPicked = {}) }
        composeRule.onNodeWithText("Choose the computer's strength").assertExists()
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent { ComputerStrengthPickScreen(onPicked = {}, onHome = { homeCount++ }) }
        composeRule.onNodeWithTag("home-button").performClick()
        assertEquals(1, homeCount)
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.strength.ComputerStrengthPickScreenTest"`
Expected: FAIL (compile error — `ComputerStrengthPickScreen` does not exist)

- [ ] **Step 3: Implement `ComputerStrengthPickScreen` in `app/src/main/java/com/mathtugofwar/app/ui/strength/ComputerStrengthPickScreen.kt`**

Copy `DifficultyPickScreen.kt`'s structure (package `com.mathtugofwar.app.ui.strength`; `JungleBackground`, a scrollable centered `Column`, one `WoodCard` per entry at `testTag("strength-card-$strength")`, a `HomeButton` at `testTag("home-button")`) but iterate `ComputerStrength.entries` instead of `DifficultyTier.entries`, drop the `"· ${tier.ageHint}"` line entirely (no equivalent field), and use the heading `"Choose the computer's strength"`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.strength.ComputerStrengthPickScreenTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/strength/ComputerStrengthPickScreen.kt app/src/test/java/com/mathtugofwar/app/ui/strength/ComputerStrengthPickScreenTest.kt
git commit -m "feat: add ComputerStrengthPickScreen"
```

---

### Task 5: Wire the Computer Strength pick into `Navigation.kt`

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/Navigation.kt`
- Modify: `app/src/test/java/com/mathtugofwar/app/NavigationTest.kt`

**Interfaces:**
- Consumes: `ComputerStrength` (Task 1), `ComputerOpponentTransport.applyStrength` (Task 3), `ComputerStrengthPickScreen` (Task 4).
- Produces: a new private `Screen.ComputerStrengthPick(val myAnimal: Animal, val myTier: DifficultyTier)` entry; solo play now routes `DifficultyPick -> ComputerStrengthPick -> (existing start-match handshake)`, two-player keeps `DifficultyPick -> (existing start-match handshake)` unchanged.

- [ ] **Step 1: Update existing NavigationTest solo-mode tests for the new screen**

Add `import com.mathtugofwar.app.domain.ComputerStrength` to `NavigationTest.kt`. In these three existing tests, insert `composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").performClick()` immediately after every `composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()` call that is reached via "Play vs Computer" (not via Host/Join pairing):
- `Play vs Computer skips pairing and reaches the game screen` (one insertion)
- `Choose New Team after a solo result does not hang on Waiting for opponent` (two insertions — the initial pick and the post-"Choose New Team" re-pick)
- `quitting a Play vs Computer match records Aborted against the computer bucket and leaves the Lobby usable` (one insertion)

- [ ] **Step 2: Run the updated tests to verify they still fail (screen not wired yet) and compile**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: the three updated tests FAIL (the newly-inserted `strength-card` node doesn't exist yet); everything else still PASSes

- [ ] **Step 3: Write the new failing tests covering this task's review-focus risks**

```kotlin
@Test
fun `Play vs Computer shows a Computer Strength screen, separate from the math-level screen`() {
    composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }
    composeRule.onNodeWithText("Play vs Computer").performClick()
    composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
    composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()

    ComputerStrength.entries.forEach { strength ->
        composeRule.onNodeWithTag("strength-card-$strength").assertExists()
    }
    composeRule.onNodeWithText("Choose your difficulty").assertDoesNotExist()
}

@Test
fun `a human-vs-human match never reaches a Computer Strength screen`() {
    val host = FakeConnectionTransport()
    val guest = FakeConnectionTransport()
    host.linkTo(guest)
    composeRule.setContent { MathTugOfWarApp(transport = host) }
    pairAsHostAndPick(host, guest)

    composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").assertDoesNotExist()
}

@Test
fun `Choose New Team after a solo match re-shows the Computer Strength screen`() {
    composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }
    composeRule.onNodeWithText("Play vs Computer").performClick()
    composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
    composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
    composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").performClick()
    winMatchByAnsweringOnKeypad()
    composeRule.onNodeWithText("Choose New Team").performClick()
    composeRule.onNodeWithTag("roster-card-${Animal.PENGUIN}").performClick()
    composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()

    composeRule.onNodeWithTag("strength-card-${ComputerStrength.HARD}").assertExists()
}

@Test
fun `Play Again in solo mode returns straight to a fresh match, without re-asking Computer Strength`() {
    composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }
    composeRule.onNodeWithText("Play vs Computer").performClick()
    composeRule.onNodeWithTag("roster-card-${Animal.FOX}").performClick()
    composeRule.onNodeWithTag("tier-card-${DifficultyTier.SPROUT}").performClick()
    composeRule.onNodeWithTag("strength-card-${ComputerStrength.BEGINNER}").performClick()
    winMatchByAnsweringOnKeypad()

    composeRule.onNodeWithText("Play Again").performClick()

    composeRule.onNodeWithTag("equation-text").assertExists()
    composeRule.onNodeWithTag("strength-card-${ComputerStrength.BEGINNER}").assertDoesNotExist()
}
```

- [ ] **Step 4: Run the new tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: FAIL (compile error until `ComputerStrength` is imported; then the solo-flow tests fail because the screen isn't reached and the human-vs-human test trivially passes since the tag never existed — leave it failing-by-intent at this point only in the sense that the suite as a whole isn't green yet)

- [ ] **Step 5: Implement the wiring in `Navigation.kt`**

Add to the `private sealed interface Screen` block (after `DifficultyPick`):

```kotlin
data class ComputerStrengthPick(val myAnimal: Animal, val myTier: DifficultyTier) : Screen
```

Change the existing `is Screen.DifficultyPick -> DifficultyPickScreen(...)` branch's `onPicked` body from directly calling `onLocalDifficultyPicked(current.myAnimal, tier)` to:

```kotlin
onPicked = { tier ->
    router.send(GameMessage.DifficultyPick(Side.HOST, tier))
    if (activeTransport is ComputerOpponentTransport) {
        screen = Screen.ComputerStrengthPick(current.myAnimal, tier)
    } else {
        onLocalDifficultyPicked(current.myAnimal, tier)
    }
},
```

Add a new `when` branch, placed after the `Screen.DifficultyPick` branch:

```kotlin
is Screen.ComputerStrengthPick -> ComputerStrengthPickScreen(
    onPicked = { strength ->
        (activeTransport as ComputerOpponentTransport).applyStrength(strength)
        onLocalDifficultyPicked(current.myAnimal, current.myTier)
    },
    onHome = ::backToLobby,
)
```

Add imports: `com.mathtugofwar.app.domain.ComputerStrength` and `com.mathtugofwar.app.ui.strength.ComputerStrengthPickScreen`.

- [ ] **Step 6: Run the full test file to verify everything passes**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: PASS (all tests, old and new)

- [ ] **Step 7: Run the full unit test suite to confirm no other regression**

Run: `./gradlew testDebugUnitTest`
Expected: PASS

- [ ] **Step 8: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/Navigation.kt app/src/test/java/com/mathtugofwar/app/NavigationTest.kt
git commit -m "feat: wire Computer Strength pick into Play vs Computer's flow"
```
