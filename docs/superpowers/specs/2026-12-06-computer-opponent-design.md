# Math Tug-of-War — Computer Opponent (Solo Mode)

## Intent

Let one kid genuinely play the match, not just practice, when a second
phone/player isn't available: a "Play vs Computer" mode where the
computer is a real opponent pulling the rope, not a drill or tutorial.

## Goals

- A new, fully local "Play vs Computer" entry point from the lobby
  that needs no second device, no Nearby Connections permissions, and
  no pairing/discovery step.
- The computer plays as a genuine opponent whose toughness starts fair
  and ramps up toward hard over the course of the match, so early pulls
  are forgiving and the game tightens as it goes.
- Reuses the existing roster-pick, difficulty-pick, match, and result
  screens unchanged; from the player's side, solo mode looks and feels
  like the same game, just without a second phone.

## Non-goals

- No manual computer-difficulty picker (easy/medium/hard selection).
- No visible equation for the computer — it never displays or "solves"
  a problem on screen, since there's no second screen to show it on.
- No persistent stats, streaks, or leaderboard tied to solo results.
- No change to two-player mode's behavior, screens, or protocol.

## Anti-goals

- Solo mode must never request Bluetooth/location/nearby-device
  permissions — that would defeat the entire point of "no second
  phone needed."
- The difficulty ramp must never feel like it eases off mid-match once
  it has ramped up; it only resets at the start of a fresh match
  (including Rematch), never partway through one.

## Prior art

This project's own two-player match loop, `GameEngine`, and win/loss
screens (`2026-12-05-math-tug-of-war-design.md`) — solo mode is built
as a second way to populate the existing engine, not a new game.

## Constraints

- Must not require building any actual equation-solving logic for the
  computer — its "skill" is expressed purely as pacing, not as
  answering real problems.
- Must fit inside the existing `ConnectionTransport` interface so
  `GameEngine` requires no changes and keeps its single invariant: the
  non-host side never computes match state, it only reports events.

## Approaches considered

1. **`ComputerOpponentTransport : ConnectionTransport`** — a transport
   implementation that "connects" instantly and feeds itself synthetic
   `CorrectAnswer(side = GUEST)` messages on a ramping timer, consumed
   by an unmodified host-side `GameEngine`. **Decided.**
2. A parallel `SoloGameEngine` outside the transport abstraction, with
   its own copy of the match/tie-break logic. Rejected: duplicates
   `GameEngine` for no real benefit and risks the two engines drifting
   apart over time.
3. Driving both sides' correct-answer events straight from
   `GameScreen` (the UI layer) on a timer. Rejected: breaks the
   existing invariant that only `GameEngine` ever decides match state,
   and would make the UI responsible for game logic it currently isn't.

## Decided

- **Entry point:** a new "Play vs Computer" option in `LobbyScreen`
  alongside "Host Game"/"Join Game". Selecting it skips the permission
  request, discovery, and `WaitingForOpponentScreen` entirely.
- **Flow:** `RosterPickScreen` (mine) → `DifficultyPickScreen` (mine)
  → `GameScreen`, the same screens two-player mode uses. The
  computer's team is auto-assigned a random animal from the roster
  each match, rather than asking the player to pick for both sides.
- **Opponent mechanics:** `ComputerOpponentTransport` reports
  `ConnectionStatus.CONNECTED` immediately on construction. It runs a
  coroutine that, on an interval, pushes a synthetic
  `CorrectAnswer(side = GUEST)` into its own incoming-message flow —
  exactly the message a real guest's tap would produce. `GameEngine`
  consumes it unmodified.
- **Fits the existing wire protocol, not just `CorrectAnswer`:**
  `Navigation.kt`'s host flow waits on a received `RosterPick(GUEST,
  animal)` and `ReadyToStart(GUEST)` before it ever leaves
  `WaitingForOpponentScreen` — exactly as it does for a real guest.
  `ComputerOpponentTransport` synthesizes those two messages itself
  right after connecting (picking the random opponent animal at that
  point), so `Navigation.kt` and `GameEngine` need zero changes and
  `WaitingForOpponentScreen` is skipped the same way it would be if a
  guest joined and locked in instantly.
- **Detecting a pull to drive the ramp:** `GameEngine` never routes the
  host's own `submitCorrectAnswer()` through `transport.send()` — the
  only thing it sends after *any* applied correct answer (host's or
  guest's) is a `MatchStateUpdate`. So `ComputerOpponentTransport`
  decodes `GameMessage.MatchStateUpdate` out of the bytes passed to its
  own `send()` override and reacts to `pullCount` changes to re-time
  its ramp. This needs no new API on `ConnectionTransport` or
  `GameEngine`.
- **Ramp:** the interval between computer pulls starts at a generous
  baseline (fair) and shortens by a fixed factor every time *either*
  side scores a pull, floored at a minimum interval (hard).
- **Ramp reset:** rather than keeping one `ComputerOpponentTransport`
  alive across games (the two-player design's choice, made because a
  real connection is worth preserving), a fresh instance is constructed
  for every match, the same way `Navigation.kt` already discards and
  rebuilds `GameEngine` on every `startMatch()`. A solo match has no
  real connection worth keeping, so this gets the "resets only at a
  fresh match, including Rematch" anti-goal for free, with no extra
  reset method needed on the transport.
- **Win/loss/rematch:** `ResultScreen`, "Play Again", and "Choose New
  Team" behave exactly as in two-player mode; "Play Again" restarts
  the ramp fresh.

## What's left to the builder

- The exact baseline/floor interval values and the per-pull shrink
  factor — these need playtesting to feel genuinely "fair" early and
  "hard" late; not derivable from first principles.
- Whether the random opponent-animal pick avoids repeating the
  previous match's animal, or is a plain uniform random pick each time.
