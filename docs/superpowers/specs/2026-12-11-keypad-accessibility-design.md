# Keypad accessibility: OK/Backspace redesign

## Intent and why

Early player feedback: the "OK" and "Backspace" keys in `GameScreen`'s in-match keypad are not
easily accessible. Today both sit in the grid's last row, same 44dp size and equal weight as every
digit key (`Keypad` in `GameScreen.kt`) — OK is only distinguished by a green tint. We mocked up
three directions in the browser (full game-screen context) and the player picked **Option B: near
the result**.

## Goals

- Make OK a prominent, bigger, standalone action, positioned closer to the equation/answer the
  player is already looking at, so confirming an answer doesn't require a reach down into the
  grid's corner.
- Make Backspace a quick fix-up right where the mistake is visible (inside the typed-answer box),
  instead of a same-sized grid key competing visually with the digits.
- Give the bottom-most key breathing room above the device's gesture/navigation safe area, as a
  deliberate visual margin, not just whatever the system inset happens to report.

## Non-goals

- No change to digit key behavior, size, or the 1-9/0 grid's input logic.
- No change to equation generation, scoring, or the countdown gating.
- No change to any other screen.
- Not addressing short/small-window layout. This feature adds ~94dp of fixed-height content
  (the 56dp submit bar + its spacing, the 16dp extra bottom margin, and the answer panel growing to
  fit the 44dp inline Backspace button). Below roughly 536dp of window height, the digit grid can be
  pushed far enough down that `keypad-digit-0` is clipped off-screen and untappable (confirmed via a
  Robolectric probe at `w360dp-h470dp`; see the keypad-accessibility plan's ledger for the
  measurements). This was an accidental gap surfaced by this feature's final review, not a
  considered trade-off — ensuring the full keypad stays on-screen on short windows (e.g. a minimum
  `RopeScene` height with scrollable content, or a more compact layout below some breakpoint) is
  left for a follow-up change.

## Anti-goals

- Don't change what `onDigit`/`onBackspace`/`onSubmit` do — only where/how their buttons are drawn.
- Don't lose the `enabled = countdownSecondsLeft == 0` gating on any of the three actions.
- Don't break existing `testTag`s that current tests rely on (`keypad-digit-N`, `keypad-submit`);
  `GameScreenTest` has no test for `keypad-backspace` today, so that tag is free to move with it.

## Constraints

- Must keep working inside the existing `Column` that's already wrapped in
  `.windowInsetsPadding(WindowInsets.safeDrawing)` plus a uniform `12.dp` padding — that's the
  existing safe-area handling for status bar/gesture nav; this change adds a deliberate extra
  margin on top of it (see below), it doesn't replace it.
- Reuses existing building blocks (`PlankPanel`, `PlankButton`, `WoodenPlankStyle`) — no new visual
  system.

## Approaches considered

- **A — Bigger action bar.** Keep digits as a pure grid (1-9, then 0 alone); move Backspace/OK to
  their own full-width row below, ~1.3x taller than a digit key. Trade-off: fixes "too small" but
  the two keys are still down at the bottom, same travel distance as today.
- **B — Near the result (chosen).** Backspace becomes a small icon inside the answer-input plank
  itself; OK becomes one big full-width bar directly under the answer, above the pure-digit grid.
  Trade-off: OK needs noticeably less reach and more visual weight; Backspace sits exactly where a
  mistake is seen. Costs a little more vertical space (one extra bar).
- **C — Side action rail.** Digits narrow into a tighter block; OK/Backspace become a tall stacked
  pair on the right edge. Trade-off: fixes reach consistency (always same thumb spot) but narrows
  every digit key and reads as a bigger layout departure.

Picked **B**: it directly answers "not accessible" for both keys without touching the digit grid's
familiar 3-wide shape, and it's the smallest visual departure from today's screen.

## The decided design

- **Digit grid**: unchanged in spirit — digits 1-9 in three rows of three, `0` alone on a fourth
  row spanning the full width. Same `KEY_HEIGHT` (44dp) and styling as today.
- **Backspace**: moves into the existing answer-input `PlankPanel`, as a small icon-only button
  docked at its trailing edge (the plank's text stays left-aligned instead of centered, to make
  room). Same `onBackspace` callback, same `testTag("keypad-backspace")`.
- **OK**: becomes its own standalone full-width button, placed between the answer-input plank and
  the digit grid. Taller than a digit key (my call: 56.dp vs 44.dp) and keeps today's green tint
  (`WoodenPlankStyle.Default.tinted(HostTeamColor)`). Same `onSubmit` callback, same
  `testTag("keypad-submit")`.
- **Bottom safe-area margin**: add an explicit `16.dp` of extra bottom spacing after the digit grid
  (my call), on top of the existing `safeDrawing` inset + `12.dp` Column padding — so the `0` row
  never reads as flush against a gesture bar even on devices where the system-reported inset is
  small.

## What's left to the builder

- Exact small spacing/padding tuning around the relocated Backspace icon inside the answer plank
  (e.g. its own hit-target size) — keep it comfortably tappable (44dp square is a reasonable floor,
  matching `HomeButton`'s existing icon-button pattern).
- Whether the answer-input plank's text needs a new `testTag` distinction or keeps
  `testTag("answer-input")` on the same text node (expected: yes, keep it — only its alignment and
  a sibling icon button change).
- TDD per `superpowers:test-driven-development`: write/extend `GameScreenTest` first (existing tests
  already assert on `keypad-digit-N`/`keypad-submit`/`answer-input` tags and must keep passing
  unchanged; no new test is strictly required by this change beyond keeping those green, but a
  render-smoke check that `keypad-backspace` still exists and is tappable is worth adding).
