# Privacy Policy Screen Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a native, offline "Privacy Policy" screen reachable from Settings, matching the existing About/Help screens.

**Architecture:** One new Compose screen (`PrivacyPolicyScreen`) styled like `HelpScreen` (jungle background, scrollable column of `WoodenPlank` cards, `HomeButton`), added to `SettingsScreen`'s button list and to the `Navigation.kt` screen enum/router the same way `Help`/`About` already are.

**Tech Stack:** Kotlin, Jetpack Compose (Material3), JUnit4 + Robolectric + Compose UI testing (existing project stack, no new dependencies).

**Spec:** docs/superpowers/specs/2026-12-13-privacy-policy-screen-design.md

## Global Constraints

- No network access anywhere in this feature — the screen renders bundled text only (per the spec's anti-goal).
- No new external link from inside the app to the hosted copy (Approach C was explicitly rejected in the spec).
- Match existing visual/test patterns exactly: `JungleBackground`, `WoodenPlank` cards, `HomeButton` with `testTag("home-button")`, `onHome: () -> Unit = {}` signature (see `HelpScreen.kt`, `AboutScreen.kt`).
- Wording is sourced from `docs/privacy-policy.md`, condensed for mobile cards (exact card copy is pinned in Task 1 below).

## Review Focus

- A Settings screen with a long username and the new third button stacked below "About" must still render without clipping or overlapping buttons — covered by reusing the existing scrollable `Column` layout (no new test needed; same container as "Help"/"About").
- The new screen must be reachable and return to the Lobby correctly even when opened directly from a fresh `Screen.Lobby` state (not just mid-match) — covered by Task 3's `NavigationTest` case, mirroring the existing About/Help navigation tests.
- Card text must not silently drop a section of the real policy (e.g. losing the Nearby Connections permissions explanation, which is the part most likely to matter to a parent) — covered by Task 1's content tests asserting each section's key sentence is displayed.
- The screen must scroll to reveal every card on a small screen, not just the first — covered by Task 1 using `performScrollTo()` before asserting later cards, mirroring `HelpScreenTest`'s pattern for its second card.
- Tapping "Privacy Policy" must not be confused with "About" or "How to Play" by text-matching tests (distinct button label) — covered by Task 2/3 tests asserting the new button text ("Privacy Policy") distinctly from the existing two.

---

### Task 1: PrivacyPolicyScreen

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/privacy/PrivacyPolicyScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/privacy/PrivacyPolicyScreenTest.kt`

**Interfaces:**
- Consumes: `com.mathtugofwar.app.ui.theme.{JungleBackground, HomeButton, PlankText, WoodenPlank}` (existing, same imports as `HelpScreen.kt`).
- Produces: `@Composable fun PrivacyPolicyScreen(onHome: () -> Unit = {})` — used by Task 3's `Navigation.kt` wiring.

Card content (exact copy, condensed from `docs/privacy-policy.md`), one `WoodenPlank` per card, each with a bold heading `Text` followed by body `Text`(s), in this order:

1. `testTag("privacy-summary-card")` — heading **"Your Privacy"**, body: "Math-On does not collect, store, transmit, or share any personal data. There are no user accounts, no analytics, no advertising, and no in-app purchases."
2. `testTag("privacy-data-card")` — heading **"What We Collect"**, body: "We collect nothing. The App does not require you to sign in, and does not send any information about you or your device to us or anyone else." then a second body line: "Your display name (e.g. \"Penguin 71\") and game stats (wins, losses, aborted matches, total games) stay only on your own device, and are deleted if you uninstall the App or clear its data."
3. `testTag("privacy-multiplayer-card")` — heading **"Playing with a Friend"**, body: "To let two nearby devices play head-to-head without the internet, the App uses Google's Nearby Connections API, which needs permission for Wi-Fi, Bluetooth, nearby Wi-Fi devices, and (on older Android versions) Location." then a second body line: "These permissions are used only to find and connect to a nearby device for a match. The App never reads, logs, or stores your location or device information, and none of it is ever sent anywhere."
4. `testTag("privacy-children-card")` — heading **"Children's Privacy"**, body: "Math-On is designed to be suitable for children. Because the App collects no personal data from anyone, including children, there is nothing to disclose, sell, or use for advertising."
5. `testTag("privacy-contact-card")` — heading **"Questions?"**, body: "Email anu.viswan@gmail.com."

- [ ] **Step 1: Write the failing tests**

```kotlin
package com.mathtugofwar.app.ui.privacy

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
class PrivacyPolicyScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows the summary section`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithText("Your Privacy").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Math-On does not collect, store, transmit, or share any personal data.",
            substring = true,
        ).assertIsDisplayed()
    }

    @Test
    fun `the data section explains nothing is sent off the device`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithTag("privacy-data-card").performScrollTo()
        composeRule.onNodeWithText("What We Collect").assertIsDisplayed()
        composeRule.onNodeWithText(
            "stay only on your own device",
            substring = true,
        ).assertIsDisplayed()
    }

    @Test
    fun `the multiplayer section explains the Nearby Connections permissions`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithTag("privacy-multiplayer-card").performScrollTo()
        composeRule.onNodeWithText("Playing with a Friend").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Nearby Connections API",
            substring = true,
        ).assertIsDisplayed()
    }

    @Test
    fun `the children's privacy section is shown`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithTag("privacy-children-card").performScrollTo()
        composeRule.onNodeWithText("Children's Privacy").assertIsDisplayed()
    }

    @Test
    fun `the contact section shows the support email`() {
        composeRule.setContent { PrivacyPolicyScreen() }

        composeRule.onNodeWithTag("privacy-contact-card").performScrollTo()
        composeRule.onNodeWithText("anu.viswan@gmail.com", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the Home button calls onHome`() {
        var homeCount = 0
        composeRule.setContent { PrivacyPolicyScreen(onHome = { homeCount++ }) }

        composeRule.onNodeWithTag("home-button").performClick()

        assertEquals(1, homeCount)
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.privacy.PrivacyPolicyScreenTest"`
Expected: FAIL (compilation error — `PrivacyPolicyScreen` does not exist yet).

- [ ] **Step 3: Implement `PrivacyPolicyScreen(onHome: () -> Unit = {})` in `PrivacyPolicyScreen.kt`**

Follow `HelpScreen.kt`'s exact structure: `Box` containing `JungleBackground`, a scrollable `Column` (`verticalScroll(rememberScrollState())`, `windowInsetsPadding(WindowInsets.safeDrawing)`, `16.dp` padding, `Arrangement.spacedBy(16.dp)`) with a `Text("Privacy Policy", style = MaterialTheme.typography.headlineSmall)` title followed by the five `WoodenPlank` cards above (same `cornerRadius = 10.dp`, `elevation = 3.dp`, distinct `seed` per card, body text in `PlankText` color, heading in `FontWeight.Bold`), and a `HomeButton` top-right with `testTag("home-button")`.

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.privacy.PrivacyPolicyScreenTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/privacy/PrivacyPolicyScreen.kt app/src/test/java/com/mathtugofwar/app/ui/privacy/PrivacyPolicyScreenTest.kt
git commit -m "feat: add PrivacyPolicyScreen"
```

---

### Task 2: Settings entry point

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/settings/SettingsScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/settings/SettingsScreenTest.kt`

**Interfaces:**
- Consumes: nothing new (adds a parameter to an existing composable).
- Produces: `SettingsScreen(..., onPrivacyPolicy: () -> Unit = {}, ...)` — used by Task 3's `Navigation.kt` wiring.

- [ ] **Step 1: Write the failing test**

Add to `SettingsScreenTest.kt`:

```kotlin
    @Test
    fun `the Privacy Policy button calls onPrivacyPolicy`() {
        var privacyPolicyCount = 0
        composeRule.setContent {
            SettingsScreen(currentUsername = "Fox 42", onSave = {}, onPrivacyPolicy = { privacyPolicyCount++ })
        }
        composeRule.onNodeWithText("Privacy Policy").performClick()
        assertEquals(1, privacyPolicyCount)
    }
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.settings.SettingsScreenTest"`
Expected: FAIL (compilation error — no `onPrivacyPolicy` parameter, no "Privacy Policy" button).

- [ ] **Step 3: Add the parameter and button in `SettingsScreen.kt`**

Add `onPrivacyPolicy: () -> Unit = {}` to `SettingsScreen`'s parameter list (after `onAbout`), and add a `PlankButton(onClick = onPrivacyPolicy, modifier = Modifier.fillMaxWidth()) { Text("Privacy Policy") }` immediately after the existing "About" `PlankButton` (`SettingsScreen.kt:83-88`).

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.settings.SettingsScreenTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/settings/SettingsScreen.kt app/src/test/java/com/mathtugofwar/app/ui/settings/SettingsScreenTest.kt
git commit -m "feat: add Privacy Policy button to Settings"
```

---

### Task 3: Navigation wiring

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/Navigation.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/NavigationTest.kt`

**Interfaces:**
- Consumes: `PrivacyPolicyScreen(onHome: () -> Unit = {})` (Task 1), `SettingsScreen(..., onPrivacyPolicy: () -> Unit = {}, ...)` (Task 2).
- Produces: nothing further downstream (this is the top-level wiring).

- [ ] **Step 1: Write the failing test**

Add to `NavigationTest.kt`, next to `` `the Settings screen's About button reaches About...` ``:

```kotlin
    @Test
    fun `the Settings screen's Privacy Policy button reaches it, and its Home button returns to the Lobby`() {
        composeRule.setContent { MathTugOfWarApp(transport = FakeConnectionTransport()) }

        composeRule.onNodeWithText("Settings").performScrollTo().performClick()
        composeRule.onNodeWithText("Privacy Policy").performScrollTo().performClick()
        composeRule.onNodeWithText("Your Privacy").assertExists()
        composeRule.onNodeWithTag("home-button").performClick()

        composeRule.onNodeWithText("Host Game").assertExists()
    }
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: FAIL (no "Privacy Policy" screen reachable yet — `Screen.PrivacyPolicy` does not exist).

- [ ] **Step 3: Wire `Screen.PrivacyPolicy` into `Navigation.kt`**

- Add `data object PrivacyPolicy : Screen` to the `Screen` sealed interface (next to `data object About : Screen` at `Navigation.kt:76`).
- Add `import com.mathtugofwar.app.ui.privacy.PrivacyPolicyScreen`.
- In the `Screen.Settings -> SettingsScreen(...)` call (`Navigation.kt:450-459`), add `onPrivacyPolicy = { screen = Screen.PrivacyPolicy },`.
- Add `Screen.PrivacyPolicy -> PrivacyPolicyScreen(onHome = ::backToLobby)` next to the existing `Screen.About -> AboutScreen(onHome = ::backToLobby)` line (`Navigation.kt:462`).

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.NavigationTest"`
Expected: PASS

- [ ] **Step 5: Run the full test suite**

Run: `./gradlew testDebugUnitTest`
Expected: PASS (all existing tests plus the new ones)

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/Navigation.kt app/src/test/java/com/mathtugofwar/app/NavigationTest.kt
git commit -m "feat: wire Privacy Policy screen into navigation"
```
