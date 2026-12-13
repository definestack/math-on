# Stats screen redesign

## Intent

The current `StatsScreen` (vs Friends/vs Computer tab switch over four small
hanging cards — Wins%, Losses%, Aborted%, Total Games) reads as sparse: the
four cards occupy roughly the top half of the screen and the rest is empty
grass-floor background, for very little information. The user wants a
denser, more informative screen that shows Win/Loss%, Aborted matches, and
Total matches against both Computer and Person at once, plus each
opponent's last-5 match streak, in the app's jungle/wood theme.

## Goals

- Show, per opponent kind (vs Friends, vs Computer), in one glance without
  tapping a toggle: Win%, Loss%, Aborted%, Total games, and the last 5
  match outcomes (most recent streak).
- Visually consistent with the rest of the app: same title typography/
  placement/padding as `SettingsScreen`/`HelpScreen`/`LobbyScreen`
  (`MaterialTheme.typography.headlineSmall`-equivalent, uniform 16dp
  padding, `Arrangement.spacedBy(16.dp)`), same `HomeButton` placement
  (top-end, 16dp padding), same wood-plank material
  (`Modifier.woodenPlank`/`WoodenPlankStyle.Default`) used by every other
  card in the app.
- Fill the screen's space meaningfully rather than leaving dead background
  below the content.

## Non-goals / anti-goals

- No per-match history log, timestamps, or difficulty/animal breakdown —
  only the existing aggregate win/loss/aborted counts plus a new capped
  last-5 outcome list per opponent kind.
- Not a dashboard/analytics screen — stays a single simple screen, reachable
  only from the Lobby, same as today.
- Must not introduce a visualization whose meaning is ambiguous or requires
  the viewer to infer a direction (ruled out during mockup review: an
  earlier rope-gauge "knot position = win%" idea read backwards — the knot
  sat closer to the losing side's flag at a winning record — and was
  dropped in favor of a direct proportional encoding).
- Must not use colors that clash with the muted wood/jungle palette —
  ruled out plain stoplight red/green in favor of colors already defined in
  `WoodPalette.kt`.

## Constraints

- `OpponentRecord` (`MatchStats.kt`) currently only tracks running
  `wins`/`losses`/`aborted` counts — no outcome history exists yet. Showing
  "last 5" requires adding a capped rolling list of outcomes to the model.
- `SharedPreferencesStatsStore` persists `MatchStats` to `SharedPreferences`;
  adding a field means a persisted-format migration that must not lose
  existing win/loss/aborted totals for existing installs. Existing
  installs will have correct totals but an empty streak list at first,
  since no history exists for matches recorded before this ships — this is
  expected, not a bug, and doesn't need a backfill.
- Must match the existing per-screen convention (`Box` + `JungleBackground`
  + scrollable `Column` + top-right `HomeButton` back to the Lobby).
- No new icon/image assets — this app draws all iconography as hand-drawn
  Compose `Canvas` shapes (see `WoodPalette.kt`'s glyphs); any new visual
  element (the proportional bar, streak pips) is built the same way, not as
  an image asset.

## Approaches considered

Three layout approaches were mocked up and shown to the user:

1. **Rope gauge + toggle** — keep today's vs Friends/vs Computer tab
   switch, replace the four small cards with one richer scoreboard panel.
   Still requires tapping to compare opponents.
2. **Stacked scorecards** (chosen) — drop the toggle; both opponents'
   scoreboards stack vertically, visible without tapping. Costs a bit of
   scrolling.
3. **Side-by-side columns** — one panel split into two columns, best
   at-a-glance comparison, but text and streak pips run too small on a
   real phone width.

The user picked **Stacked Scorecards**: it satisfies "show ... vs both
Computer and Person" without a toggle, and each card has enough width to
stay legible.

For the Win/Loss/Aborted visualization within each scorecard, five variants
were mocked up:

- **A — corrected rope gauge**: fixes the original tug-of-war knot-position
  idea's direction bug, but position-based encoding still requires the
  viewer to interpret a direction.
- **B — segmented bar** (chosen): one pill-shaped bar split into three
  proportional segments (win/loss/aborted) plus a small legend. Direct
  proportional encoding, unambiguous, and replaces both the rope gauge and
  the separate Loss/Abort/Total chip row, so the card is simpler overall.
- **C — donut badge**: same proportional idea as a ring with win% in the
  center hole; a reasonable alternative but adds a bigger focal element
  than the card needs.
- **D — three independent rings**: one ring per metric, each filled to its
  own percentage; clear per-metric but wider than a single bar.
- **E — rope-ended bar**: B's bar with rope-bead end caps for more "rope"
  flavor; dropped once the plain bar (B) was picked, to keep the card
  simple.

Color mapping was revised after feedback that plain stoplight red/green
stood out against the muted wood palette: Win uses `HostTeamColor`
(`#3E7D44`, already the "you" identity color), Loss uses `GuestTeamColor`
(`#D99A2B`, already the "other side" identity color — this also reads
naturally for the tug-of-war framing, since the bar is colored by which
team pulled it), and Aborted uses `RockColor` (`#ADAFA6`, from the jungle
backdrop's rocks) instead of an invented gray.

## What's decided

- `OpponentRecord` (`stats/MatchStats.kt`) gains a capped last-5 outcome
  history, e.g. `val recentOutcomes: List<MatchOutcome> = emptyList()`,
  oldest-first, appended on `withOutcome` and trimmed to the most recent 5
  (`(recentOutcomes + outcome).takeLast(5)`). Shown left-to-right
  oldest→newest, so the rightmost pip is the most recent result (matches
  the "current streak" framing used in the mockup).
- `SharedPreferencesStatsStore` migrates its persisted format to include
  the new field, defaulting to an empty list when reading data saved before
  this change (no backfill, no data loss of existing counts).
- `StatsScreen.kt` is rewritten: no more `OpponentKind` tab state, no
  `TreeBranch`, no `HangingCard`/rope-hanging visuals. Layout becomes:
  - Title "Stats" using the same typography/placement/padding convention
    as `SettingsScreen`/`HelpScreen` (`headlineSmall`-equivalent, 16dp
    padding, 16dp vertical spacing between the title and each card).
  - Two scorecards, one per `OpponentKind` (vs Friends, then vs Computer),
    each a `WoodenPlank`/`WoodCard`-style card (real `Modifier.woodenPlank`
    texture — grain, bevel, jittered corners — not a flat fill) containing:
    - Header row: opponent glyph (`PeopleGlyph`/`ComputerGlyph`) + label,
      and the total game count (e.g. "25 games") at the trailing end.
    - The segmented win/loss/aborted bar (new composable, e.g.
      `OutcomeBar`), using `HostTeamColor`/`GuestTeamColor`/`RockColor`.
    - A small legend row below the bar: colored dot + "Win NN%" / "Loss
      NN%" / "Abort NN%".
    - "Last 5" label and a row of 5 small pips (new composable, reusing the
      existing glyph style) colored the same way, win/loss only (an
      aborted match's glyph/color still needs picking — left to the
      builder, see below).
  - `HomeButton` unchanged: top-end, 16dp padding.
- No `OpponentKind` selection state remains in `StatsScreen` — both cards
  always render from the current `MatchStats`.
- **Empty states** (confirmed with the user — this covers both a genuinely
  new `OpponentRecord` with `total == 0`, and the very common post-upgrade
  case of a non-zero `total` but an empty `recentOutcomes`, since history
  isn't backfilled):
  - The outcome bar: when `total == 0`, render one flat, neutral-toned
    segment spanning the full width (not three zero-width segments — avoids
    the win/loss/abort weights all being 0, which a naive `Row` built from
    three `weight(pct)` children would render as a 0/0 case) with the
    legend row replaced by a single "No games yet" line instead of the
    three percentage entries.
  - The last-5 pip row: whenever there are fewer than 5 outcomes to show
    (including zero), always render exactly 5 pips, filling the missing
    ones with a hollow/outline placeholder style (not a 6th color, just an
    unfilled ring) rather than rendering fewer pips. This keeps both
    scorecards the same height and shape regardless of how much history
    either opponent kind has.

## What's left to the builder

- Naming for the two new composables (the segmented bar, the streak-pip
  row) and where they live (likely alongside `StatsScreen.kt` or promoted
  to `WoodPalette.kt` if other screens could reuse them later — no other
  screen needs them today, so a local private composable is fine to start).
- Exact dp sizing/corner-radius/border treatment of the bar and pips —
  match `WoodenPlankStyle.Default`'s existing proportions; the mockup's
  pixel values are a starting point, not exact dp specs.
- How an **aborted** match should render in the last-5 pip row (the mockup
  only showed win/loss pips in the streak; aborted matches need their own
  pip treatment — e.g. `RockColor` fill with a small flag glyph, consistent
  with the bar's aborted segment color).
- Exact color/opacity for the empty-state neutral bar segment and the
  hollow placeholder pip outline — something muted and clearly "no data"
  rather than any of the three live outcome colors (e.g. `RopeColor` or
  `PlankText` at low opacity are reasonable starting points).
- Exact migration code for `SharedPreferencesStatsStore` (key name,
  JSON/serialization approach for the outcome list) — follow whatever
  pattern the existing `wins`/`losses`/`aborted` fields already use there.
- Tests: `StatsScreenTest` updates for the new layout (both scorecards
  render without needing a tab tap; bar/legend percentages match
  `OpponentRecord.percentOf`; last-5 pips reflect `recentOutcomes`; a
  `total == 0` record renders the neutral empty-state bar instead of
  dividing by zero; fewer than 5 outcomes still renders exactly 5 pips with
  hollow placeholders filling the gap), plus `MatchStatsTest`/
  `StatsStoreTest` coverage for the new history field and its migration
  default.
