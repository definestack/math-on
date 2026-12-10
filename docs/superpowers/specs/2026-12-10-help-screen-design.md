# How to Play / Help screen

## Intent

Parents and kids opening the app for the first time can see "Host Game"/"Join
Game" without knowing what either does or what the pairing-code step is
checking. Add a "How to Play" screen, reachable from Settings, that explains
the happy path for both modes — solo (vs Computer) briefly, and playing with
a friend in more detail, since that flow has real steps (permissions,
host/join roles, matching codes) and no explanation anywhere today.

## Goals

- A new screen explaining, in order: picking an animal/difficulty and
  answering fast (shared by both modes), then the vs-Computer path, then the
  vs-Friend path step by step (Host/Join, picking a friend from the list,
  confirming the matching code, who picks difficulty).
- Reachable from a new "How to Play" button on the Settings screen.
- Visually consistent with every other screen (`JungleBackground`,
  `HomeButton`, wood-plank cards), scrollable like `StatsScreen`.

## Non-goals / anti-goals

- No troubleshooting content (denied permissions, Bluetooth/Wi-Fi off,
  failed start) — confirmed with the user: those are already shown inline on
  the Lobby when they happen, and repeating them here would be a second,
  driftable copy of the same text. This screen stays happy-path only.
- No changes to the actual Lobby/pairing flow — this is documentation of the
  existing flow, not a change to it.

## Constraints

- Must match the existing navigation pattern: `Navigation.kt`'s `Screen`
  sealed interface, one `data object`/`data class` per screen, switched on in
  `MathTugOfWarApp`'s `when`.
- Must match the existing per-screen convention: `Box` + `JungleBackground` +
  scrollable `Column` + a top-right `HomeButton` that returns to the Lobby
  (every existing screen's Home button does this — `SettingsScreen`,
  `StatsScreen`, etc. — not "back to where you came from").

## Approach

Only one approach was really in play, chosen over the alternative already
discussed and ruled out with the user: a dedicated full screen (like
`StatsScreen`) rather than a `ForestDialog` modal. A modal felt cramped for
two sections with real steps, and `ForestDialog` has no scrolling precedent
in this app; a full scrollable screen does (`StatsScreen`).

## What's decided

- New file `app/src/main/java/com/mathtugofwar/app/ui/help/HelpScreen.kt`,
  composable `HelpScreen(onHome: () -> Unit = {})`. No other state/params —
  it's static content.
- Layout: title "How to Play", then two `WoodCard`-style (non-selectable,
  so just a plain `WoodenPlank`/`PlankPanel`-style card) sections, each a
  heading plus body text:
  - **Playing vs Computer** — short: pick your animal and difficulty, then
    answer equations as fast as you can; each correct answer pulls the rope
    toward your side, first to pull it all the way wins.
  - **Playing with a Friend** — numbered steps: get both phones close with
    Bluetooth/Wi-Fi on → one taps "Host Game", the other "Join Game" → the
    joiner picks their friend's name from the list → both phones show a
    code, check it matches, then tap Connect → pick your animal (only the
    host picks the difficulty; it applies to both) → answer fast, same win
    condition as above.
- `SettingsScreen` gets a new `onHelp: () -> Unit = {}` param and a
  `PlankButton` labelled "How to Play" (own testTag), placed below the
  existing Save button.
- `Navigation.kt`: add `data object Help : Screen`, wire
  `Screen.Settings`'s `onHelp = { screen = Screen.Help }`, and add
  `Screen.Help -> HelpScreen(onHome = ::backToLobby)`.
- Tests: a new `HelpScreenTest` (renders both section headings; Home button
  calls `onHome`), plus a `SettingsScreenTest` case that the new button calls
  `onHelp`.

## What's left to the builder

- Exact wording/line-breaks of the body copy (content above is the substance,
  not verbatim final copy).
- Exact spacing/card styling details, matching whatever `StatsScreen`/
  `SettingsScreen` already establish.
