# Define Stack About Screen Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give "Define Stack" a visible, in-app credit by adding an "About" entry to the Settings screen that opens a new About screen showing the app name, tagline, version, and the Define Stack credit.

**Architecture:** Mirror the existing Settings → Help pattern exactly: a new stateless `AboutScreen` composable (same shape as `HelpScreen`), a new `onAbout` callback and button on `SettingsScreen` (same shape as `onHelp`/"How to Play"), and a new `Screen.About` case in `Navigation.kt` wired the same way `Screen.Help` is.

**Tech Stack:** Kotlin, Jetpack Compose (Material3), JUnit4 + Robolectric + Compose UI testing (existing project conventions — no new dependencies).

**Spec:** This plan's design was agreed inline in conversation (no separate design-doc file was written — the brainstorming skill's "small change" path). Summary: Option B from the brainstorm — a dedicated About screen reachable from Settings via an "About" button, not a footer line bolted onto Settings itself.

## Global Constraints

- App name shown: "Math-On". Tagline shown: "Jungle Math Adventure". Credit shown: "Define Stack" (label "Made by" above it).
- Version shown must read `BuildConfig.VERSION_NAME` (currently `"0.1.0"`, set in `app/build.gradle.kts`) — never a second hardcoded copy of the version string.
- No links out, no licenses/legal content, no splash-screen changes (explicit non-goals from the brainstorm).
- `AboutScreen` is stateless and takes no username/store dependency — it only needs `onHome`.
- Follow the existing screen skeleton used by `HelpScreen`/`SettingsScreen`: `JungleBackground` background, `Column` with `.windowInsetsPadding(WindowInsets.safeDrawing)` and `.verticalScroll(rememberScrollState())`, and a `HomeButton` top-end with `testTag("home-button")`.
- `onHome` on `AboutScreen` goes straight to the Lobby (`::backToLobby` in `Navigation.kt`), the same as every other screen's Home button — never "back one screen."
- Reuse existing theme components (`PlankButton`, `WoodenPlank`, `PlankText`) rather than introducing new styling primitives.

## Review Focus

- Version drift: if the version text were a second hardcoded literal instead of reading `BuildConfig.VERSION_NAME`, it would silently go stale the next time `versionName` is bumped. Task 1's test asserts against `BuildConfig.VERSION_NAME` itself, not a copied literal.
- Home-button semantics: a reasonable implementer could wire `onHome` to pop back to Settings instead of the Lobby, inconsistent with every other screen. Task 3's navigation test asserts Home from About lands on the Lobby (`"Host Game"` visible), matching the existing Help/Stats nav tests.
- Regression on the existing Settings screen: adding a third button must not change the enabled/disabled behavior of Save or break the How to Play button. Task 2's step re-runs the full existing `SettingsScreenTest` suite (not just the new test) to confirm no regression.

---

## Task 1: AboutScreen composable

**Files:**
- Modify: `app/build.gradle.kts` (enable `buildConfig` so `BuildConfig.VERSION_NAME` is generated)
- Create: `app/src/main/java/com/mathtugofwar/app/ui/about/AboutScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/about/AboutScreenTest.kt`

**Interfaces:**
- Produces: `@Composable fun AboutScreen(onHome: () -> Unit = {})` — used by Task 3 (`Navigation.kt`).

- [ ] **Step 1: Enable BuildConfig generation**

In `app/build.gradle.kts`, inside the existing `buildFeatures { compose = true }` block, add `buildConfig = true`.

- [ ] **Step 2: Write the failing tests**

```kotlin
package com.mathtugofwar.app.ui.about

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AboutScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows the app name, tagline and real version`() {
        composeRule.setContent { AboutScreen() }

        composeRule.onNodeWithText("Math-On").assertIsDisplayed()
        composeRule.onNodeWithText("Jungle Math Adventure").assertIsDisplayed()
        composeRule.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
    }

    @Test
    fun `shows the Define Stack credit`() {
        composeRule.setContent { AboutScreen() }

        composeRule.onNodeWithText("Made by").assertIsDisplayed()
        composeRule.onNodeWithText("Define Stack").assertIsDisplayed()
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent { AboutScreen(onHome = { homeCount++ }) }

        composeRule.onNodeWithTag("home-button").performClick()

        assertEquals(1, homeCount)
    }
}
```

- [ ] **Step 3: Run tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.about.AboutScreenTest"`
Expected: FAIL (compilation error — `AboutScreen` doesn't exist yet)

- [ ] **Step 4: Implement `AboutScreen` in `app/src/main/java/com/mathtugofwar/app/ui/about/AboutScreen.kt`**

Mirror `HelpScreen`'s skeleton exactly: `Box(fillMaxSize)` with `JungleBackground`, a `Column` (`fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp).verticalScroll(rememberScrollState())`), and a `HomeButton(onClick = onHome, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).testTag("home-button"))`.

Column content, top to bottom:
- `Text("About", style = MaterialTheme.typography.headlineSmall)`
- `Text("Math-On", ...)` — app name, prominent (e.g. `titleLarge`)
- `Text("Jungle Math Adventure", ...)` — tagline, smaller/muted
- `Text("Version ${BuildConfig.VERSION_NAME}", ...)` — small/muted
- A `WoodenPlank` (same component `HelpScreen`'s cards use) containing, in a `Column`: `Text("Made by", ...)`, `Text("Define Stack", ...)` (bold/larger), and a short blurb line, e.g. `Text("Built for kids who love math and jungle critters.", ...)`.

Import `com.mathtugofwar.app.BuildConfig`.

- [ ] **Step 5: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.about.AboutScreenTest"`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add app/build.gradle.kts app/src/main/java/com/mathtugofwar/app/ui/about/AboutScreen.kt app/src/test/java/com/mathtugofwar/app/ui/about/AboutScreenTest.kt
git commit -m "feat: add the About screen with the Define Stack credit"
```

---

## Task 2: Settings gets an "About" button

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/settings/SettingsScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/settings/SettingsScreenTest.kt`

**Interfaces:**
- Consumes: nothing new from Task 1 (the button only calls a callback; `AboutScreen` itself is wired in Task 3).
- Produces: `SettingsScreen(..., onAbout: () -> Unit = {}, ...)` — used by Task 3 (`Navigation.kt`).

- [ ] **Step 1: Write the failing test**

Add to `SettingsScreenTest.kt`:

```kotlin
    @Test
    fun `the About button calls onAbout`() {
        var aboutCount = 0
        composeRule.setContent {
            SettingsScreen(currentUsername = "Fox 42", onSave = {}, onAbout = { aboutCount++ })
        }
        composeRule.onNodeWithText("About").performClick()
        assertEquals(1, aboutCount)
    }
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.settings.SettingsScreenTest"`
Expected: FAIL (`onAbout` parameter doesn't exist — compilation error)

- [ ] **Step 3: Add the `onAbout` parameter and button to `SettingsScreen`**

Add `onAbout: () -> Unit = {}` as a new parameter of `SettingsScreen` (same default-empty-lambda style as `onHelp`/`onHome`). Add a second `PlankButton` directly below the existing "How to Play" button, same `modifier = Modifier.fillMaxWidth()`, `onClick = onAbout`, label `Text("About")`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.settings.SettingsScreenTest"`
Expected: PASS, all tests in the class (not just the new one) — confirms the new button doesn't regress Save or How to Play.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/settings/SettingsScreen.kt app/src/test/java/com/mathtugofwar/app/ui/settings/SettingsScreenTest.kt
git commit -m "feat: add an About button to the Settings screen"
```

---

## Task 3: Wire About into navigation

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/Navigation.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/NavigationTest.kt`

**Interfaces:**
- Consumes: `AboutScreen(onHome: () -> Unit = {})` (Task 1), `SettingsScreen(..., onAbout: () -> Unit = {}, ...)` (Task 2).

- [ ] **Step 1: Write the failing test**

Add to `NavigationTest.kt`, alongside the existing `` `the Settings screen's How to Play button reaches Help...` `` test:

```kotlin
    @Test
    fun `the Settings screen's About button reaches About, and its Home button returns to the Lobby`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

        composeRule.onNodeWithText("Settings").performScrollTo().performClick()
        composeRule.onNodeWithText("About").performScrollTo().performClick()
        composeRule.onNodeWithText("Define Stack").assertExists()
        composeRule.onNodeWithTag("home-button").performClick()

        composeRule.onNodeWithText("Host Game").assertExists()
    }
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: FAIL (no route to an About screen yet — the "About" button has no effect, so `"Define Stack"` is never shown)

- [ ] **Step 3: Add `Screen.About` and wire it in `Navigation.kt`**

- Add `data object About : Screen` to the `Screen` sealed interface, next to `data object Help : Screen`.
- Import `com.mathtugofwar.app.ui.about.AboutScreen`.
- On the existing `Screen.Settings -> SettingsScreen(...)` call, add `onAbout = { screen = Screen.About },`.
- Add a new branch: `Screen.About -> AboutScreen(onHome = ::backToLobby)`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: PASS

- [ ] **Step 5: Run the full test suite**

Run: `./gradlew testDebugUnitTest`
Expected: PASS (no regressions anywhere else)

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/Navigation.kt app/src/test/java/com/mathtugofwar/app/NavigationTest.kt
git commit -m "feat: wire the About screen into navigation from Settings"
```
