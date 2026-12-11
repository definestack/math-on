# Keypad Accessibility (Option B) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make OK and Backspace easier to hit during a match by promoting OK to a standalone, taller
bar and moving Backspace inline next to the typed answer, plus add deliberate breathing room below
the digit grid above the device's gesture/nav safe area.

**Architecture:** All changes are localized to `GameScreen.kt`'s keypad-area composables: a new
standalone `SubmitButton`, the existing answer-input `PlankPanel` grows a trailing icon button, and
the existing `Keypad` grid loses its last row's Backspace/OK cells (0 ends up alone, filling the
row). No new files, no changes to `AnswerInputBuffer`, `GameEngine`, or any other screen.

**Tech Stack:** Jetpack Compose (Kotlin), Robolectric + Compose UI testing (`createComposeRule`).

**Spec:** `docs/superpowers/specs/2026-12-11-keypad-accessibility-design.md`

## Global Constraints

- OK button height: `56.dp` (vs. `44.dp` for a digit key) — spec's exact value.
- Extra bottom margin: Column's bottom padding becomes `28.dp` (today's `12.dp` + an extra `16.dp`
  safe-area cushion), top/start/end padding stay `12.dp` — spec's exact value.
- Backspace's tappable area stays a real `44.dp` square icon button (matches `HomeButton`'s existing
  icon-button pattern), even though it visually reads smaller than a digit key.
- `testTag`s must not change: `keypad-digit-N`, `keypad-submit`, `answer-input`, `keypad-backspace`
  keep their exact strings — only their position/composable changes.
- `onDigit`/`onBackspace`/`onSubmit`/`enabled` callback contracts are unchanged; every relocated
  button keeps the same `enabled = countdownSecondsLeft == 0` gating it has today.

## Review Focus

- During the pre-match countdown, the relocated `keypad-submit` bar must stay disabled exactly like
  a digit key — if forgotten, a tap mid-countdown would wrongly submit. (Task 1)
- During the pre-match countdown, the relocated `keypad-backspace` icon must stay disabled exactly
  like a digit key — if forgotten, a tap mid-countdown would wrongly erase. (Task 2)
- Backspace moving inline next to the answer text must still clear the last digit correctly — no
  existing test exercises Backspace at all today, so this needs its own coverage. (Task 2)
- Backspace must land in the same row as the answer text, not stay down in the digit grid — a
  purely visual relocation has no natural test unless we assert the two nodes' vertical position
  converge. (Task 2)
- A future edit to `Column`'s spacing could silently remove the 16dp safe-area cushion with no
  build-time signal — pin it with a regression test on the gap below `keypad-digit-0`. (Task 3)

---

### Task 1: Promote OK into a standalone, taller SubmitButton

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt` (`Keypad` composable,
  currently ~lines 471-520; `GameScreen`'s `Column` body, currently ~lines 245-250)
- Test: `app/src/test/java/com/mathtugofwar/app/ui/game/GameScreenTest.kt`

**Interfaces:**
- Produces: `private fun SubmitButton(onSubmit: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier)`
  — a full-width `PlankButton` (`.fillMaxWidth().height(56.dp)`), `plankStyle =
  WoodenPlankStyle.Default.tinted(HostTeamColor)`, `testTag("keypad-submit")`, content
  `Text("OK", fontSize = 20.sp, fontWeight = FontWeight.Bold)`.
- `Keypad`'s last grid row drops its "OK" cell (keeps Backspace + 0 for this task; Task 2 removes
  Backspace from this row too). `Keypad`'s signature drops its `onSubmit: () -> Unit` parameter —
  after this task it's `private fun Keypad(onDigit: (Int) -> Unit, onBackspace: () -> Unit, enabled: Boolean)`.
- Consumes: existing `PlankButton`, `WoodenPlankStyle`, `tinted`, `HostTeamColor` (already imported
  in `GameScreen.kt`).

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `the OK button is taller than a digit key`() {
    val transport = FakeConnectionTransport()
    val engine = GameEngine(transport, isHost = true, scope = engineScope)
    composeRule.setContent {
        GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
    }
    val digitHeight = composeRule.onNodeWithTag("keypad-digit-1").fetchSemanticsNode().size.height
    val submitHeight = composeRule.onNodeWithTag("keypad-submit").fetchSemanticsNode().size.height
    assertTrue(submitHeight > digitHeight)
}
```

Also extend the existing `a 3-2-1 countdown blocks the keypad, then clears and enables it` test:
after each `keypad-digit-1` assertion, add the matching assertion on `keypad-submit`
(`assertIsNotEnabled()` during the countdown, `assertIsEnabled()` once it clears).

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "*.GameScreenTest"`
Expected: `the OK button is taller than a digit key` FAILs (today both are 44dp); the extended
countdown test still PASSes (submit is already gated today) — that's fine, it's a regression guard
being added, not a red test.

- [ ] **Step 3: Implement `SubmitButton` in `GameScreen.kt` and wire it in**

Add the `SubmitButton` composable (signature above) near `Keypad`. In `Keypad`, remove the `"OK"`
`KeypadKey` cell from the last row (leaving `Backspace` and `0` there for now) and drop its
`onSubmit` parameter. In `GameScreen`'s `Column`, insert
`SubmitButton(onSubmit = ::submit, enabled = countdownSecondsLeft == 0)` between the answer-input
`PlankPanel` and the `Keypad(...)` call, and remove the now-unused `onSubmit = ::submit` argument
from that `Keypad(...)` call.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "*.GameScreenTest"`
Expected: PASS, including the full existing suite (submit/digit/backspace click behavior is
unchanged, only `keypad-submit`'s composable and position moved).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt app/src/test/java/com/mathtugofwar/app/ui/game/GameScreenTest.kt
git commit -m "feat: promote OK to a standalone, taller submit button"
```

---

### Task 2: Move Backspace inline into the answer-input panel

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt` (the answer `PlankPanel`
  block, currently ~lines 236-244; `Keypad`'s last grid row)
- Test: `app/src/test/java/com/mathtugofwar/app/ui/game/GameScreenTest.kt`

**Interfaces:**
- Produces: `private fun AnswerPanel(typed: String, onBackspace: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier)`
  replacing the current inline `PlankPanel { Text(typed, ...) }` call. Renders a `PlankPanel` whose
  content is a `Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically)`
  containing: `Text(typed, color = PlankText, fontSize = 26.sp, fontWeight = FontWeight.Bold,
  textAlign = TextAlign.Start, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier =
  Modifier.weight(1f).testTag("answer-input"))`, then a small icon `PlankButton(onClick =
  onBackspace, enabled = enabled, modifier = Modifier.size(44.dp).testTag("keypad-backspace"),
  contentPadding = PaddingValues(8.dp)) { Text("←", fontSize = 16.sp, fontWeight = FontWeight.Bold) }`
  (same 44dp icon-button sizing `HomeButton` already uses).
- `Keypad`'s last grid row drops the `"←"` `KeypadKey` cell, leaving `0` alone as that row's only
  child (it naturally fills the row via its existing `weight(1f)`). `Keypad`'s signature drops its
  `onBackspace: () -> Unit` parameter too — after this task it's
  `private fun Keypad(onDigit: (Int) -> Unit, enabled: Boolean)`.
- Consumes: `PlankPanel`, `PlankButton`, `PlankText` (already imported); new imports needed in
  `GameScreen.kt`: `androidx.compose.ui.text.style.TextAlign`,
  `androidx.compose.ui.text.style.TextOverflow`, `androidx.compose.foundation.layout.PaddingValues`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `Backspace sits in the same row as the typed answer, not down in the digit grid`() {
    val transport = FakeConnectionTransport()
    val engine = GameEngine(transport, isHost = true, scope = engineScope)
    composeRule.setContent {
        GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
    }
    val answerTop = composeRule.onNodeWithTag("answer-input").fetchSemanticsNode().boundsInRoot.top
    val backspaceTop = composeRule.onNodeWithTag("keypad-backspace").fetchSemanticsNode().boundsInRoot.top
    assertTrue(kotlin.math.abs(answerTop - backspaceTop) < 60f)
}

@Test
fun `tapping Backspace removes only the last typed digit`() {
    val transport = FakeConnectionTransport()
    val engine = GameEngine(transport, isHost = true, scope = engineScope)
    composeRule.setContent {
        GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
    }
    composeRule.onNodeWithTag("keypad-digit-4").performClick()
    composeRule.onNodeWithTag("keypad-digit-2").performClick()
    composeRule.onNodeWithTag("answer-input").assertTextEquals("42")
    composeRule.onNodeWithTag("keypad-backspace").performClick()
    composeRule.onNodeWithTag("answer-input").assertTextEquals("4")
}
```

Also extend the `a 3-2-1 countdown blocks the keypad, then clears and enables it` test the same way
as Task 1, but for `keypad-backspace` (`assertIsNotEnabled()` during the countdown,
`assertIsEnabled()` once it clears).

- [ ] **Step 2: Run tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "*.GameScreenTest"`
Expected: `Backspace sits in the same row as the typed answer...` FAILs (today Backspace is far down
in the grid, well below the answer plank). The other two tests may already pass — that's fine,
they're regression coverage that didn't exist before.

- [ ] **Step 3: Implement `AnswerPanel` in `GameScreen.kt` and wire it in**

Replace the current answer `PlankPanel { Text(...) }` call with
`AnswerPanel(typed = typed, onBackspace = buffer::backspace, enabled = countdownSecondsLeft == 0)`.
In `Keypad`, remove the `"←"` cell from the last grid row and drop its `onBackspace` parameter;
remove the now-unused `onBackspace = buffer::backspace` argument from the `Keypad(...)` call.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "*.GameScreenTest"`
Expected: PASS, full suite green.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt app/src/test/java/com/mathtugofwar/app/ui/game/GameScreenTest.kt
git commit -m "feat: move Backspace inline next to the typed answer"
```

---

### Task 3: Extra bottom safe-area margin below the digit grid

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt` (`GameScreen`'s `Column`
  modifier, currently ~lines 199-204)
- Test: `app/src/test/java/com/mathtugofwar/app/ui/game/GameScreenTest.kt`

**Interfaces:** None new — a modifier-only change on the existing `Column`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun `the digit grid keeps extra breathing room above the bottom safe area`() {
    val transport = FakeConnectionTransport()
    val engine = GameEngine(transport, isHost = true, scope = engineScope)
    composeRule.setContent {
        GameScreen(engine, Side.HOST, Animal.FOX, Animal.PENGUIN, DifficultyTier.SPROUT, onMatchEnded = {})
    }
    val rootBottom = composeRule.onRoot().fetchSemanticsNode().boundsInRoot.bottom
    val zeroBottom = composeRule.onNodeWithTag("keypad-digit-0").fetchSemanticsNode().boundsInRoot.bottom
    val gapPx = rootBottom - zeroBottom
    val thresholdPx = with(composeRule.density) { 20.dp.toPx() }
    assertTrue(gapPx >= thresholdPx)
}
```

(20dp sits strictly between today's ~12dp gap and the target ~28dp gap, so this fails before the
change and passes after.)

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "*.GameScreenTest"`
Expected: FAIL (today's gap is ~12dp, under the 20dp threshold).

- [ ] **Step 3: Implement the padding change**

Change the `Column`'s `.padding(12.dp)` to
`.padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 28.dp)`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "*.GameScreenTest"`
Expected: PASS, full suite green.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt app/src/test/java/com/mathtugofwar/app/ui/game/GameScreenTest.kt
git commit -m "feat: add extra bottom margin below the keypad for the safe area"
```
