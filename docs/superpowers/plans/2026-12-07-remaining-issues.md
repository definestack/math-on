# Remaining issues: implementation plan

Single branch (`worktree-remaining-issues`), single PR, closing #13, #14, #11, #10 in that order.
Each is implemented with TDD (red/green) and committed separately on this branch before the next
starts, so the branch's history stays legible even though the PR is one squash-able unit.

Baseline at start: `f039525` (origin/main tip after PR #15/#16). Full `testDebugUnitTest` green.

## #13 — host-only difficulty pick (human vs human only)

`DifficultyTier`'s doc comment currently says "there is no single shared/host-chosen difficulty" —
that's the thing to change, for human-vs-human matches only. Play vs Computer is unaffected: the
human is always HOST there, and the computer opponent transport never looks at `DifficultyPick`.

`GameMessage.DifficultyPick(side, tier)` already exists in `GameMessage.kt` but nothing sends or
receives it today — wire it up instead of adding a new message type.

Navigation.kt changes:
- Add `Screen.GuestDifficultyNotice(myAnimal: Animal)` next to `Screen.DifficultyPick`.
- `Screen.RosterPick`'s `onPicked`: keep sending `RosterPick` as today, then branch on `mySide` —
  HOST goes to `Screen.DifficultyPick(animal)` (unchanged), GUEST goes to
  `Screen.GuestDifficultyNotice(animal)`.
- `MessageRouter` gains `_hostTierChoice: MutableStateFlow<DifficultyTier?>` (exposed read-only),
  set from `run()`'s message loop: `is GameMessage.DifficultyPick -> _hostTierChoice.value = message.tier`.
  Add `clearHostTierChoice()`, called from `goToNewTeam()` (covers both the local "Choose New Team"
  tap and the remote `NewTeamRequest` handler, since both route through `goToNewTeam()`) so a stale
  tier from the previous match never flashes on the guest's notice screen before the host's fresh
  pick arrives.
- New composable `DifficultyNoticeScreen(tier: DifficultyTier?, onContinue: () -> Unit)` in
  `ui/difficulty/DifficultyNoticeScreen.kt` (sibling of `DifficultyPickScreen.kt`, same
  `JungleBackground`/style conventions): while `tier == null` shows a short "Waiting for your
  friend to choose a difficulty…" message; once non-null, shows "Your friend chose: <displayName>"
  plus a "Continue" `PlankButton` that calls `onContinue`. Give the tier text a stable
  `testTag("host-tier-choice")` and the continue button whatever `onNodeWithText("Continue")` can
  find (match existing screens' convention of asserting on visible text, not tags, for buttons).
- Wire `Screen.GuestDifficultyNotice` in the `when` block: observe
  `router.hostTierChoice.collectAsState()`, render `DifficultyNoticeScreen(tier, onContinue = { ... })`.
  `onContinue` does what `onLocalDifficultyPicked`'s guest branch does today: send
  `GameMessage.ReadyToStart(Side.GUEST)` and move to `Screen.WaitingForOpponent(myAnimal, tier)`.
  Guard against `tier == null` (button shouldn't be reachable before it arrives, but don't crash if
  it is).
- `Screen.DifficultyPick`'s `onPicked` (host side): before calling `onLocalDifficultyPicked`, send
  `router.send(GameMessage.DifficultyPick(Side.HOST, tier))`.
- Update `DifficultyTier`'s doc comment and `MathTugOfWarApp`'s top doc comment (the
  `Lobby -> RosterPick -> DifficultyPick -> WaitingForOpponent -> ...` flow line and the paragraph
  about picks) to describe the new host-only-for-humans flow.

Tests (extend `NavigationTest.kt`, add a focused test or two): a host picking a tier sends
`DifficultyPick(HOST, tier)` and the guest only ever sees the notice screen, never
`DifficultyPickScreen`'s tier cards; the guest's notice updates from "waiting" text to "Your friend
chose: X" once the message arrives (test both arrival orders: message before vs after the guest
reaches the notice screen); tapping Continue sends `ReadyToStart(GUEST)` and reaches
`WaitingForOpponentScreen`; a full "Choose New Team" round trip doesn't leak the previous tier.
Play vs Computer path (reuse existing computer-opponent navigation test setup) must still reach
`equation-text` unchanged, since there the human is HOST and the computer never sends
`DifficultyPick`.

## #14 — 3-2-1 countdown, synchronized via the existing start handshake

No new network message. Both sides' `startMatch()` already only runs once the ReadyToStart
handshake completes (host: after picking *and* the guest's ReadyToStart; guest: on receiving the
host's ReadyToStart) — hang the countdown off that, purely locally in `GameScreen`, exactly as the
issue's own hint says.

`GameScreen.kt` changes:
- Add `private const val COUNTDOWN_STEP_MS = 1000L` and a private suspend `awaitFrames(durationMs: Long)`
  helper mirroring `Navigation.kt`'s existing `withFrameNanos`-loop splash timer (NOT
  `kotlinx.coroutines.delay` — delay() never resolves under `ComposeTestRule`'s auto-advancing
  clock, exactly the trap the splash timer's own comment already documents).
- Add `var countdownSecondsLeft by remember { mutableStateOf(3) }`. A `LaunchedEffect(Unit)` steps
  `for (remaining in 3 downTo 1) { countdownSecondsLeft = remaining; awaitFrames(COUNTDOWN_STEP_MS) }`
  then sets it to `0`. Because `Navigation.kt` already wraps each match's `GameScreen` in
  `key(match) { ... }`, a fresh countdown naturally starts on every match, including Play
  Again/Rematch — no extra plumbing needed there.
- Gate interactivity: pass `enabled = countdownSecondsLeft == 0` down through `Keypad` ->
  `KeypadKey` -> `PlankButton` (which already supports `enabled`), so no digit/backspace/submit tap
  registers during the countdown.
- Overlay: a centered large-text `Text` (e.g. `fontSize = 64.sp`, bold, `PlankText` or similar on a
  translucent `PlankDark`-ish backing) shown over `RopeScene` while `countdownSecondsLeft > 0`,
  `testTag("countdown-overlay")`, with the number itself `testTag("countdown-value")` so tests can
  assert the digit. Equation/answer panels can stay visible underneath (only the keypad needs
  gating) — simplest correct option, don't over-build this.

Tests (extend `GameScreenTest.kt`): on first composition, `countdown-value` shows "3" and a keypad
tap is a no-op (pullCount/engine state unchanged); advancing three `COUNTDOWN_STEP_MS`-worth of
frames (Robolectric/Compose test clock's `mainClock.advanceTimeBy`) ticks it down to "2", "1", then
the overlay disappears and keypad taps work normally. Also extend `NavigationTest.kt`'s rematch
test to assert a fresh countdown appears on the second match too (don't assume the first match's
countdown test alone proves the `key(match)` reset works end-to-end).

## #11 — local Win/Loss/Aborted stats, a Stats screen, and a real Quit

New package `com.mathtugofwar.app.stats`:
- `MatchOutcome` enum: `WIN, LOSS, ABORTED`.
- `OpponentKind` enum: `HUMAN, COMPUTER`.
- `data class OpponentRecord(val wins: Int = 0, val losses: Int = 0, val aborted: Int = 0)`.
- `data class MatchStats(val vsHuman: OpponentRecord = OpponentRecord(), val vsComputer: OpponentRecord = OpponentRecord())`.
- `interface StatsStore`:
  - `val stats: StateFlow<MatchStats>`
  - `fun recordOutcome(opponent: OpponentKind, outcome: MatchOutcome)`
  - `fun markMatchInProgress(opponent: OpponentKind)` — called once a match actually starts.
  - `fun clearMatchInProgress()` — called on every clean Win/Loss/Quit.
  - `fun reconcileDanglingMatch()` — called once at app start; if a marker was left set (previous
    process died mid-match), records it as `ABORTED` for that opponent kind and clears the marker.
- `SharedPreferencesStatsStore(context: Context) : StatsStore` — real implementation. Backing
  store is a single `SharedPreferences` file (`"match_stats"`, `MODE_PRIVATE`); six int keys
  (human/computer × wins/losses/aborted) plus one nullable string key `"in_progress_opponent"`
  (`"HUMAN"`/`"COMPUTER"`/absent). Loads into an in-memory `MutableStateFlow<MatchStats>` at
  construction and keeps both the flow and `SharedPreferences` in sync on every write (`apply()`,
  not `commit()` — nothing here needs to block on disk). No new Gradle dependency: plain
  `android.content.SharedPreferences` already needs nothing beyond the Android SDK already in use.
- Test fake `FakeStatsStore` (in `app/src/test/java/.../stats/`) backed purely by an in-memory
  `MutableStateFlow<MatchStats>` plus an in-memory nullable `OpponentKind?` for the in-progress
  marker — no Android dependency, so it's usable from plain JUnit tests too.

`Navigation.kt` changes:
- `MathTugOfWarApp` gains a `statsStore: StatsStore = FakeStatsStore()`-style default parameter
  (actually default to a real no-op-safe in-memory implementation shared with tests, since this
  function already defaults `soundEffects`/`onQuit`/etc. for tests and previews — follow that
  existing convention rather than making it required).
- `LaunchedEffect(Unit) { statsStore.reconcileDanglingMatch() }` near the splash-timer effect.
- Add `private fun currentOpponentKind() = if (activeTransport is ComputerOpponentTransport) OpponentKind.COMPUTER else OpponentKind.HUMAN`.
- `startMatch()`: after opening the match (covers first match and every rematch — both call this),
  `statsStore.markMatchInProgress(currentOpponentKind())`.
- The `onMatchEnded` lambda (where `screen = Screen.Result(...)` is set): before that,
  `statsStore.recordOutcome(currentOpponentKind(), if (winner == mySide) MatchOutcome.WIN else MatchOutcome.LOSS)`
  then `statsStore.clearMatchInProgress()`.
- `backToLobby()`: add `activeTransport = transport` (resets off a computer session back to the
  real transport) so a Quit from a computer match leaves the Lobby able to Host/Join again — this
  is a real (if latent) gap today since nothing currently returns from computer mode to the Lobby.
- New `fun quitMatch()`: capture `currentOpponentKind()` *before* `backToLobby()` resets
  `activeTransport`, call `statsStore.recordOutcome(kind, MatchOutcome.ABORTED)`,
  `statsStore.clearMatchInProgress()`, then `backToLobby()`.
- `Screen.Game`'s `GameScreen(...)` call gains `onQuit = ::quitMatch`.
- Add `Screen.Stats` and wire it in the `when` block to a new `StatsScreen(stats, onBack = { screen = Screen.Lobby })`,
  collecting `statsStore.stats.collectAsState()`.
- `LobbyScreen` gains an `onViewStats: () -> Unit` callback and an always-enabled "Stats" button
  (not gated by `canPickRole`, since viewing stats shouldn't require backing out of an in-progress
  pairing attempt); `Navigation.kt` wires it to `screen = Screen.Stats`.

`GameScreen.kt` changes:
- New `onQuit: () -> Unit` parameter. Add a small "Quit" `PlankButton` (or `TextButton`, matching
  whatever reads least like a primary action) somewhere on screen, e.g. above/beside the keypad.
  Tapping it opens a confirming `AlertDialog` ("Quit match? This will count as aborted." /
  "Quit"/"Cancel") — mirrors the existing `connectionLost` `AlertDialog` pattern in `Navigation.kt`
  — and only calls `onQuit` on confirmation, so an accidental tap mid-match can't lose progress.
  `testTag("quit-button")` on the opener, visible text "Quit"/"Cancel" on the dialog's buttons.

New `StatsScreen.kt` (`ui/stats/`): two sections, "vs Friends" and "vs Computer", each showing
Win/Loss/Aborted counts from the matching `OpponentRecord`, plus a "Back" button. Keep it as plain
as `ResultScreen`/`WaitingForOpponentScreen` — no new visual system needed, reuse
`ForestBackground`/`JungleBackground` and `PlankButton` from `ui/theme`.

`MainActivity.kt`: construct the real `SharedPreferencesStatsStore(this)` and pass it to
`MathTugOfWarApp`.

Tests:
- `StatsStoreTest` (plain JUnit, using `FakeStatsStore` and, separately, a Robolectric test for
  `SharedPreferencesStatsStore` against `ApplicationProvider.getApplicationContext()`): recording
  wins/losses/aborted buckets correctly by opponent kind; `markMatchInProgress` +
  `reconcileDanglingMatch` records an `ABORTED` and clears the marker; a clean
  `clearMatchInProgress()` before `reconcileDanglingMatch()` runs means nothing is recorded;
  `SharedPreferencesStatsStore` persists across two separate instances constructed against the same
  `SharedPreferences` file (simulating a process restart).
- `GameScreenTest`: tapping Quit then confirming calls `onQuit` exactly once; tapping Quit then
  Cancel calls it zero times and the match keeps running.
- `NavigationTest`/new `StatsScreenTest`: a full match won/lost updates the right bucket; a Quit
  mid-match records Aborted and returns to the Lobby able to Host/Join again; killing the "process"
  mid-match (construct a fresh `MathTugOfWarApp` against a `StatsStore` whose marker was left set,
  without ever calling `clearMatchInProgress()`) results in one more Aborted on next
  `reconcileDanglingMatch()`; the Lobby's "Stats" button reaches `StatsScreen` and "Back" returns.

## #10 — connection authentication via Nearby's pairing code

Today `IncomingConnectionState.Pending` only carries `endpointId`/`endpointName`; neither side ever
looks at `ConnectionInfo.authenticationDigits`. Add the code to both the host's existing accept
dialog and a brand-new guest-side confirmation step (today the guest auto-connects with no prompt
at all).

`NearbyConnectionsTransport.kt`:
- `onIncomingRequest` callback's signature gains the code:
  `(endpointId: String, endpointName: String, authenticationDigits: String) -> Unit`. In
  `onConnectionInitiated`'s host branch, pass `connectionInfo.authenticationDigits` through.
- New callback on the interface, `onConnectionCodeReady` or similar, for the **discoverer** side:
  today `acceptConnection` on the discoverer immediately calls `requestConnection`, and
  `onConnectionInitiated`'s discoverer branch auto-`acceptConnection`s with no human step at all.
  That auto-accept must become a held/pending state instead, surfaced to the guest's UI with its
  own `authenticationDigits`, and only actually call `connectionsClient.acceptConnection(...)` once
  the guest explicitly confirms the code matches. Concretely: split `acceptConnection(endpointId)`
  into "request a connection to this discovered endpoint" (today's behavior, kept as-is — the
  player's tap on a discovered device row) and a new explicit discoverer-side confirmation entry
  point, e.g. `confirmIncomingAuthentication(endpointId: String)` / `rejectIncomingAuthentication(endpointId: String)`,
  mirroring the host's `acceptConnection`/`rejectConnection`. The discoverer's
  `onConnectionInitiated` branch no longer auto-accepts; it instead surfaces
  `(endpointId, endpointName, authenticationDigits)` through a new
  `onDiscovererConnectionPending` callback (set via `startDiscovery`, alongside `onDeviceFound`).

`ConnectionTransport.kt` interface: extend `startHosting`'s `onIncomingRequest` and `startDiscovery`
to carry the code (the discoverer-side pending callback can be a new parameter on `startDiscovery`,
or a separate settable property — pick whichever keeps `FakeConnectionTransport` simplest to update
consistently with the host side). Update `FakeConnectionTransport` to simulate a non-trivial but
deterministic code (e.g. derived from both sides' hash codes, consistent between the two linked
fakes so a test can assert both sides see the *same* code) for both the host and discoverer paths.

`ConnectionLifecycle.kt`:
- `IncomingConnectionState.Pending` gains `val authenticationDigits: String`.
- New state type for the discoverer side (or reuse `IncomingConnectionGate`'s shape for symmetry) —
  add a second small class, e.g. `OutgoingConnectionGate`, that registers
  `onDiscovererConnectionPending` the way `IncomingConnectionGate` registers `onIncomingRequest`,
  exposing its own `state: StateFlow` of `Idle`/`Pending(endpointId, endpointName, authenticationDigits)`,
  with `confirm()`/`reject()` calling the transport's new `confirmIncomingAuthentication`/
  `rejectIncomingAuthentication`.

`LobbyScreen.kt`:
- Host's existing "Connection request" `AlertDialog` gains the code in its text, e.g.
  `Text("${pending.endpointName}\nCode: ${pending.authenticationDigits}")`, with copy asking the
  player to confirm it matches their friend's screen before tapping Connect.
- Guest/discoverer side: tapping a discovered device row no longer connects silently. It now
  surfaces an `OutgoingConnectionGate`-backed confirmation dialog with the same code, "Connect"/
  "Cancel", calling `confirm()`/`reject()`.

Tests:
- `NearbyConnectionsTransport` has no existing unit tests (it's the one class wired directly to
  Play Services) — don't add Robolectric tests against the real Play Services classes; keep this
  class's own tests, if any exist today, as they are and rely on `ConnectionLifecycleTest`/
  `LobbyScreenTest`/`FakeConnectionTransportTest` against the fake for behavior coverage (check
  what's there first before assuming there's nothing to extend).
- `ConnectionLifecycleTest`: `IncomingConnectionGate` surfaces the code in `Pending`; new
  `OutgoingConnectionGate` surfaces its own `Pending` with a code, and `confirm()`/`reject()` call
  through to the transport.
- `FakeConnectionTransportTest`: both sides of a linked pair see the identical code.
- `LobbyScreenTest`: host dialog shows the code text; discoverer tapping a device row shows a
  confirmation dialog (not an immediate connect) with the same code; confirming it completes the
  connection (status reaches `CONNECTED`), rejecting it does not.
