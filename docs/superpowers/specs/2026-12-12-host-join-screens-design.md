# Host/Join: dedicated screens instead of inline lists

## Intent and why

Feedback: on the Lobby, tapping "Host Game" or "Join Game" doesn't go anywhere -- both buttons
just lock in on the same screen (`LobbyScreen` in `ui/lobby/LobbyScreen.kt`), and for "Join Game",
discovered host names get appended inline below the existing button rows. That inline append is
the specific confusion reported: a growing list mixed in with the Stats/Settings row reads as
clutter, not a dedicated step. We mocked up three screens in the browser (Hosting, Choose-a-host
populated, Choose-a-host searching) and the direction was approved, with one correction: match the
app's actual wood-plank/jungle theme (the CSS mockup was a rough stand-in, acceptable for the demo
but not for the real screens).

## Goals

- Tapping "Host Game" moves the player to a dedicated "Waiting for opponent..." screen that shows
  "Host: `<name>`", so they know what to tell their friend to look for.
- Tapping "Join Game" moves the player to a dedicated "Choose a host" screen listing discovered
  host names, instead of appending them to the Lobby.
- Both new screens use the app's real, existing wood/jungle visual system -- not a reskin, the
  actual components.

## Non-goals

- No change to the pairing/transport logic: `IncomingConnectionGate`/`OutgoingConnectionGate`,
  attempt bookkeeping, the permission-request flow, or start-failure handling. Only what's rendered,
  and when, changes.
- No change to `WaitingForOpponentScreen` (the later wait, after difficulty-pick, before a match
  starts) or anything past the Lobby. It's a different step with its own "Waiting for opponent..."
  text; the two screens are never shown at the same time, so reusing that phrase for the new
  Hosting screen (as asked for) is fine.
- No change to the authentication-code confirmation dialogs' content or behavior.
- No change to `Navigation.kt` / `MathTugOfWarApp`'s `Screen` sealed interface -- `Screen.Lobby`
  still covers all of this; see Approaches below.

## Anti-goals

- Don't leave Play vs Computer, Stats, or Settings tappable while hosting or choosing a host --
  that would reopen the exact regression `LobbyScreenTest`'s "Play vs Computer is disabled while a
  Host or Join attempt is in progress" guards against, and contradicts making these single-purpose
  screens.
- Don't change `IncomingConnectionGate`'s lazy-construction invariant (built only when "Host Game"
  is actually tapped -- see the existing warning in `LobbyScreen`'s docstring about
  `NearbyConnectionsTransport` inferring its role from whether a host callback was ever registered).
- Don't introduce a new visual primitive (spinner, progress bar) that isn't already part of this
  app's component set.

## Constraints

- Reuse existing building blocks only: `JungleBackground`, `PlankButton`, `PlankPanel`,
  `HomeButton`, `ForestDialog`, and the `Critter(Animal.FOX, ...)` bounce animation already written
  for `WaitingForOpponentScreen`. No new visual system -- the browser mockup's CSS gradients were
  only a stand-in for these real composables.
- Must keep working inside the state machine `LobbyScreen` already documents and implements:
  `isHost`/`gate`/`outgoingGate`/`discoveredEndpoints`/`errorMessage`/`attempt`/`endAttempt`. None
  of that bookkeeping changes.

## Approaches considered

- **A -- Promote to top-level screens.** Add `Screen.Hosting`/`Screen.ChooseHost` to
  `Navigation.kt`'s sealed interface and lift the pairing state out of `LobbyScreen` into
  `MathTugOfWarApp`. Trade-off: "proper" navigation, but a much bigger diff that moves
  well-tested, carefully-sequenced state (the lazy-gate-construction invariant, attempt bumping)
  across a file boundary for no functional gain -- real risk of breaking that invariant.
- **B -- In-place body swap (chosen).** Keep all pairing state and logic inside `LobbyScreen`
  exactly as today; only change which full-screen body it renders, based on the existing `isHost`
  value (`null` / `true` / `false`). `Screen.Lobby` remains the single navigation entry; the two new
  screens are reachable only by tapping Host/Join and always return to the main body via the
  existing `endAttempt`. Trade-off: smallest, lowest-risk diff; the new screens aren't independently
  navigable, which is fine since they never need to be.
- **C -- Animate in place.** Keep one screen, animate the button row out and the list in. Trade-off:
  doesn't actually solve the reported confusion (still reads as "stuff appearing on the Lobby") and
  doesn't match what was approved in the mockups. Rejected.

Picked **B**.

## The decided design

- `LobbyScreen` keeps its current state machine untouched. Its body becomes one of three mutually
  exclusive views based on `isHost`:
  - `isHost == null` -- today's main Lobby body, unchanged (You are: / action rows / Stats /
    Settings). `errorMessage` still renders here, since every failure path (`endAttempt`) resets
    `isHost` to `null` before the player sees it -- no error-display changes needed.
  - `isHost == true` -- new private `HostingScreen` body: bouncing gray
    `Critter(Animal.FOX, Color.Gray)` (same animation as `WaitingForOpponentScreen`'s, duplicated
    locally -- see "What's left to the builder"), heading "Waiting for opponent...", a `PlankPanel`
    reading "Host: `<name>`" (today's "You are:" panel, relabeled for this context), a small dim
    hint line "Tell your friend to look for this name", and a `HomeButton` (top-right,
    `testTag("home-button")`) that calls `endAttempt(null)`.
  - `isHost == false` -- new private `ChooseHostScreen` body: while `discoveredEndpoints` is empty,
    heading "Looking for hosts...", the same bouncing critter, and a dim hint "Make sure your
    friend tapped \"Host Game\""; once non-empty, heading "Choose a host" followed by the existing
    per-endpoint `PlankButton` list (unchanged tap behavior: `outgoingGate.request(...)`), in a
    scrollable column. Same `HomeButton` as Hosting.
- Both new bodies sit over the same `JungleBackground` the Lobby already uses.
- The two `ForestDialog` connection-request overlays (host-side and discoverer-side, with the
  authentication digits) are unchanged and continue to overlay whichever body is active.
- The bottom full-width "Back" text button is retired in favor of the icon-only `HomeButton` in the
  top-right corner, matching every other screen in the app (`WaitingForOpponentScreen`, `GameScreen`,
  `HelpScreen`, `SettingsScreen`) instead of Lobby being the one screen with a text Back button.
- Decided: Stats/Settings/Play vs Computer are not reachable from `HostingScreen`/`ChooseHostScreen`
  -- only Home. This matches the precedent `WaitingForOpponentScreen` already sets (Home-only) and
  keeps these as single-purpose screens. (Today Settings stays reachable mid-attempt; that goes
  away with this change.)

## What's left to the builder

- Whether to extract the bouncing-critter animation into one small shared internal helper (reused
  by `WaitingForOpponentScreen`, `HostingScreen`, and `ChooseHostScreen`'s searching state) or
  duplicate the ~15 lines three times. Leaning duplicate, per this project's "no premature
  abstraction" default, unless it turns out identical enough across all three to be an easy, honest
  extraction.
- Per `superpowers:test-driven-development`: rewrite the `LobbyScreenTest` cases that assumed
  Host/Join buttons stay visible-but-disabled after tapping (they now disappear, replaced by a new
  screen) -- specifically "a hosting start failure is shown...", "after a failed host attempt,
  Join really joins...", "a discovery start failure is shown...", "Back backs out of a chosen
  role...", "Play vs Computer is disabled while a Host or Join attempt is in progress", and
  "Settings stays enabled while a Host or Join attempt is in progress" (this last one flips to
  asserting Settings is *not present* during an attempt, per the decided design above).
- New coverage worth adding: `HostingScreen` shows "Host: `<name>`" and no
  Host/Join/Play-vs-Computer/Stats/Settings buttons; `ChooseHostScreen`'s empty vs. populated
  states; the Home button on both new screens aborts the attempt and returns to the main Lobby body
  with Host/Join enabled again.
