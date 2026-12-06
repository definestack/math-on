# Chibi Critter Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Close GitHub issues #12 and #5 — replace the single generic "bean" critter (`CritterCanvas.kt`) with seven distinct, detailed chibi characters drawn exactly per `docs/instruction.txt`'s blueprint, in a shared tug-of-war pulling pose, and fix `RosterPickScreen`'s remaining issues (label, back navigation, heading, centering, background) now that the new character art resolves its contrast/eyes items.

**Architecture:** One `DrawScope` extension function per animal (`drawFox`, `drawBunny`, ...), each implementing its section of `docs/instruction.txt` in a fixed local 100×120 coordinate system, called through a single shared `Critter` composable that establishes that coordinate system on the real `Canvas` (scaling to the composable's actual size, optionally mirroring for `facingRight = false`, and applying a small pull-pose tilt). `CritterShape`/`EarShape`/`TailShape`/`FeatureSpec`/`critterShapeFor` (the old generic, parametrized "bean" system) are deleted — each animal's geometry is now bespoke code, not data-driven. `EyeStyle` (NORMAL/STAR) is kept, since the result screen's winner celebration still needs it.

**Tech Stack:** Kotlin, Jetpack Compose Canvas/DrawScope, JUnit4 + Robolectric + Compose UI testing (existing pattern).

**Spec:** `docs/instruction.txt` (full per-character geometry, colors, and layering — read in full before starting; each task below cites its section by number rather than repeating its numbers) and GitHub issues #12 and #5.

## Global Constraints

- No image assets, SVGs, vector drawables, or Lottie — Kotlin Canvas drawing primitives only (per `docs/instruction.txt` section "Objective").
- Local coordinate system is exactly 100 units wide × 120 units tall, origin top-left, default orientation facing right, per section 1.1. Every `drawXxx` function is written directly in these units — do not pre-scale numbers by hand.
- Layer order within each character follows section 1.4 (tail → rear leg → body → belly → front leg → head → ears → muzzle/patches → arms → hands → eyes → nose → mouth → highlights), adapted per character where a layer doesn't apply (e.g. the penguin has no tail).
- The neckerchief (team-color identifier) is kept from the old system: draw it last, at the chest/throat, in `teamColor`, on every character — this is explicitly required by #12 ("Keeps the existing team-color neckerchief mechanic").
- `EyeStyle.STAR` (winner celebration, used by `ResultScreen`) must still be supported by every `drawXxx` function: when `STAR`, draw the existing 5-point star eyes (reuse the `starPath` helper already in `CritterCanvas.kt`) instead of the normal eyes.
- This PR does **not** depend on the not-yet-merged `worktree-ui-theme-cleanup` branch: `RosterPickScreen`'s background in this plan uses the existing `ForestBackground` (not the newer `JungleBackground`, which only exists on that other branch). If `worktree-ui-theme-cleanup` merges first, swapping it in later is a one-line follow-up, not a blocker here.
- Visual correctness cannot be verified by automated tests in this environment (no Android emulator/device is available, and a Robolectric native-graphics screenshot-capture spike timed out) — see Review Focus. Tests in this plan are smoke tests (renders without throwing, correct test tags/labels/counts) plus a `@Preview`-annotated showcase composable the human partner can open in Android Studio's design preview to actually see the art, per `docs/instruction.txt` section 10's "Mandatory Visual Validation."

## Review Focus

- Each character must be identifiable from silhouette alone per the spec's final requirement — a reviewer should check that each animal's single most load-bearing feature (fox's tail, bunny's ears, raccoon's mask + striped tail, koala's ears + nose, etc.) is actually implemented with the bounds/shape the spec gives it, not approximated away.
- The neckerchief must never change a species' body color (regression risk carried over from the old `CritterShape` system, where this was explicitly tested) — confirm `teamColor` only ever reaches the neckerchief draw call in each `drawXxx`, never a body/head/limb fill.
- Mirroring (`facingRight = false`, used for the opponent's trio) must mirror the *whole* character (including asymmetric features like the fox's tail, which the spec places only on the left) around the local coordinate system's center, not just the outer bounding box — a naive implementation could leave direction-dependent features on the wrong side after mirroring.
- `EyeStyle.STAR` must still render recognizably as that species (e.g. the fox's star eyes replace its normal eyes but its pointed ears/tail/colors stay put) — a per-character star-eye switch that accidentally skips drawing the rest of the face would silently regress the result screen's celebration.
- `RosterPickScreen`'s contrast fix must hold for every species against `CardWood` (`#8A5A2F`), not just the ones that were visibly bad before (Bear/Raccoon/Chipmunk/Koala per #5) — the fix should be uniform (a neutral backdrop behind every critter) rather than per-species judgment calls this plan's author can't visually verify.

---

### Task 1: Shared rendering infrastructure — `CharacterStyle` and the local-coordinate `Critter` transform

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/critter/CritterCanvas.kt` (replace entirely — old bean-drawing code is deleted, not kept as reference)
- Modify: `app/src/main/java/com/mathtugofwar/app/domain/CritterShape.kt` (strip to just `EyeStyle`; delete `EarShape`, `TailShape`, `FeatureSpec`, `CritterShape`, `critterShapeFor`)
- Test: `app/src/test/java/com/mathtugofwar/app/ui/critter/CritterCanvasTest.kt` (update to the new `Critter(animal, teamColor, ...)` signature)
- Delete: `app/src/test/java/com/mathtugofwar/app/domain/CritterShapeTest.kt` (tests the type/function being deleted)

**Interfaces:**
- Produces: `data class CharacterStyle(val x: Float = 0f, val y: Float = 0f, val scale: Float = 1f, val facingRight: Boolean = true, val pullAmount: Float = 0f)` (per `docs/instruction.txt` section 9).
- Produces: `@Composable fun Critter(animal: Animal, teamColor: Color, eyeStyle: EyeStyle = EyeStyle.NORMAL, leaning: Boolean = false, facingRight: Boolean = true, modifier: Modifier = Modifier)` — the new public entry point every screen calls. `leaning` maps to `CharacterStyle.pullAmount` (`1f` if true, `0f` if false) and drives a small rotational tilt around the rope-grip point (≈ local (50, 65), per section 1.3's "rope grip should be at approximately Y = 65"), replacing the old `LEANING_ROTATION_DEGREES` trick.
- Produces: `private fun DrawScope.withCharacterTransform(style: CharacterStyle, block: DrawScope.() -> Unit)` — establishes the 100×120 local coordinate system on the real canvas (scaled to the composable's actual pixel size, translated by `style.x`/`style.y` in pixel space first, then scaled by `style.scale`), mirrors around local x = 50 when `!style.facingRight`, then applies the pull-amount tilt. Tasks 2-8's `drawXxx` functions are written assuming this transform is already active — they use the spec's raw 0–100 / 0–120 numbers directly.
- Consumes (Tasks 2-8): `fun DrawScope.drawFox(teamColor: Color, eyeStyle: EyeStyle)`, and the same signature for `drawBunny`, `drawBear`, `drawRaccoon`, `drawChipmunk`, `drawKoala`, `drawPenguin`. `Critter`'s `when (animal)` dispatches to these.
- Consumes (Task 9): `fun DrawScope.starPath(center: Offset, outerRadius: Float, points: Int = 5): Path` — keep this helper as-is (used by every character's `EyeStyle.STAR` branch).

- [ ] **Step 1: Write the failing smoke test for the new `Critter` signature**

Replace `CritterCanvasTest.kt`'s body with:
```kotlin
@Test
fun `critter renders without throwing for every animal, team color, and eye style`() {
    composeRule.setContent {
        Column {
            Animal.entries.forEach { animal ->
                Critter(animal = animal, teamColor = Color.Red)
                Critter(animal = animal, teamColor = Color.Blue, eyeStyle = EyeStyle.STAR, leaning = true, facingRight = false)
            }
        }
    }
    composeRule.onRoot().assertExists()
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.critter.CritterCanvasTest"`
Expected: FAIL (compile error — `Critter(animal = ...)` doesn't exist yet; the old `shape:`-based signature is still in place)

- [ ] **Step 3: Strip `CritterShape.kt` to just `EyeStyle`**

Delete `EarShape`, `TailShape`, `FeatureSpec`, `CritterShape`, `critterShapeFor`, and the two private color constants (`TAN_MUZZLE`, `ORANGE_BEAK`) that only `critterShapeFor` used. Keep only:
```kotlin
package com.mathtugofwar.app.domain

enum class EyeStyle { NORMAL, STAR }
```

- [ ] **Step 4: Rewrite `CritterCanvas.kt`**

Replace its contents with: the `starPath` helper (moved from the old file, unchanged), `CharacterStyle`, `withCharacterTransform`, and `Critter` as specified in Interfaces above. `Critter`'s body:
```kotlin
@Composable
fun Critter(
    animal: Animal,
    teamColor: Color,
    eyeStyle: EyeStyle = EyeStyle.NORMAL,
    leaning: Boolean = false,
    facingRight: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val style = CharacterStyle(facingRight = facingRight, pullAmount = if (leaning) 1f else 0f)
    Canvas(modifier = modifier) {
        withCharacterTransform(style) {
            when (animal) {
                Animal.FOX -> drawFox(teamColor, eyeStyle)
                Animal.BUNNY -> drawBunny(teamColor, eyeStyle)
                Animal.BEAR -> drawBear(teamColor, eyeStyle)
                Animal.RACCOON -> drawRaccoon(teamColor, eyeStyle)
                Animal.CHIPMUNK -> drawChipmunk(teamColor, eyeStyle)
                Animal.KOALA -> drawKoala(teamColor, eyeStyle)
                Animal.PENGUIN -> drawPenguin(teamColor, eyeStyle)
            }
        }
    }
}
```
This step alone will not compile yet (Tasks 2-8 haven't added the seven `drawXxx` functions) — that's expected; Step 2's test stays red until Task 8 is done. Do not add placeholder/stub `drawXxx` bodies here; each is implemented in its own task.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/critter/CritterCanvas.kt app/src/main/java/com/mathtugofwar/app/domain/CritterShape.kt app/src/test/java/com/mathtugofwar/app/ui/critter/CritterCanvasTest.kt
git rm app/src/test/java/com/mathtugofwar/app/domain/CritterShapeTest.kt
git commit -m "feat: shared CharacterStyle/Critter rendering infrastructure for the chibi redesign"
```
(This commit will not build in isolation — the seven `drawXxx` functions don't exist yet. That's fine: it is squashed into a buildable state by the end of Task 8. Note it in the ledger.)

---

### Task 2: `drawFox` (docs/instruction.txt section 2)

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/critter/CritterCanvas.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/critter/CritterCanvasTest.kt`

**Interfaces:**
- Produces: `fun DrawScope.drawFox(teamColor: Color, eyeStyle: EyeStyle)`, implementing section 2's tail, body, belly, head, ears, face, arms, and legs exactly (bounds, colors, and the cream-tipped tail), in section 1.4's layer order, plus the neckerchief (chest-level triangle, reusing the shape/positioning style from the old `drawNeckerchief` — a small triangle + toggle-ring at throat height) filled with `teamColor`.

- [ ] **Step 1: Write the failing per-animal smoke test**

Add to `CritterCanvasTest.kt` (or keep the Task 1 all-animals test and add this once `Animal.FOX`'s branch alone would compile — in practice, since `Critter`'s `when` needs all seven branches to compile at all, this step's "RED" is still the Task 1 compile error; treat Tasks 2-8 as implemented together before the suite can run, and use `go/no-go` self-checks per function instead):

```kotlin
@Test
fun `drawFox renders without throwing, normal and star eyes, both facings`() {
    composeRule.setContent {
        Canvas(Modifier.size(60.dp)) { drawFox(Color.Red, EyeStyle.NORMAL) }
        Canvas(Modifier.size(60.dp)) { drawFox(Color.Red, EyeStyle.STAR) }
    }
    composeRule.onRoot().assertExists()
}
```

- [ ] **Step 2: Implement `drawFox`**

Follow section 2's Geometry subsection exactly: tail (custom `Path`, widening outward, cream tip over the last ~20%), body (oval, ~12° backward tilt via `rotate`), belly (cream oval), head (custom `Path`, wider at cheeks), two pointed triangular ears (orange outer + smaller cream inner), face (cream lower-face patch, two small black oval eyes or star eyes, small dark triangular nose, open smiling mouth with a small pink tongue), arms (orange, rounded, reaching to ~X=78 per section 1.3's rope grip), dark brown rounded paws, two short orange legs with dark brown feet pointing slightly outward. Add the neckerchief last, in `teamColor`.

- [ ] **Step 3: Run the smoke test(s) that can run so far**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.critter.CritterCanvasTest"`
Expected: Still FAIL to compile until `Critter`'s `when` has all seven branches (Task 8) — but *this function's own test*, if written as a standalone `Canvas { drawFox(...) }` call as above, compiles and runs independently of the others. Confirm it passes on its own; the full-suite compile error from the other six missing functions is expected and tracked by Tasks 3-8, not a regression in this task.

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/critter/CritterCanvas.kt app/src/test/java/com/mathtugofwar/app/ui/critter/CritterCanvasTest.kt
git commit -m "feat: implement drawFox per the chibi character blueprint"
```

---

### Task 3: `drawBunny` (docs/instruction.txt section 3)

**Files:** same two files as Task 2.

- [ ] **Step 1: Write the failing standalone smoke test** (same pattern as Task 2 Step 1, for `drawBunny`)
- [ ] **Step 2: Implement `drawBunny`** — section 3's tail (three overlapping circles), body, belly, head, two long upright oval ears with pink inner ovals at slightly different angles, face (small black/star eyes, pink circular cheeks, tiny pink triangular nose, small smiling mouth with two visible front teeth), arms/paws, legs/feet, plus the neckerchief.
- [ ] **Step 3: Run this function's standalone test; confirm it passes on its own.**
- [ ] **Step 4: Commit** (`feat: implement drawBunny per the chibi character blueprint`)

---

### Task 4: `drawBear` (docs/instruction.txt section 4)

**Files:** same two files as Task 2.

- [ ] **Step 1: Write the failing standalone smoke test** for `drawBear`
- [ ] **Step 2: Implement `drawBear`** — section 4's body (slight backward lean), belly, large circular/oval head, two circular ears with lighter-brown interiors, large rounded muzzle patch with dark nose, face (eyes, angled eyebrows, open smiling mouth, small pink tongue), thick arms/paws, short thick legs with large feet, plus the neckerchief. It should read as visibly heavier/stronger than the others (per the spec's closing note) — slightly larger body/limb proportions than the fox/bunny is enough.
- [ ] **Step 3: Run this function's standalone test; confirm it passes on its own.**
- [ ] **Step 4: Commit** (`feat: implement drawBear per the chibi character blueprint`)

---

### Task 5: `drawRaccoon` (docs/instruction.txt section 5)

**Files:** same two files as Task 2.

- [ ] **Step 1: Write the failing standalone smoke test** for `drawRaccoon`
- [ ] **Step 2: Implement `drawRaccoon`** — section 5's thick bushy tail with alternating dark/light grey bands (nested paths or clipping), body, belly, head, two pointed ears with dark inner triangles, the eye mask (a single dark-grey custom-`Path` shape across both eyes, plus a light-grey stripe across the upper face — this is the feature Review Focus calls out as load-bearing), face (eyes visible inside the mask, small dark nose, cream muzzle, smiling mouth), arms/paws, legs/feet, plus the neckerchief.
- [ ] **Step 3: Run this function's standalone test; confirm it passes on its own.**
- [ ] **Step 4: Commit** (`feat: implement drawRaccoon per the chibi character blueprint`)

---

### Task 6: `drawChipmunk` (docs/instruction.txt section 6)

**Files:** same two files as Task 2.

- [ ] **Step 1: Write the failing standalone smoke test** for `drawChipmunk`
- [ ] **Step 2: Implement `drawChipmunk`** — section 6's large curved/S-shaped bushy tail with 2-3 dark curved stripes, small rounded body, belly, head, two small rounded ears, 2-3 forehead stripes following the head's curvature, face (cream muzzle, small eyes, tiny nose, two visible front teeth, happy expression), arms/paws, legs/feet, plus the neckerchief. Keep it visibly smaller-headed/smaller-eared than the fox, per the spec's closing note.
- [ ] **Step 3: Run this function's standalone test; confirm it passes on its own.**
- [ ] **Step 4: Commit** (`feat: implement drawChipmunk per the chibi character blueprint`)

---

### Task 7: `drawKoala` (docs/instruction.txt section 7)

**Files:** same two files as Task 2.

- [ ] **Step 1: Write the failing standalone smoke test** for `drawKoala`
- [ ] **Step 2: Implement `drawKoala`** — section 7's body, belly (no tail — koalas have none in this spec), head, two oversized round ears (grey outer/cream inner, optionally scalloped via overlapping circles), the large dark-grey vertical-oval nose (dominant facial feature per Review Focus), face (small eyes, cream muzzle, smiling mouth beneath the nose), arms/paws, legs/feet, plus the neckerchief.
- [ ] **Step 3: Run this function's standalone test; confirm it passes on its own.**
- [ ] **Step 4: Commit** (`feat: implement drawKoala per the chibi character blueprint`)

---

### Task 8: `drawPenguin` (docs/instruction.txt section 8)

**Files:** same two files as Task 2.

- [ ] **Step 1: Write the failing standalone smoke test** for `drawPenguin`
- [ ] **Step 2: Implement `drawPenguin`** — section 8's egg-shaped vertical-oval navy body with no separate neck, large cream face patch, cream belly, eyes, small yellow downward-pointing beak, two navy oval flippers reaching forward (no arms/paws in the mammal sense), two small yellow flattened feet, plus the neckerchief. No tail, no legs — the silhouette must stay egg-shaped per the spec's closing note.

- [ ] **Step 3: Run the full `CritterCanvasTest` suite — this is the first point all seven `drawXxx` functions exist, so `Critter`'s `when` finally compiles**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.critter.CritterCanvasTest"`
Expected: PASS (both the Task 1 all-animals/all-facings/both-eye-styles test and all seven standalone per-function tests)

- [ ] **Step 4: Commit** (`feat: implement drawPenguin per the chibi character blueprint`)

---

### Task 9: Wire the new `Critter` into every call site

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt` (`CritterTrio`, ~line 296-306)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/roster/RosterPickScreen.kt` (~line 82-86, folded into Task 11's bigger rewrite — just get it compiling here)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/result/ResultScreen.kt` (`CelebratingTrio`/`BouncingCritter`, ~line 111-138)
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/waiting/WaitingForOpponentScreen.kt` (~line 56-73)
- Test: `app/src/test/java/com/mathtugofwar/app/ui/game/GameScreenTest.kt`, `.../result/ResultScreenTest.kt`, `.../waiting/WaitingForOpponentScreenTest.kt`, `.../roster/RosterPickScreenTest.kt` (no behavior changes expected here — run them to confirm)

**Interfaces:**
- Consumes: `Critter(animal, teamColor, eyeStyle, leaning, facingRight, modifier)` from Task 1.

- [ ] **Step 1: `GameScreen.kt`'s `CritterTrio`**

Change its signature from `(shape: CritterShape, mirrored: Boolean, modifier)` to `(animal: Animal, teamColor: Color, mirrored: Boolean, modifier)`. Inside, replace `Critter(shape = shape, leaning = true, modifier = ...)` with `Critter(animal = animal, teamColor = teamColor, leaning = true, facingRight = !mirrored, modifier = ...)`, and **remove** the `Modifier.graphicsLayer { scaleX = if (mirrored) -1f else 1f }` on the outer `Row` (mirroring now happens per-critter via `facingRight`, correctly flipping each character's asymmetric features — the old row-level flip only worked because the bean shape was symmetric). Update `RopeScene`'s two call sites (`CritterTrio(shape = critterShapeFor(myAnimal, myTeamColor), mirrored = false, ...)` → `CritterTrio(animal = myAnimal, teamColor = myTeamColor, mirrored = false, ...)`, and the opponent one similarly with `mirrored = true`). Remove the now-unused `critterShapeFor` import.

- [ ] **Step 2: `ResultScreen.kt`'s `CelebratingTrio`/`BouncingCritter`**

Change `CelebratingTrio(animal: Animal, didWin: Boolean)` to stop building a `CritterShape` up front; instead compute `val eyeStyle = if (didWin) EyeStyle.STAR else EyeStyle.NORMAL` and pass `animal`, `RESULT_TEAM_COLOR`, and `eyeStyle` straight through to three `BouncingCritter(animal = animal, teamColor = RESULT_TEAM_COLOR, eyeStyle = eyeStyle)` calls. Change `BouncingCritter`'s signature to take those three params instead of `shape: CritterShape`, and call `Critter(animal = animal, teamColor = teamColor, eyeStyle = eyeStyle, leaning = false, modifier = ...)` inside. Remove the now-unused `critterShapeFor`/`CritterShape` imports.

- [ ] **Step 3: `WaitingForOpponentScreen.kt`**

Replace `Critter(shape = critterShapeFor(Animal.FOX, teamColor = WAITING_CRITTER_COLOR), modifier = ...)` with `Critter(animal = Animal.FOX, teamColor = WAITING_CRITTER_COLOR, modifier = ...)`. Remove the now-unused `critterShapeFor` import.

- [ ] **Step 4: `RosterPickScreen.kt`'s existing `Critter(...)` call**

Just enough to compile for now (the full rewrite is Task 11): replace `Critter(shape = critterShapeFor(animal, teamColor = UNASSIGNED_TEAM_COLOR), modifier = ...)` with `Critter(animal = animal, teamColor = UNASSIGNED_TEAM_COLOR, modifier = ...)`. Remove the now-unused `critterShapeFor` import.

- [ ] **Step 5: Run every affected screen's test suite**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.game.GameScreenTest" --tests "com.mathtugofwar.app.ui.result.ResultScreenTest" --tests "com.mathtugofwar.app.ui.waiting.WaitingForOpponentScreenTest" --tests "com.mathtugofwar.app.ui.roster.RosterPickScreenTest" --tests "com.mathtugofwar.app.NavigationTest"`
Expected: PASS (no test in these files asserts on the old `CritterShape`/`mirrored` internals — they assert on test tags, text, and click behavior, which are unchanged)

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/game/GameScreen.kt app/src/main/java/com/mathtugofwar/app/ui/roster/RosterPickScreen.kt app/src/main/java/com/mathtugofwar/app/ui/result/ResultScreen.kt app/src/main/java/com/mathtugofwar/app/ui/waiting/WaitingForOpponentScreen.kt
git commit -m "refactor: switch every screen from CritterShape to the new per-animal Critter API"
```

---

### Task 10: Character showcase (docs/instruction.txt section 10 — Mandatory Visual Validation)

**Files:**
- Create: `app/src/main/java/com/mathtugofwar/app/ui/critter/CritterShowcaseScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/critter/CritterShowcaseScreenTest.kt`

**Interfaces:**
- Produces: `@Composable fun CritterShowcaseScreen(modifier: Modifier = Modifier)` — all seven `Animal`s, same scale, same pose (`leaning = true`, so the pulling pose is what's being validated, per section 10), facing right, against a plain white background, each with a `testTag("showcase-$animal")` and a text label underneath naming it (reuses the layout idea from the old `RosterPickScreen`, but no selection/click behavior — purely a validation view, not reachable from app navigation).
- Also annotate it `@Preview(showBackground = true)` with a no-arg wrapper (`@Preview @Composable private fun CritterShowcasePreview() = CritterShowcaseScreen()`) so the human partner can open it in Android Studio's design preview pane without running the app — this is this plan's answer to "visual correctness cannot be verified by automated tests here."

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun `shows all seven critters with their species name`() {
    composeRule.setContent { CritterShowcaseScreen() }
    Animal.entries.forEach { animal ->
        composeRule.onNodeWithTag("showcase-$animal").assertExists()
        composeRule.onNodeWithText(animal.name.lowercase().replaceFirstChar { it.uppercaseChar() }).assertExists()
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.critter.CritterShowcaseScreenTest"`
Expected: FAIL (unresolved reference `CritterShowcaseScreen`)

- [ ] **Step 3: Implement `CritterShowcaseScreen`**

A `Column` (or `LazyColumn`/`FlowRow` if seven don't comfortably fit one row — a 4+3 wrap, matching the old `RosterPickScreen`'s `GRID_COLUMNS = 4` pattern, is a reasonable default) on a plain white `Box`, each animal as `Critter(animal = animal, teamColor = Color.Gray, leaning = true, modifier = Modifier.size(100.dp).testTag("showcase-$animal"))` with a `Text` label below it.

- [ ] **Step 4: Run the test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.critter.CritterShowcaseScreenTest"`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/critter/CritterShowcaseScreen.kt app/src/test/java/com/mathtugofwar/app/ui/critter/CritterShowcaseScreenTest.kt
git commit -m "feat: add a character showcase screen for visual validation (Preview-only, not wired into navigation)"
```

---

### Task 11: `RosterPickScreen` fixes (#5 — label, back navigation, heading, centering, background; contrast and eyes resolved by Task 9's new art)

**Files:**
- Modify: `app/src/main/java/com/mathtugofwar/app/ui/roster/RosterPickScreen.kt`
- Test: `app/src/test/java/com/mathtugofwar/app/ui/roster/RosterPickScreenTest.kt`

**Interfaces:**
- Modifies: `@Composable fun RosterPickScreen(onPicked: (Animal) -> Unit, onBack: () -> Unit = {})` — adds the one new callback parameter `RosterPickScreenTest`'s existing calls (which don't pass `onBack`) still compile unchanged.
- Consumes: `Critter` (Task 1), `ForestBackground`, `PlankButton`, `WoodCard` (existing, from `ui.theme`), `Parchment` (existing color, from `WoodPalette.kt` — the uniform contrast backdrop).

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test
fun `shows a heading and each animal's species label`() {
    composeRule.setContent { RosterPickScreen(onPicked = {}) }
    composeRule.onNodeWithText("Choose your animal").assertExists()
    Animal.entries.forEach { animal ->
        composeRule.onNodeWithText(animal.name.lowercase().replaceFirstChar { it.uppercaseChar() }).assertExists()
    }
}

@Test
fun `Back to Menu calls onBack`() {
    var backCalled = false
    composeRule.setContent { RosterPickScreen(onPicked = {}, onBack = { backCalled = true }) }
    composeRule.onNodeWithText("Back to Menu").performClick()
    assertTrue(backCalled)
}
```
(Add `onNodeWithText`, `performClick`, `assertTrue` imports as needed — `onNodeWithTag`/`onPicked` tests already exist and are unaffected.)

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.roster.RosterPickScreenTest"`
Expected: FAIL (no heading, no species labels, no "Back to Menu" button, no `onBack` parameter yet)

- [ ] **Step 3: Rewrite `RosterPickScreen`**

- Add `onBack: () -> Unit = {}` parameter and a `PlankButton(onClick = onBack) { Text("Back to Menu") }` (placed above or below the grid — e.g. right after the heading).
- Add `Text("Choose your animal", style = MaterialTheme.typography.headlineSmall)` above the grid.
- Under each `WoodCard`, add `Text(animal.name.lowercase().replaceFirstChar { it.uppercaseChar() })`.
- Give every card a uniform light backdrop behind the critter for contrast against `CardWood` — e.g. a `Box` with a `Parchment`-colored circle (`Modifier.background(Parchment, CircleShape)`) sized slightly smaller than the card, with the `Critter` drawn on top of it — rather than guessing which species still need it.
- Wrap the whole content `Column` in `Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)` with `verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)` (the pattern used elsewhere in this codebase for screen centering), and add a `verticalScroll` as a safety net the same way `ResultScreen`/`LobbyScreen`/`DifficultyPickScreen` do (per the `worktree-ui-theme-cleanup` branch's hard-won lesson that centered content without a scroll safety net can push content out of reach on short viewports) — note in the ledger that this mirrors a fix from that other, not-yet-merged branch, reimplemented here rather than depended on.
- Leave the background as `ForestBackground` per this plan's Global Constraints (not `JungleBackground`).

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.mathtugofwar.app.ui.roster.RosterPickScreenTest"`
Expected: PASS

- [ ] **Step 5: Run the full suite**

Run: `./gradlew testDebugUnitTest`
Expected: PASS

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/mathtugofwar/app/ui/roster/RosterPickScreen.kt app/src/test/java/com/mathtugofwar/app/ui/roster/RosterPickScreenTest.kt
git commit -m "fix: animal selection screen gets labels, back navigation, heading, and centering"
```
