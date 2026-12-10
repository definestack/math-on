# How to Play / Help Screen Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a "How to Play" screen, reachable from Settings, explaining the happy path for both vs-Computer and vs-Friend play.

**Architecture:** One new static-content composable screen (`HelpScreen`) following the exact same shell every other screen uses (`JungleBackground` + scrollable `Column` + top-right `HomeButton` to the Lobby), wired into `SettingsScreen` (new button) and `Navigation.kt` (new `Screen.Help` entry) the same way `StatsScreen` already is.

**Tech Stack:** Kotlin, Jetpack Compose, JUnit + Robolectric + Compose UI Test (existing project stack, no new dependencies).

**Spec:** `docs/superpowers/specs/2026-12-10-help-screen-design.md`

## Global Constraints

- Happy-path only: no troubleshooting copy (denied permissions, Bluetooth/Wi-Fi off, failed start) — those are already shown inline on the Lobby when they happen.
- No changes to the actual Lobby/pairing flow — this screen only documents it.
- Must use the existing per-screen shell: `Box` containing `JungleBackground` + a `.verticalScroll` `Column`, with a top-right `HomeButton` that returns to the Lobby (same as every other screen — never "back to where you came from").
- Must use the existing navigation pattern: a new case in `Navigation.kt`'s `Screen` sealed interface, switched on in `MathTugOfWarApp`'s `when`.

## Review Focus

- `HelpScreen`'s Home button must call the same `backToLobby` the other screens use (wired at the `Navigation.kt` call site), not a screen-local "go back to Settings" — every other screen's Home button returns straight to the Lobby, and this one should be no different even though it's reached from inside Settings.
- The existing `SettingsScreenTest` cases (blank-username disables Save, Save calls `onSave` trimmed, Home calls `onHome`) must keep passing unmodified after the new button is added — the new button's text/tag must not collide with `onNodeWithText("Save")`/`"home-button"` lookups.
- The copy must match the actual flow in `LobbyScreen.kt`/`Navigation.kt`: only the host picks difficulty in a human-vs-human match (the guest sees `GuestDifficultyNotice` instead), and in Play vs Computer the human is always host and picks for themself — the vs-Friend copy must say "only the host picks the difficulty" rather than implying either player does.
- Long-content scrolling: the two sections' combined height is new, and the screen must remain scrollable to the bottom on a small/zoomed display, matching `StatsScreen`'s `verticalScroll` pattern — not just look fine on a tall preview.
- `Screen.Help` must carry no state (a `data object`, like `Screen.Stats`) since nothing is passed into it — a reviewer should check it wasn't modeled as a `data class` capturing something unneeded.

---

## Task 1: `HelpScreen` composable

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/help/HelpScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/help/HelpScreenTest.kt`

**Interfaces:**
- Produces: `@Composable fun HelpScreen(onHome: () -> Unit = {})` — the only public symbol later tasks use.

- [ ] **Step 1: Write the failing tests**

```kotlin
package com.mathtugofwar.app.ui.help

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HelpScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows a vs-Computer section and a vs-Friend section`() {
        composeRule.setContent { HelpScreen() }

        composeRule.onNodeWithText("Playing vs Computer").assertIsDisplayed()
        composeRule.onNodeWithText("Playing with a Friend").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the vs-Friend section explains Host Game, Join Game and the pairing code`() {
        composeRule.setContent { HelpScreen() }

        composeRule.onNodeWithText("Playing with a Friend").performScrollTo()
        composeRule.onNodeWithText(
            "One player taps \"Host Game\", the other taps \"Join Game\".",
            substring = true,
        ).assertIsDisplayed()
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent { HelpScreen(onHome = { homeCount++ }) }

        composeRule.onNodeWithTag("home-button").performClick()

        assertEquals(1, homeCount)
    }
}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.ui.help.HelpScreenTest"`
Expected: FAIL (compilation error — `HelpScreen` doesn't exist yet)

- [ ] **Step 3: Implement `HelpScreen` in `app/src/main/java/com/mathtugofwar/app/ui/help/HelpScreen.kt`**

Follow `SettingsScreen.kt`'s shell exactly: `Box(Modifier.fillMaxSize())` containing `JungleBackground(Modifier.fillMaxSize())`, then a `Column` with `.windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp).verticalScroll(rememberScrollState())`, title `Text("How to Play", style = MaterialTheme.typography.headlineSmall)`, then a `HomeButton(onClick = onHome, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).testTag("home-button"))` over the `Box`.

Two sections, each a `WoodenPlank(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp, elevation = 3.dp, seed = <distinct int per section>)` (from `com.mathtugofwar.app.ui.theme.WoodenPlank` — the non-selectable plank container `StatsScreen` already uses for its non-clickable cards) wrapping a `Column` of `Text`s, all with `color = PlankText` (no `LocalContentColor` is provided by `WoodenPlank`, so set it explicitly per `Text`, matching `StatsScreen`'s `StatLabelAndValue` pattern):

- Section 1, heading `Text("Playing vs Computer", color = PlankText, fontWeight = FontWeight.Bold)`, body:
  `"Pick your animal and a difficulty, then answer equations as fast as you can. Each correct answer pulls the rope toward your side -- first to pull it all the way wins!"`
- Section 2, heading `Text("Playing with a Friend", color = PlankText, fontWeight = FontWeight.Bold)`, body as six separate numbered `Text`s (own `Text` per line, not one wrapped paragraph, so the test above can match a specific line):
  1. `"1. Get both phones close together, with Bluetooth and Wi-Fi turned on."`
  2. `"2. One player taps \"Host Game\", the other taps \"Join Game\"."`
  3. `"3. The joining player picks their friend's name from the list that appears."`
  4. `"4. Both phones show a code -- check that it matches on both screens, then tap Connect."`
  5. `"5. Pick your animal. Only the host picks the difficulty, and it applies to both players."`
  6. `"6. Answer equations as fast as you can -- first to pull the rope all the way to their side wins!"`

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.ui.help.HelpScreenTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/help/HelpScreen.kt app/src/test/java/com/mathtugofwar/app/ui/help/HelpScreenTest.kt
git commit -m "Add HelpScreen explaining vs-Computer and vs-Friend play"
```

---

## Task 2: Wire Help into Settings and navigation

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/settings/SettingsScreen.kt`
- Modify: `app/src/main/java/com/mathtugofwar/app/Navigation.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/settings/SettingsScreenTest.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/NavigationTest.kt`

**Interfaces:**
- Consumes: `HelpScreen(onHome: () -> Unit = {})` from Task 1.
- Produces: `SettingsScreen`'s new `onHelp: () -> Unit = {}` parameter; `Navigation.kt`'s new `Screen.Help` case — nothing later depends on these beyond this task.

- [ ] **Step 1: Write the failing test for `SettingsScreen`**

Add to `SettingsScreenTest.kt`:

```kotlin
@Test
fun `the How to Play button calls onHelp`() {
    var helpCount = 0
    composeRule.setContent {
        SettingsScreen(currentUsername = "Fox 42", onSave = {}, onHelp = { helpCount++ })
    }
    composeRule.onNodeWithText("How to Play").performClick()
    assertEquals(1, helpCount)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.ui.settings.SettingsScreenTest"`
Expected: FAIL with "no value passed for parameter 'onHelp'" / compilation error

- [ ] **Step 3: Add the button to `SettingsScreen`**

In `app/src/main/java/com/mathtugofwar/app/ui/settings/SettingsScreen.kt`, add `onHelp: () -> Unit = {}` as a new parameter of `SettingsScreen` (after `onSave`, before `onHome`, matching `LobbyScreen`'s param-ordering convention of grouping callbacks by when they're used). Add a second `PlankButton` right after the existing Save button, inside the same `Column`:

```kotlin
PlankButton(
    onClick = onHelp,
    modifier = Modifier.fillMaxWidth(),
) {
    Text("How to Play")
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.ui.settings.SettingsScreenTest"`
Expected: PASS (all `SettingsScreenTest` cases, including the three pre-existing ones)

- [ ] **Step 5: Write the failing full-flow test in `NavigationTest`**

Add alongside the existing `` `the Lobby's Settings button reaches Settings...` `` test:

```kotlin
@Test
fun `the Settings screen's How to Play button reaches Help, and its Home button returns to the Lobby`() {
    composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

    composeRule.onNodeWithText("Settings").performScrollTo().performClick()
    composeRule.onNodeWithText("How to Play").performScrollTo().performClick()
    composeRule.onNodeWithText("Playing with a Friend").assertExists()
    composeRule.onNodeWithTag("home-button").performClick()

    composeRule.onNodeWithText("Host Game").assertExists()
}
```

- [ ] **Step 6: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: FAIL (compilation error — `Screen.Help` doesn't exist yet / `SettingsScreen` call site in `Navigation.kt` doesn't pass `onHelp`)

- [ ] **Step 7: Wire `Screen.Help` into `Navigation.kt`**

In the `Screen` sealed interface (`Navigation.kt`, next to `data object Settings : Screen`), add:

```kotlin
data object Help : Screen
```

In the `Screen.Settings ->` branch of `MathTugOfWarApp`'s `when`, add `onHelp = { screen = Screen.Help },` to the `SettingsScreen(...)` call. Add a new branch, placed next to `Screen.Settings`'s:

```kotlin
Screen.Help -> HelpScreen(onHome = ::backToLobby)
```

Add the import `com.mathtugofwar.app.ui.help.HelpScreen` alongside the other `ui.*` screen imports at the top of the file.

- [ ] **Step 8: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: PASS

- [ ] **Step 9: Run the full unit test suite**

Run: `./gradlew :app:testDebugUnitTest`
Expected: PASS (no regressions)

- [ ] **Step 10: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/settings/SettingsScreen.kt app/src/main/java/com/mathtugofwar/app/Navigation.kt app/src/test/java/com/mathtugofwar/app/ui/settings/SettingsScreenTest.kt app/src/test/java/com/mathtugofwar/app/NavigationTest.kt
git commit -m "Wire a How to Play button from Settings to the new Help screen"
```
