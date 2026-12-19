# Stats Screen Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the tab-toggle + four-sparse-tiles `StatsScreen` with two always-visible stacked scorecards (vs Friends, vs Computer), each showing a Win/Loss/Aborted proportional bar and a last-5 streak row, in the app's existing wood/jungle visual language.

**Architecture:** Add a capped (5-entry) outcome history to the existing `OpponentRecord` model and its `SharedPreferencesStatsStore` persistence; add two small new Compose UI pieces (`OutcomeBar`, `StreakPipRow`); rewrite `StatsScreen` to lay out two of the existing `WoodCard`/`WoodenPlank`-style cards from these pieces instead of the current tab + `HangingCard` grid. `StatsScreen`'s public signature (`StatsScreen(stats: MatchStats, onBack: () -> Unit)`) is unchanged, so `Navigation.kt` needs no changes.

**Tech Stack:** Kotlin, Jetpack Compose, JUnit4 + Robolectric (existing project conventions — no new dependencies).

**Spec:** `docs/superpowers/specs/2026-12-13-stats-screen-redesign-design.md`

## Global Constraints

- Match the existing per-screen convention: `Box` + `JungleBackground` +
  scrollable `Column` + top-right `HomeButton` (16dp padding) that returns to
  the Lobby.
- Title uses the same typography/placement as `SettingsScreen`/`HelpScreen`
  (`MaterialTheme.typography.headlineSmall`), inside a `Column` with uniform
  `16.dp` padding and `Arrangement.spacedBy(16.dp)` between the title and
  each card.
- All new visual material is the existing wood-plank look
  (`Modifier.woodenPlank`/`WoodenPlankStyle.Default`/`WoodCard`) — no flat
  fills, no new image/icon assets; any new glyph is drawn with Compose
  `Canvas`, matching `WoodPalette.kt`'s existing glyphs.
- Colors: Win = `HostTeamColor` (`#3E7D44`), Loss = `GuestTeamColor`
  (`#D99A2B`), Aborted = `RockColor` (`#ADAFA6`).
- `OpponentRecord.recentOutcomes` is capped at 5 entries, oldest-first (the
  last/rightmost entry is the most recent result).
- Empty states (confirmed with the user): a record with `total == 0` renders
  a single flat neutral bar segment and a "No games yet" legend line instead
  of three percentages. A streak row with fewer than 5 outcomes always
  renders exactly 5 pip slots, with hollow/placeholder pips filling the gap
  on the left (oldest side) so both stacked cards stay the same height.
- Existing persisted installs must keep their existing win/loss/aborted
  counts after this change; a persisted record with no saved
  `recentOutcomes` loads as an empty list (no backfill, no data loss).

## Review Focus

- A record with one outcome count at zero while `total > 0` (e.g.
  `OpponentRecord(wins = 1, losses = 3, aborted = 0)`) must not crash
  `OutcomeBar` — a naive `Modifier.weight(0f)` throws at runtime in Compose.
  → Task 3 and Task 5 both exercise this exact record shape.
- A record with `total == 0` (an opponent kind never played) must render the
  neutral empty-state bar, not a divide-by-zero or an empty `Row`. → Task 3
  and Task 5's empty-state tests.
- An install upgrading from before this change (prefs with win/loss/aborted
  ints saved, no `recentOutcomes` key) must load with its existing counts
  intact and an empty `recentOutcomes`, not a crash or reset. → Task 2's
  migration test.
- `recentOutcomes` must cap at exactly 5 and drop the *oldest* entry once a
  6th is recorded, never grow unbounded or drop the newest. → Task 1's cap
  test.
- The last-5 pip row must always show exactly 5 slots regardless of how much
  history exists (0 to 5 entries), so the two stacked scorecards never end
  up visibly different heights. → Task 4's always-5 test.

---

## File Structure

- Modify: `app/src/main/java/com/mathtugofwar/app/stats/MatchStats.kt` —
  add `OpponentRecord.recentOutcomes` and update `withOutcome`.
- Modify:
  `app/src/main/java/com/mathtugofwar/app/stats/SharedPreferencesStatsStore.kt`
  — persist/load `recentOutcomes`.
- Create: `app/src/main/java/com/mathtugofwar/app/ui/stats/OutcomeBar.kt` —
  the segmented Win/Loss/Aborted bar + legend, including the empty-state bar.
- Create: `app/src/main/java/com/mathtugofwar/app/ui/stats/StreakPipRow.kt`
  — the always-5-pip last-5 streak row.
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/stats/StatsScreen.kt` —
  rewrite to two stacked scorecards; delete the now-unused
  `TreeBranch`/`HangingCard`/`CardRow`/`StatLabelAndValue` private
  composables and the `OpponentKind` tab-selection state.
- Create:
  `app/src/test/java/com/mathtugofwar/app/stats/MatchStatsTest.kt`.
- Modify:
  `app/src/test/java/com/mathtugofwar/app/stats/SharedPreferencesStatsStoreTest.kt`.
- Create:
  `app/src/test/java/com/mathtugofwar/app/ui/stats/OutcomeBarTest.kt`.
- Create:
  `app/src/test/java/com/mathtugofwar/app/ui/stats/StreakPipRowTest.kt`.
- Modify: `app/src/test/java/com/mathtugofwar/app/ui/stats/StatsScreenTest.kt`
  — replace the tab-tap-based expectations with both-cards-visible ones.

`com/mathtugofwar/app/InMemoryStatsStore.kt` and `Navigation.kt` need **no**
changes: `InMemoryStatsStore.recordOutcome` already delegates to
`OpponentRecord.withOutcome`, which Task 1 updates once; `StatsScreen`'s
public signature is unchanged.

---

### Task 1: Capped outcome history on `OpponentRecord`

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/stats/MatchStats.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/stats/MatchStatsTest.kt`

**Interfaces:**
- Produces: `OpponentRecord.recentOutcomes: List<MatchOutcome>` (default
  `emptyList()`), and an updated `OpponentRecord.withOutcome(outcome:
  MatchOutcome): OpponentRecord` that appends to `recentOutcomes` and keeps
  it capped at 5, oldest-first. `InMemoryStatsStore` and
  `SharedPreferencesStatsStore` both call this existing extension, so no
  other file needs to change to get the capped history.

- [ ] **Step 1: Write the failing tests**

```kotlin
package com.mathtugofwar.app.stats

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchStatsTest {

    @Test
    fun `recentOutcomes starts empty`() {
        assertEquals(emptyList<MatchOutcome>(), OpponentRecord().recentOutcomes)
    }

    @Test
    fun `recentOutcomes appends oldest-first for up to 5 entries`() {
        var record = OpponentRecord()
        record = record.withOutcome(MatchOutcome.WIN)
        record = record.withOutcome(MatchOutcome.ABORTED)
        record = record.withOutcome(MatchOutcome.LOSS)

        assertEquals(
            listOf(MatchOutcome.WIN, MatchOutcome.ABORTED, MatchOutcome.LOSS),
            record.recentOutcomes,
        )
    }

    @Test
    fun `recentOutcomes drops the oldest entry once more than 5 are recorded`() {
        var record = OpponentRecord()
        repeat(5) { record = record.withOutcome(MatchOutcome.WIN) }
        record = record.withOutcome(MatchOutcome.LOSS)

        assertEquals(
            listOf(MatchOutcome.WIN, MatchOutcome.WIN, MatchOutcome.WIN, MatchOutcome.WIN, MatchOutcome.LOSS),
            record.recentOutcomes,
        )
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.stats.MatchStatsTest"`
Expected: FAIL — `recentOutcomes` is unresolved (the property doesn't exist yet).

- [ ] **Step 3: Add `recentOutcomes` and update `withOutcome` in `MatchStats.kt`**

Add `val recentOutcomes: List<MatchOutcome> = emptyList()` as a fourth
`OpponentRecord` constructor parameter. Change `withOutcome` so each branch
also appends `outcome` to `recentOutcomes` and keeps only the last 5
(`(recentOutcomes + outcome).takeLast(5)`).

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.stats.MatchStatsTest"`
Expected: PASS

- [ ] **Step 5: Run the full existing stats test suite to confirm nothing else broke**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.stats.*"`
Expected: PASS (the existing `InMemoryStatsStoreTest`/`SharedPreferencesStatsStoreTest` assertions compare `OpponentRecord` by value or by its wins/losses/aborted fields only, so the new field with its default doesn't change their expected results)

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/stats/MatchStats.kt app/src/test/java/com/mathtugofwar/app/stats/MatchStatsTest.kt
git commit -m "feat: track a capped last-5 outcome history on OpponentRecord"
```

---

### Task 2: Persist `recentOutcomes` in `SharedPreferencesStatsStore`

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/stats/SharedPreferencesStatsStore.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/stats/SharedPreferencesStatsStoreTest.kt`

**Interfaces:**
- Consumes: `OpponentRecord.recentOutcomes: List<MatchOutcome>` (Task 1).
- Produces: no new public API — `SharedPreferencesStatsStore.stats` now also
  carries `recentOutcomes`, read from (and written to) `SharedPreferences`
  under new per-opponent string keys.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `recent outcomes persist across separate instances, simulating a process restart`() {
    val store = SharedPreferencesStatsStore(context)
    store.recordOutcome(OpponentKind.HUMAN, MatchOutcome.WIN)
    store.recordOutcome(OpponentKind.HUMAN, MatchOutcome.LOSS)

    val reloaded = SharedPreferencesStatsStore(context)

    assertEquals(listOf(MatchOutcome.WIN, MatchOutcome.LOSS), reloaded.stats.value.vsHuman.recentOutcomes)
}

@Test
fun `data saved before recentOutcomes existed migrates to an empty list without losing existing counts`() {
    context.getSharedPreferences("match_stats", Context.MODE_PRIVATE).edit()
        .putInt("human_wins", 5)
        .putInt("human_losses", 2)
        .apply()

    val loaded = SharedPreferencesStatsStore(context)

    assertEquals(5, loaded.stats.value.vsHuman.wins)
    assertEquals(2, loaded.stats.value.vsHuman.losses)
    assertEquals(emptyList<MatchOutcome>(), loaded.stats.value.vsHuman.recentOutcomes)
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.stats.SharedPreferencesStatsStoreTest"`
Expected: FAIL — reloaded `recentOutcomes` is empty where the first test expects two entries (the field isn't persisted yet).

- [ ] **Step 3: Persist `recentOutcomes` in `SharedPreferencesStatsStore`**

Add two new private key constants (`KEY_HUMAN_RECENT`,
`KEY_COMPUTER_RECENT`), encode a `List<MatchOutcome>` as a comma-joined
`MatchOutcome.name` string (empty list → empty/absent string) and decode the
reverse (missing key or empty string → `emptyList()`, skipping any name that
doesn't parse via `MatchOutcome.valueOf`). Extend `loadStats()` to read the
decoded list into each `OpponentRecord.recentOutcomes`, extend `keysFor` to
also return the opponent's recent-outcomes key (a small private data class
in place of the current `Triple` return type is the natural fit), and add
the encoded string to the `prefs.edit()` chain in `recordOutcome`.

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.stats.SharedPreferencesStatsStoreTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/stats/SharedPreferencesStatsStore.kt app/src/test/java/com/mathtugofwar/app/stats/SharedPreferencesStatsStoreTest.kt
git commit -m "feat: persist the last-5 outcome history, with a safe default for existing installs"
```

---

### Task 3: `OutcomeBar` composable

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/stats/OutcomeBar.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/stats/OutcomeBarTest.kt`

**Interfaces:**
- Consumes: `OpponentRecord` (Task 1) and its existing `total`/`percentOf`
  extensions; `HostTeamColor`/`GuestTeamColor`/`RockColor`/`PlankText` from
  `WoodPalette.kt`.
- Produces: `@Composable fun OutcomeBar(record: OpponentRecord, modifier:
  Modifier = Modifier)`, used by Task 5's `StatsScreen` rewrite. Renders a
  18.dp-tall pill-shaped bar plus a legend row below it with testTag
  `"outcome-bar"` on the root.

- [ ] **Step 1: Write the failing tests**

```kotlin
package com.mathtugofwar.app.ui.stats

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.mathtugofwar.app.stats.OpponentRecord
import org.junit.Rule
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith

@RunWith(RobolectricTestRunner::class)
class OutcomeBarTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows a Win Loss Abort legend with percentages for a populated record`() {
        composeRule.setContent {
            OutcomeBar(record = OpponentRecord(wins = 3, losses = 1, aborted = 2))
        }

        // 6 games total: 3 wins = 50%, 1 loss = 17%, 2 aborted = 33%.
        composeRule.onNodeWithText("Win 50%").assertExists()
        composeRule.onNodeWithText("Loss 17%").assertExists()
        composeRule.onNodeWithText("Abort 33%").assertExists()
    }

    @Test
    fun `renders without crashing when one outcome count is zero but the total is not`() {
        composeRule.setContent {
            OutcomeBar(record = OpponentRecord(wins = 1, losses = 3, aborted = 0))
        }

        composeRule.onNodeWithText("Abort 0%").assertExists()
    }

    @Test
    fun `shows a No games yet legend and no percentages when total is zero`() {
        composeRule.setContent { OutcomeBar(record = OpponentRecord()) }

        composeRule.onNodeWithText("No games yet").assertExists()
        composeRule.onNodeWithText("Win 0%").assertDoesNotExist()
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.ui.stats.OutcomeBarTest"`
Expected: FAIL — `OutcomeBar` is unresolved.

- [ ] **Step 3: Implement `OutcomeBar(record: OpponentRecord, modifier: Modifier = Modifier)`**

When `record.total == 0`: render one full-width `Box` in a muted neutral
tone (e.g. `RopeColor` at low alpha) inside the pill shape, and a single
`Text("No games yet")` legend line in place of the three percentage entries.

When `record.total > 0`: build the bar as a `Row` whose children are
`Modifier.weight(count.toFloat())` boxes, **one per outcome kind whose count
is greater than zero** — Compose's `Modifier.weight` throws at runtime if
given a weight of exactly 0, so a kind with a zero count must be left out of
the `Row` entirely rather than given a zero weight. Colors: win =
`HostTeamColor`, loss = `GuestTeamColor`, aborted = `RockColor`. Below the
bar, always show all three legend entries (`"Win NN%"`, `"Loss NN%"`,
`"Abort NN%"`, each via `record.percentOf(...)`) regardless of whether that
kind's count is zero — only the *bar segment* is conditionally omitted, not
the legend line.

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.ui.stats.OutcomeBarTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/stats/OutcomeBar.kt app/src/test/java/com/mathtugofwar/app/ui/stats/OutcomeBarTest.kt
git commit -m "feat: add OutcomeBar, a proportional win/loss/abort bar for the Stats screen"
```

---

### Task 4: `StreakPipRow` composable

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/stats/StreakPipRow.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/stats/StreakPipRowTest.kt`

**Interfaces:**
- Consumes: `List<MatchOutcome>` (from `OpponentRecord.recentOutcomes`,
  Task 1); `HostTeamColor`/`GuestTeamColor`/`RockColor` from
  `WoodPalette.kt`.
- Produces: `@Composable fun StreakPipRow(recentOutcomes: List<MatchOutcome>,
  modifier: Modifier = Modifier)`, used by Task 5. Root is a `Row` with
  testTag `"streak-pip-row"` containing exactly 5 direct children, each with
  a `contentDescription` semantic of `"Win"`, `"Loss"`, `"Aborted"`, or
  `"Empty"` (for a placeholder).

- [ ] **Step 1: Write the failing tests**

```kotlin
package com.mathtugofwar.app.ui.stats

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNode
import com.mathtugofwar.app.stats.MatchOutcome
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StreakPipRowTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `always renders exactly 5 pips, regardless of history length`() {
        composeRule.setContent { StreakPipRow(recentOutcomes = emptyList()) }
        composeRule.onAllNodesWithContentDescription("Empty").assertCountEquals(5)
    }

    @Test
    fun `fills missing history with placeholders on the left, real outcomes on the right`() {
        composeRule.setContent {
            StreakPipRow(recentOutcomes = listOf(MatchOutcome.WIN, MatchOutcome.LOSS))
        }

        val pips = composeRule.onNode(hasTestTag("streak-pip-row")).onChildren()
        pips[0].assertContentDescriptionEquals("Empty")
        pips[1].assertContentDescriptionEquals("Empty")
        pips[2].assertContentDescriptionEquals("Empty")
        pips[3].assertContentDescriptionEquals("Win")
        pips[4].assertContentDescriptionEquals("Loss")
    }

    @Test
    fun `a full 5-entry history fills every pip with no placeholders`() {
        composeRule.setContent {
            StreakPipRow(
                recentOutcomes = listOf(
                    MatchOutcome.WIN, MatchOutcome.WIN, MatchOutcome.LOSS, MatchOutcome.ABORTED, MatchOutcome.WIN,
                ),
            )
        }

        composeRule.onAllNodesWithContentDescription("Empty").assertCountEquals(0)
        val pips = composeRule.onNode(hasTestTag("streak-pip-row")).onChildren()
        pips[4].assertContentDescriptionEquals("Win")
    }
}
```

(`assertCountEquals` needs the `androidx.compose.ui.test.assertCountEquals`
import alongside `onAllNodesWithContentDescription`, matching the existing
`StatsScreenTest` usage of the same matcher.)

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.ui.stats.StreakPipRowTest"`
Expected: FAIL — `StreakPipRow` is unresolved.

- [ ] **Step 3: Implement `StreakPipRow(recentOutcomes: List<MatchOutcome>, modifier: Modifier = Modifier)`**

Build the list of 5 slots to render as `List(5 - recentOutcomes.size.coerceAtMost(5)) { null } + recentOutcomes.takeLast(5)`
(nulls = placeholders, left-padded, so real entries stay right-aligned and
the last slot is always the most recent outcome when present). Render each
slot as a small circle: a placeholder is a hollow/outline circle with no
fill color and `contentDescription = "Empty"`; a filled slot is a solid
circle colored `HostTeamColor` (Win), `GuestTeamColor` (Loss), or
`RockColor` (Aborted), with `contentDescription` set to `"Win"`, `"Loss"`,
or `"Aborted"` respectively.

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.ui.stats.StreakPipRowTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/stats/StreakPipRow.kt app/src/test/java/com/mathtugofwar/app/ui/stats/StreakPipRowTest.kt
git commit -m "feat: add StreakPipRow, an always-5-slot last-5 outcome indicator"
```

---

### Task 5: Rewrite `StatsScreen` as two stacked scorecards

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/stats/StatsScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/stats/StatsScreenTest.kt`

**Interfaces:**
- Consumes: `OutcomeBar(record, modifier)` (Task 3),
  `StreakPipRow(recentOutcomes, modifier)` (Task 4), `MatchStats`/
  `OpponentRecord`/`OpponentKind` (existing + Task 1),
  `JungleBackground`/`HomeButton`/`PeopleGlyph`/`ComputerGlyph`/`WoodCard`/
  `WoodenPlank`/`WoodText`/`PlankText` (existing, `WoodPalette.kt`).
- Produces: `@Composable fun StatsScreen(stats: MatchStats, onBack: () ->
  Unit)` — unchanged public signature. Each scorecard's root carries
  testTag `"stats-card-human"` / `"stats-card-computer"`; the Home button
  keeps testTag `"home-button"`.

- [ ] **Step 1: Write the failing tests (replacing the old file's contents)**

```kotlin
package com.mathtugofwar.app.ui.stats

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mathtugofwar.app.stats.MatchStats
import com.mathtugofwar.app.stats.OpponentRecord
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StatsScreenTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `shows both opponents' scorecards at once, with no tab to tap`() {
        val stats = MatchStats(
            vsHuman = OpponentRecord(wins = 3, losses = 1, aborted = 2),
            vsComputer = OpponentRecord(wins = 1, losses = 3, aborted = 0),
        )
        composeRule.setContent { StatsScreen(stats = stats, onBack = {}) }

        composeRule.onNodeWithTag("stats-card-human").assertExists()
        composeRule.onNodeWithTag("stats-card-computer").assertExists()
        // vsHuman: 6 games -- 3 wins = 50%, 1 loss = 17%, 2 aborted = 33%.
        composeRule.onNodeWithText("Win 50%").assertExists()
        composeRule.onNodeWithText("Loss 17%").assertExists()
        composeRule.onNodeWithText("Abort 33%").assertExists()
        composeRule.onNodeWithText("6 games").assertExists()
        // vsComputer: 4 games -- 1 win = 25%, 3 losses = 75%, 0 aborted = 0%.
        composeRule.onNodeWithText("Win 25%").assertExists()
        composeRule.onNodeWithText("Loss 75%").assertExists()
        composeRule.onNodeWithText("Abort 0%").assertExists()
        composeRule.onNodeWithText("4 games").assertExists()
    }

    @Test
    fun `shows the empty state for both cards when nothing has been played`() {
        composeRule.setContent { StatsScreen(stats = MatchStats(), onBack = {}) }

        composeRule.onAllNodesWithText("No games yet").assertCountEquals(2)
        composeRule.onAllNodesWithContentDescription("Empty").assertCountEquals(10)
    }

    @Test
    fun `tapping the Home button calls onBack`() {
        var backCount = 0
        composeRule.setContent { StatsScreen(stats = MatchStats(), onBack = { backCount++ }) }

        composeRule.onNodeWithTag("home-button").performClick()

        assertEquals(1, backCount)
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.ui.stats.StatsScreenTest"`
Expected: FAIL — the old tab-based layout has no `stats-card-human`/
`stats-card-computer` tags and no `OutcomeBar`/`StreakPipRow` text/semantics.

- [ ] **Step 3: Rewrite `StatsScreen.kt`**

Delete the `OpponentKind` tab-selection `remember`/`mutableStateOf`, and the
private `TreeBranch`, `HangingCard`, `CardRow`, `StatLabelAndValue`
composables (all unused once the layout below replaces them).

Layout: `Box(Modifier.fillMaxSize())` containing `JungleBackground`, a
scrollable `Column` (`windowInsetsPadding(WindowInsets.safeDrawing)`,
`.padding(16.dp)`, `verticalScroll(rememberScrollState())`,
`verticalArrangement = Arrangement.spacedBy(16.dp)`) holding:
`Text("Stats", style = MaterialTheme.typography.headlineSmall, color =
WoodText)`, then a private `ScoreCard` for `OpponentKind.HUMAN` (`PeopleGlyph`,
label `"vs Friends"`, `stats.vsHuman`, testTag `"stats-card-human"`), then one
for `OpponentKind.COMPUTER` (`ComputerGlyph`, `"vs Computer"`,
`stats.vsComputer`, testTag `"stats-card-computer"`); and the existing
`HomeButton(onClick = onBack, modifier = Modifier.align(Alignment.TopEnd)
.padding(16.dp).testTag("home-button"))`, unchanged.

`ScoreCard(glyph: @Composable () -> Unit, label: String, record:
OpponentRecord, testTag: String)`: a `WoodenPlank`-style card (reuse
`Modifier.woodenPlank` directly, as `HangingCard` did, rather than
`WoodCard`, since there's nothing selectable here) containing a header row
(`glyph()` + `Text(label)`, with `Text("${record.total} games")` at the
trailing end), `OutcomeBar(record)`, a `"Last 5"` label, then
`StreakPipRow(record.recentOutcomes)`.

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew :app:testDebugUnitTest --tests "com.mathtugofwar.app.ui.stats.StatsScreenTest"`
Expected: PASS

- [ ] **Step 5: Run the full module test suite to confirm no regressions**

Run: `./gradlew :app:testDebugUnitTest`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/stats/StatsScreen.kt app/src/test/java/com/mathtugofwar/app/ui/stats/StatsScreenTest.kt
git commit -m "feat: redesign Stats screen as two always-visible scorecards"
```
