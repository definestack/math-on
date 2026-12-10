# Math Tug-of-War — Computer Difficulty Levels

## Intent

Play vs Computer currently has one, unchangeable pace for the computer's
pulling, and it is tuned hard: the ramp starts at a 4s interval and
tightens on every pull (either side's) down to a 2s floor, regardless of
which math level the player picked. Kids who can't out-pace that lose
every time and get discouraged from trying solo mode again. This adds a
choice of computer toughness, independent of math level, so a kid can
dial the opponent down without being forced into easier math to get
there.

## Goals

- A new "Computer Strength" choice — Beginner, Intermediate, Hard — that
  changes only how fast the computer pulls (its `ComputerOpponentRamp`
  starting pace, how quickly it tightens, and its fastest floor pace).
  Hard is today's existing, unchanged behavior.
- Fully independent of the existing math-level (`DifficultyTier`) choice:
  a player can pair any math level with any computer strength, e.g.
  Forest math with a Beginner-paced opponent.
- Shown only in solo play, as its own screen, right after picking math
  level and before the match starts. Two-player matches never see it.
- Picked fresh every time the player backs out to "Choose New Team";
  carried over unchanged through "Play Again," exactly like the existing
  math-level pick already behaves.

## Non-goals

- No change to math-question generation or `EquationGenerator` — Hard
  strength must produce bit-for-bit the same ramp behavior as today.
- No change to two-player mode's screens, protocol, or behavior.
- No persistent memory of a player's last-chosen strength across app
  restarts or across matches started fresh from the Lobby — it is picked
  anew each time solo play is entered, same lifecycle as math level.

## Anti-goals

- The two choices (math level, computer strength) must never be
  presented on the same screen or worded in a way that could make a kid
  think they're the same setting — that's the confusion this design
  exists to avoid.
- Hard must never regress: existing `ComputerOpponentRamp`/
  `ComputerOpponentTransport` tests that pin today's baseline/floor/
  factor values must keep passing unchanged.

## Prior art

- `2026-12-06-computer-opponent-design.md`, which built solo mode and
  explicitly scoped out a difficulty picker ("No manual
  computer-difficulty picker (easy/medium/hard selection)") as a
  non-goal at the time. This design revisits that call.
- `DifficultyPickScreen`/`DifficultyTier` — the existing math-level
  picker this new screen is visually and structurally modeled on (one
  screen, one list of `WoodCard`s, tap-to-pick-and-advance, no separate
  Confirm step).

## Constraints

- Must not touch `GameEngine`, the wire protocol (`GameMessage`), or
  anything `MessageRouter` does — strength is a purely local, solo-only
  setting with nothing to synchronize (there is no second real player).
- Must preserve the existing guarantee that a fresh match (first match,
  or any Rematch) always resets the ramp to a fair starting pace — now
  "fair" means whatever pace the chosen strength defines, not always the
  current hard-coded baseline.

## Approaches considered

1. **Separate "Computer Strength" axis, independent of math level**
   (decided in conversation): a new setting that only reconfigures the
   ramp. Lets a kid mix any math level with any opponent pace.
2. **Bundle both into one choice per level** (e.g. "Beginner" means
   easier math *and* a slower computer). Rejected: conflates two
   unrelated skills (arithmetic vs. keypad speed) and doesn't reliably
   fix the actual complaint — a kid could still want hard math with a
   forgiving opponent, or vice versa.
3. **Pick strength on the Lobby screen**, before Roster/Animal picking.
   Rejected: math level already follows the player through Roster ->
   Difficulty picking on every new match, and strength should follow
   the same lifecycle rather than being locked in earlier and requiring
   a trip all the way back to the Lobby to change.
4. **Fold strength into the existing `DifficultyPickScreen`** as a
   second question on the same screen. Rejected directly by an
   anti-goal above: risks reading as the same setting as math level.

## Decided

- **New domain type**, `ComputerStrength` (mirrors `DifficultyTier`'s
  shape): `BEGINNER`, `INTERMEDIATE`, `HARD`, each with an emoji,
  display name, and short description, e.g. "Hard" = "The full-speed
  computer — tightens fast, no mercy." Exact copy is the builder's call.
- **New screen**, `ComputerStrengthPickScreen` (own package, e.g.
  `ui.strength`), modeled directly on `DifficultyPickScreen`: a
  `WoodCard` per strength, tap-to-pick-and-advance, a Home button. Three
  cards instead of four, otherwise the same visual language.
- **Flow placement**: inserted only for solo play, between
  `Screen.DifficultyPick` and the existing start-match handshake.
  Two-player's `Screen.DifficultyPick -> onLocalDifficultyPicked(...)`
  path is untouched; the solo path instead goes to a new
  `Screen.ComputerStrengthPick(myAnimal, myTier)`, whose `onPicked`
  applies the chosen strength to the active `ComputerOpponentTransport`
  and then calls `onLocalDifficultyPicked(myAnimal, myTier)` exactly as
  before. `Navigation.kt` already branches HOST-vs-GUEST at
  `Screen.DifficultyPick`'s `onPicked`; this adds a second branch there
  on whether `activeTransport is ComputerOpponentTransport`.
- **Applying the choice to the ramp**: `ComputerOpponentTransport` holds
  its `ComputerOpponentRamp` as a `var` instead of a constructor-only
  `val`, with a new method (e.g. `applyStrength(ramp: ComputerOpponentRamp)`)
  that replaces it and does what `resetRamp()` already does (reset to
  baseline, cancel and restart the timer). `startMatch()`'s existing
  `resetRamp()` call on every match/rematch then keeps resetting to
  *whichever* ramp was last configured — so "Play Again" naturally keeps
  the chosen strength, and "Choose New Team" naturally re-asks for it,
  with no new state threaded through `Screen.Game`/`Screen.Result`.
  `ComputerOpponentRamp`'s existing `baselineMs`/`floorMs`/`factor`
  constructor parameters are reused as-is — a strength just picks a
  different set of them; the enum-to-ramp mapping is a small factory
  (e.g. `ComputerOpponentRamp.forStrength(strength)`), with `HARD`
  mapped to today's existing `DEFAULT_*` constants unchanged.

## What's left to the builder

- Exact baseline/floor/factor for Beginner and Intermediate — a
  playtesting target, same as how Hard's own numbers were tuned
  (`ComputerOpponentRamp`'s existing review-finding comment). A
  reasonable starting point to tune from: Beginner noticeably slower
  and with a higher floor than Hard (e.g. roughly double the baseline
  and floor, a gentler per-pull factor), Intermediate in between.
- Card copy/emoji for the three `ComputerStrength` entries.
- Where exactly `ComputerOpponentRamp.forStrength` (or equivalent) lives
  — a companion factory, a method on `ComputerStrength`, or a small
  standalone mapping function are all fine.
