# UI Theme Cleanup Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Close out GitHub issues #6, #7, #8, #9 — the app's forest/wood visual language is applied consistently edge-to-edge on every screen, the Lobby/Result/Difficulty screens are vertically centered instead of top-pinned, the difficulty picker reads as a jungle scene with a vertical list, and the product is renamed "Math-On" with a custom jungle-themed splash screen.

**Architecture:** Pure Compose UI changes layered on the existing screen/Navigation structure. No domain or networking changes. A new `JungleBackground` composable (denser canopy than the existing flat `ForestBackground`) is introduced once and reused by the difficulty screen and the new splash screen. `PlankButton` gains an optional accent-color override so the keypad's submit key can keep its green accent while adopting the wood-plank look.

**Tech Stack:** Kotlin, Jetpack Compose (Material3), JUnit4 + Robolectric + Compose UI testing (existing pattern in `app/src/test`).

**Spec:** GitHub issues #6, #7, #8, #9 on this repo (see issue bodies for full text; summarized per task below).

## Global Constraints

- Only user-visible strings are renamed to "Math-On" (`strings.xml` `app_name`, the Settings-path mention in `LobbyScreen.kt`'s permission message, and the new splash banner). Package name (`com.mathtugofwar.app`), `applicationId`, `rootProject.name`, Kotlin identifiers (`MathTugOfWarApp`, `MathTugOfWarTheme`, etc.), the Nearby `NEARBY_SERVICE_ID` string, and historical docs under `docs/adr/` and `docs/superpowers/` are NOT touched — out of scope and risky to rename.
- `RosterPickScreen.kt`'s deeper jungle-theme/layout rewrite is issue #5's job (tracked in a separate PR, alongside #12). This plan only gives it the same one-line safe-area-insets fix everything else gets, so it isn't left regressed between PRs.
- No new runtime dependencies. Everything uses Canvas/Compose primitives already in use (see `ForestBackground`, `CritterCanvas.kt`).
- The splash screen is a Compose screen shown first by `MathTugOfWarApp`, not an `androidx.core.splashscreen` replacement — `installSplashScreen()` stays in `MainActivity` (it only covers the cold-start gap before any Compose frame draws) and is unaffected.

## Review Focus

- The difficulty-screen rewrite must not break the existing `tier-card-$tier` test tags or the Confirm-gating behavior that `NavigationTest`'s full-flow test depends on.
- Moving safe-area insets from `Navigation.kt`'s root `Box` onto each screen's content layer must not leave any screen's buttons/text rendering under the status or navigation bar — every screen needs its own `windowInsetsPadding(WindowInsets.safeDrawing)` on the content, not just the background removed.
- The splash screen's auto-advance-to-Lobby timer must fire exactly once and must not re-fire or get stuck if `MathTugOfWarApp` recomposes for an unrelated reason while it's showing.
- Renaming `app_name` and the permission message must not break `LobbyScreenTest`'s `` `denied Nearby permissions are explained and nothing starts` `` test, which matches the word "permission" case-insensitively as a substring — the new copy must still contain it.
- `PlankButton`'s new optional accent-color parameter must default to today's exact colors, so every existing caller (Lobby, Result, Difficulty, Roster, Waiting buttons) renders unchanged — only the keypad's submit key opts into a different accent.

---

### Task 1: Edge-to-edge backgrounds with per-screen safe-area insets (#9, gap 2)

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/Navigation.kt` (root `Box`, ~line 261)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt` (content `Column`, ~line 136)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/roster/RosterPickScreen.kt` (content `Column`, ~line 61)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/difficulty/DifficultyPickScreen.kt` (content `Column`, ~line 49)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/waiting/WaitingForOpponentScreen.kt` (content `Column`, ~line 41)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt` (content `Column`, ~line 135)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/result/ResultScreen.kt` (content `Column`, ~line 57)

**Interfaces:** No new public signatures. Every screen composable's parameters are unchanged.

- [ ] **Step 1: Remove the root inset padding in `Navigation.kt`**

Change the root `Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing))` to `Box(modifier = Modifier.fillMaxSize())`. Remove the now-unused `WindowInsets`/`windowInsetsPadding`/`safeDrawing` imports if no longer referenced in this file.

- [ ] **Step 2: Add safe-area insets to each screen's content layer**

In each of the six files listed above, add `.windowInsetsPadding(WindowInsets.safeDrawing)` to the content `Column`'s modifier chain, applied *before* (outside) its existing `.padding(...)` — e.g. `Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)` — so the background (`ForestBackground`/`Canvas`, drawn on a sibling that fills the outer `Box`) stays full-bleed while the buttons/text get both the system inset and their existing visual padding. Add the `androidx.compose.foundation.layout.WindowInsets` and `androidx.compose.foundation.layout.windowInsetsPadding`/`safeDrawing` imports to each file that needs them.

- [ ] **Step 3: Run the existing screen test suites to confirm nothing broke**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.*" --tests "com.mathtugofwar.app.NavigationTest"`
Expected: PASS (these are layout-structure changes only; no existing assertion depends on exact pixel padding).

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/Navigation.kt app/src/main/java/com/mathtugofwar/app/ui
git commit -m "fix: move safe-area insets from the root box to each screen's content"
```

---

### Task 2: Wood-plank styled keypad (#9, gap 1)

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/theme/WoodPalette.kt` (`PlankButton`, ~line 114)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt` (`Keypad`/`KeypadKey`, ~line 335)
- Test: `app/src/test/java/com/mathtugofwar/app/ui/theme/WoodPaletteTest.kt`

**Interfaces:**
- Produces: `PlankButton(onClick, modifier, enabled, accentTop: Color = PlankLight, accentBottom: Color = PlankDark, content)` — existing callers that don't pass `accentTop`/`accentBottom` are unaffected.

- [ ] **Step 1: Write the failing test for the new parameter's default**

```kotlin
@Test
fun `PlankButton without an accent override keeps the default plank gradient colors`() {
    // Smoke-checks the new optional params exist and don't change the no-arg call site's content.
    composeRule.setContent { PlankButton(onClick = {}) { Text("Go") } }
    composeRule.onNodeWithText("Go").assertExists()
}

@Test
fun `PlankButton accepts an accent color override for its gradient`() {
    var clicked = false
    composeRule.setContent {
        PlankButton(onClick = { clicked = true }, accentTop = Color.Green, accentBottom = Color.Blue) {
            Text("OK")
        }
    }
    composeRule.onNodeWithText("OK").performClick()
    assertTrue(clicked)
}
```

- [ ] **Step 2: Run the tests to verify they fail to compile (parameters don't exist yet)**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.theme.WoodPaletteTest"`
Expected: FAIL (compile error: no parameter `accentTop`/`accentBottom`)

- [ ] **Step 3: Add `accentTop`/`accentBottom` parameters to `PlankButton`**

Add `accentTop: Color = PlankLight, accentBottom: Color = PlankDark` to `PlankButton`'s signature (after `enabled`, before `content`), and use them in place of the hard-coded `PlankLight`/`PlankDark` in the `Brush.verticalGradient` call.

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.theme.WoodPaletteTest"`
Expected: PASS

- [ ] **Step 5: Replace `GameScreen.kt`'s flat `KeypadKey` button with `PlankButton`**

Change `KeypadKey` to call `PlankButton(onClick = onClick, modifier = modifier.weight(1f).height(KEY_HEIGHT).testTag(tag), accentTop = accentTop, accentBottom = accentBottom) { Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold) }`, replacing its current `Button`/`ButtonColors` parameter with `accentTop: Color, accentBottom: Color` passed through from `Keypad`. In `Keypad`, digit/backspace keys keep today's `PlankLight`/`PlankDark` (the defaults, so they can be omitted), and the submit key passes `accentTop = HostTeamColor, accentBottom = HostTeamColor` so it keeps its green accent. Remove the now-unused `Button`, `ButtonColors`, `ButtonDefaults` imports if nothing else in the file needs them (`ButtonDefaults.ContentPadding` is still used inside `PlankButton` itself, in `WoodPalette.kt`, not here).

- [ ] **Step 6: Run `GameScreenTest` to confirm the keypad still works**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.game.GameScreenTest"`
Expected: PASS

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/theme/WoodPalette.kt app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt app/src/test/java/com/mathtugofwar/app/ui/theme/WoodPaletteTest.kt
git commit -m "fix: style the keypad with the wood-plank theme instead of flat Material buttons"
```

---

### Task 3: Vertically center Lobby and Result screens (#8)

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt` (content `Column`, ~line 136)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/result/ResultScreen.kt` (content `Column`, ~line 57)
- Test: `app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/result/ResultScreenTest.kt`

**Interfaces:** No signature changes.

- [ ] **Step 1: Write the failing centering tests**

In `LobbyScreenTest.kt`:
```kotlin
@Test
fun `content is vertically centered, not pinned to the top`() {
    composeRule.setContent { LobbyScreen(transport = FakeConnectionTransport()) {} }
    val rootHeight = composeRule.onRoot().fetchSemanticsNode().size.height
    val buttonTop = composeRule.onNodeWithText("Host Game").fetchSemanticsNode().boundsInRoot.top
    assertTrue(buttonTop > rootHeight / 4)
}
```
In `ResultScreenTest.kt`:
```kotlin
@Test
fun `content is vertically centered, not pinned to the top`() {
    composeRule.setContent {
        ResultScreen(didWin = false, teamName = "2", animal = Animal.PENGUIN, onPlayAgain = {}, onChooseNewTeam = {})
    }
    val rootHeight = composeRule.onRoot().fetchSemanticsNode().size.height
    val bannerTop = composeRule.onNodeWithText("Good game! So close, Team 2").fetchSemanticsNode().boundsInRoot.top
    assertTrue(bannerTop > rootHeight / 4)
}
```
(Add `import androidx.compose.ui.test.onRoot` and `import org.junit.Assert.assertTrue` to each file as needed.)

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.lobby.LobbyScreenTest" --tests "com.mathtugofwar.app.ui.result.ResultScreenTest"`
Expected: FAIL (both top-pinned today, so `buttonTop`/`bannerTop` is near 0)

- [ ] **Step 3: Center `LobbyScreen`'s content `Column`**

Change its modifier to `Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)` (folding in Task 1's insets change if not already applied) and add `verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)`, matching `WaitingForOpponentScreen`'s pattern. Add the `Arrangement`/`Alignment` imports if missing.

- [ ] **Step 4: Center `ResultScreen`'s content `Column`**

Same change: `Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp)` plus `verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)` (keep `horizontalAlignment = Alignment.CenterHorizontally`, already present).

- [ ] **Step 5: Run the tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.lobby.LobbyScreenTest" --tests "com.mathtugofwar.app.ui.result.ResultScreenTest"`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt app/src/main/java/com/mathtugofwar/app/ui/result/ResultScreen.kt app/src/test/java/com/mathtugofwar/app/ui/lobby/LobbyScreenTest.kt app/src/test/java/com/mathtugofwar/app/ui/result/ResultScreenTest.kt
git commit -m "fix: vertically center the Lobby and Result screens"
```

---

### Task 4: Shared `JungleBackground` composable

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/theme/JungleBackground.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/theme/JungleBackgroundTest.kt`

**Interfaces:**
- Produces: `@Composable fun JungleBackground(modifier: Modifier = Modifier)` — a drop-in replacement for `ForestBackground` with denser foliage/vine texture, same usage pattern (`JungleBackground(modifier = Modifier.fillMaxSize())`).

- [ ] **Step 1: Write the failing smoke test**

```kotlin
package com.mathtugofwar.app.ui.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class JungleBackgroundTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `renders without throwing and fills its container`() {
        composeRule.setContent { JungleBackground(modifier = Modifier.fillMaxSize()) }
        composeRule.onRoot().assertExists()
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.theme.JungleBackgroundTest"`
Expected: FAIL (unresolved reference `JungleBackground`)

- [ ] **Step 3: Implement `JungleBackground`**

Build it the same way `ForestBackground` is built (sky/ground gradient `Canvas` + corner `drawCanopy` calls), but denser: more `drawCanopy` clusters (e.g. all four corners plus a thin band along the top edge, not just the two top corners) and 1-2 simple vine strokes (`drawLine` with `RopeColor` or a leaf-green, a few curved `Path`s hanging from the canopy) so the scene reads as a fuller jungle than the flat two-corner `ForestBackground`. Reuse the existing leaf-color palette (`Color(0xFF2F5D2A)`, `Color(0xFF3E7D44)`, `Color(0xFF4F8F4A)`) for visual consistency with `ForestBackground`.

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.theme.JungleBackgroundTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/theme/JungleBackground.kt app/src/test/java/com/mathtugofwar/app/ui/theme/JungleBackgroundTest.kt
git commit -m "feat: add a denser JungleBackground for the difficulty and splash screens"
```

---

### Task 5: Difficulty screen — vertical list, centering, heading, jungle theme (#6)

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/difficulty/DifficultyPickScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/difficulty/DifficultyPickScreenTest.kt`

**Interfaces:** No signature change (`DifficultyPickScreen(onPicked: (DifficultyTier) -> Unit)` unchanged). Consumes `JungleBackground` from Task 4.

- [ ] **Step 1: Extend the failing test for the new heading and vertical layout**

```kotlin
@Test
fun `shows a heading explaining the screen's purpose`() {
    composeRule.setContent { DifficultyPickScreen(onPicked = {}) }
    composeRule.onNodeWithText("Choose your difficulty").assertExists()
}

@Test
fun `tiers are stacked vertically, one per row`() {
    composeRule.setContent { DifficultyPickScreen(onPicked = {}) }
    val tops = DifficultyTier.entries.map {
        composeRule.onNodeWithTag("tier-card-$it").fetchSemanticsNode().boundsInRoot.top
    }
    assertEquals(tops, tops.sorted())
    assertTrue(tops.toSet().size == tops.size) // every row at a distinct vertical position
}

@Test
fun `content is vertically centered, not pinned to the top`() {
    composeRule.setContent { DifficultyPickScreen(onPicked = {}) }
    val rootHeight = composeRule.onRoot().fetchSemanticsNode().size.height
    val headingTop = composeRule.onNodeWithText("Choose your difficulty").fetchSemanticsNode().boundsInRoot.top
    assertTrue(headingTop > rootHeight / 6)
}
```
(Add `onRoot`, `assertEquals`, `assertTrue` imports as needed.)

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.difficulty.DifficultyPickScreenTest"`
Expected: FAIL (no heading text exists yet; cards are laid out in a `Row`, not stacked)

- [ ] **Step 3: Rewrite the layout**

- Replace `ForestBackground` with `JungleBackground`.
- Replace the single `Row` of `DifficultyTier.entries` with a `Column` (`verticalArrangement = Arrangement.spacedBy(8.dp)`), one `WoodCard` per tier, each `Modifier.fillMaxWidth().height(64.dp).testTag("tier-card-$tier")` with its `emoji`/`displayName`/`ageHint` laid out in a `Row` inside the card instead of a `Column` (so the card reads left-to-right now that it's full width).
- Add `Text("Choose your difficulty", style = MaterialTheme.typography.headlineSmall)` above the tier list.
- Drop `verticalScroll`/`rememberScrollState` (no longer needed — four 64.dp rows plus heading and button comfortably fit without scrolling) and the now-unused `CARD_WIDTH` constant and its explanatory comment (the Row/weight/aspectRatio pitfall it guards against doesn't apply to a `Column` of fixed-height rows).
- Wrap the whole content `Column` in `Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)` with `verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)` (same pattern as Task 1/3), containing the heading, the tier-list Column, and the Confirm button.

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.difficulty.DifficultyPickScreenTest"`
Expected: PASS

- [ ] **Step 5: Run `NavigationTest` to confirm the full-flow test still reaches the game screen**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/difficulty/DifficultyPickScreen.kt app/src/test/java/com/mathtugofwar/app/ui/difficulty/DifficultyPickScreenTest.kt
git commit -m "fix: difficulty screen is a centered vertical list with a heading and jungle background"
```

---

### Task 6: Rename the product to "Math-On" (#7, part 1)

**Files:**
- Modify: `app/src/main/res/values/strings.xml`
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt` (`PERMISSION_DENIED_MESSAGE`, ~line 32)

**Interfaces:** No signature changes.

- [ ] **Step 1: Update `strings.xml`**

Change `<string name="app_name">Math Tug-of-War</string>` to `<string name="app_name">Math-On</string>`.

- [ ] **Step 2: Update the permission-denied copy**

Change `PERMISSION_DENIED_MESSAGE`'s `"...Settings > Apps > Math Tug-of-War > Permissions."` to `"...Settings > Apps > Math-On > Permissions."`.

- [ ] **Step 3: Run `LobbyScreenTest` to confirm the substring match on "permission" still passes**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.lobby.LobbyScreenTest"`
Expected: PASS

- [ ] **Step 4: Commit**

```bash
git add app/src/main/res/values/strings.xml app/src/main/java/com/mathtugofwar/app/ui/lobby/LobbyScreen.kt
git commit -m "fix: rename the product to Math-On in user-visible strings"
```

---

### Task 7: Custom jungle-themed splash screen (#7, part 2)

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/splash/SplashScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/splash/SplashScreenTest.kt`
- Modify: `app/src/main/java/com/mathtugofwar/app/Navigation.kt` (`Screen` sealed interface and the `when` in `MathTugOfWarApp`, ~lines 52, 129, 262)
- Test: `app/src/test/java/com/mathtugofwar/app/NavigationTest.kt`

**Interfaces:**
- Produces: `@Composable fun SplashScreen(modifier: Modifier = Modifier)` — renders `JungleBackground`, all seven `Animal` critters (via the existing `Critter`/`critterShapeFor`), and a "Math-On" banner hanging between two poles. No callback parameters; it is purely decorative and carries a `testTag("splash-screen")` on its root.
- Consumes: `Screen.Splash` (new `data object` in `Navigation.kt`'s private `Screen` sealed interface), shown first and auto-advancing to `Screen.Lobby` after a fixed delay.

- [ ] **Step 1: Write the failing `SplashScreenTest`**

```kotlin
package com.mathtugofwar.app.ui.splash

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SplashScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows the Math-On banner and all seven critters`() {
        composeRule.setContent { SplashScreen() }
        composeRule.onNodeWithTag("splash-screen").assertExists()
        composeRule.onNodeWithText("Math-On").assertExists()
        com.mathtugofwar.app.domain.Animal.entries.forEach {
            composeRule.onNodeWithTag("splash-critter-$it").assertExists()
        }
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.splash.SplashScreenTest"`
Expected: FAIL (unresolved reference `SplashScreen`)

- [ ] **Step 3: Implement `SplashScreen`**

`Box(modifier.fillMaxSize().testTag("splash-screen"))` containing: `JungleBackground(Modifier.fillMaxSize())`; a `Row` near the bottom with one `Critter(critterShapeFor(animal, teamColor = <a fixed neutral/celebratory color>), modifier = Modifier.size(48.dp).testTag("splash-critter-$animal"))` per `Animal.entries` value; and, above the critters, a banner built like `FlagMarker`/the rope-scene poles in `GameScreen.kt` — two short vertical `PoleColor` rects (the "trees") near the left/right edges with a sagging rope/`Path` between them (reuse the quadratic-sag look), and a `PlankPanel`-style plank centered on that rope containing `Text("Math-On", ...)`.

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.splash.SplashScreenTest"`
Expected: PASS

- [ ] **Step 5: Write the failing `NavigationTest` case for the splash-to-lobby transition**

```kotlin
@Test
fun `the app shows the splash screen first, then advances to the Lobby on its own`() {
    composeRule.mainClock.autoAdvance = false
    composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

    composeRule.onNodeWithTag("splash-screen").assertExists()
    composeRule.onNodeWithText("Host Game").assertDoesNotExist()

    composeRule.mainClock.advanceTimeBy(SPLASH_DURATION_MS)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("splash-screen").assertDoesNotExist()
    composeRule.onNodeWithText("Host Game").assertExists()
}
```
(`SPLASH_DURATION_MS` is the constant defined in Step 6 below — import it from `com.mathtugofwar.app` if top-level, or reference `com.mathtugofwar.app.SPLASH_DURATION_MS`.)

- [ ] **Step 6: Run the test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: FAIL (no splash screen shown yet; `Screen.Splash` doesn't exist)

- [ ] **Step 7: Wire `Screen.Splash` into `Navigation.kt`**

Add `data object Splash : Screen` to the sealed interface (first entry). Add `private const val SPLASH_DURATION_MS = 1500L` at file scope. Change the initial state to `var screen by remember { mutableStateOf<Screen>(Screen.Splash) }`. Add, near the other top-level `LaunchedEffect`s in `MathTugOfWarApp`: `LaunchedEffect(Unit) { delay(SPLASH_DURATION_MS); if (screen == Screen.Splash) screen = Screen.Lobby }`. Add `Screen.Splash -> SplashScreen()` as the first branch of the `when (val current = screen)`. Add the `kotlinx.coroutines.delay` import.

- [ ] **Step 8: Run the tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest" --tests "com.mathtugofwar.app.ui.splash.SplashScreenTest"`
Expected: PASS

- [ ] **Step 9: Run the full test suite**

Run: `./gradlew testDebugUnitTest`
Expected: PASS (all tests, including the other `NavigationTest` cases, which call `composeRule.waitForIdle()`/perform real UI actions after `setContent` and so run past the splash's 1500ms real-time delay under Compose's default auto-advancing test clock)

- [ ] **Step 10: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/Navigation.kt app/src/main/java/com/mathtugofwar/app/ui/splash/SplashScreen.kt app/src/test/java/com/mathtugofwar/app/ui/splash/SplashScreenTest.kt app/src/test/java/com/mathtugofwar/app/NavigationTest.kt
git commit -m "feat: add a custom jungle-themed Math-On splash screen"
```
