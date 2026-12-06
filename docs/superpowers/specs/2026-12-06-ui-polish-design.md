# Math Tug-of-War — World-Class UI Polish (icon, splash, and every screen)

## Intent

The shipped 0.1.0 build feels raw: a safe-area bug blocks the submit
button, the match screen's rope doesn't read as tug-of-war, most
screens are bare Material defaults, and the app has no custom icon or
splash screen at all (it still ships the stock Android placeholder
icon). This brings the whole app up to a cohesive, polished feel,
carrying the forest/wood aesthetic already approved and built for the
match screen into every other screen, the icon, and the splash screen.

This grew mid-conversation from a narrower "fix three specific bugs"
note into a full pass on the app's look — the icon and screen style
were decided in a visual-mockup session (see Approaches below), not
guessed at silently.

## Goals

- A custom app icon and splash screen, in the same forest/wood palette
  as the rest of the game.
- Every screen — lobby (Host/Join), roster pick, difficulty pick,
  waiting, match, result — reads as one consistent, polished world,
  not a mix of bare Material defaults and one themed screen.
- Every screen is usable within the system's safe-drawing area; no
  control hidden under the status bar or gesture/nav bar.
- The match screen's rope reads as an actual tug-of-war: sagging
  between two planted teams, with a marker that visibly slides toward
  whoever's winning.
- The host/join/waiting experience (discovering a device, confirming a
  connection, waiting for the other player) feels considered, not like
  a generic developer debug screen.

## Non-goals

- No new game screens, mechanics, difficulty tiers, or equation logic.
- No change to the win threshold, tie-breaking, or network protocol.
- No custom font/typeface licensing work — system/Compose default
  typography, styled through color, weight, and spacing.

## Anti-goals

- The rope fix must not reintroduce the old behavior where the whole
  scene (critters included) slides sideways as one rigid unit.
- Reskinning must not break existing Compose tests tied to testTags or
  visible text.
- The icon must not become illegible at small sizes (home screen,
  notification) for the sake of extra detail.

## Constraints

- `targetSdk 35` forces edge-to-edge on Android 15+; there is no
  opting out, so every screen must handle safe-area insets correctly
  rather than relying on the system to letterbox content.
- The splash screen must use the `androidx.core.splashscreen`
  compatibility library so it behaves consistently from `minSdk 26`
  through Android 15, not only on the native Android 12+ API.
- Keep composable function signatures stable where tests depend on
  them; update the tests alongside any signature that must change.

## Approaches considered

- **Insets:** pad every screen individually vs. one shared root-level
  insets wrapper. Decided: one shared wrapper around the navigation
  host, so this is fixed once and automatically covers every current
  and future screen.
- **Rope:** keep the single rigid `offset()` block vs. split it into
  fixed critter anchors plus an independently-positioned knot/flag
  riding a curved rope path. Decided: split — only the split version
  matches the approved mockups and reads as a rope being pulled
  through two teams' hands rather than a conveyor belt.
- **Screen style**, mocked up as three directions and reviewed live:
  1. **Carved Wood Panel** — extends the match screen's existing
     wood-plank language (gradient brown fill, cream text, dark-brown
     border) to every other screen. **Decided.**
  2. Storybook Paper-cutout — softer cream cards, pastel accent
     stripes. Rejected: would make the match screen feel like a
     different app from its own menus.
  3. Bold Cartoon Outline — thick black outlines, bright flat colors,
     "pressed-button" bevel. Rejected: biggest visual departure from
     the forest/wood theme already approved for the match screen.
- **App icon**, mocked up as three concepts and reviewed live:
  1. Flag-and-rope emblem on a wood-ringed circular badge. **Decided.**
  2. Fox mascot face. Rejected: makes one species "the face of the
     app" when the roster has seven equally-playable animals.
  3. Mini two-critter tug-of-war scene. Rejected: too busy to stay
     legible at small icon sizes.
- **Theming mechanism:** the app currently has zero custom theming —
  no `colors.xml`/`themes.xml`, no custom `ColorScheme`, just the raw
  framework `Theme.Material.Light.NoActionBar` and a bare
  `MaterialTheme { }` default. Spot-styling only the components this
  doc names vs. defining one custom M3 `ColorScheme` (forest green /
  wood brown / flag amber, applied once at the `MaterialTheme` root).
  Decided: the custom `ColorScheme`, so every default-styled element
  this doc doesn't explicitly call out — the Lobby's "Back"
  `OutlinedButton`, Result's "Play Again"/"Choose New Team" buttons,
  `Navigation.kt`'s "Connection lost" dialog — automatically picks up
  the right palette instead of staying stock Material, with the
  explicit wood-plank composables layered on top for the screens named
  below.

## Decided

- **Source artwork:** the badge/screen-style mockups reviewed and
  approved live are saved at
  `.superpowers/brainstorm/936-1796522142/content/icon-concepts.html`
  and `.../screen-style.html` — these are the literal approved
  shapes/colors to match (badge geometry, wood-plank gradient values,
  selection-glow treatment), not just a vibe to redraw from the prose
  above.
- **Icon:** the flag-and-rope emblem (pole, pennant, and the rope's
  curve) on a green circular badge with a wood-brown ring, as approved
  in the mockup session (concept "A" in `icon-concepts.html`).
  Delivered as an Android adaptive icon (foreground + background
  layers) plus a legacy icon for older launchers, replacing
  `@android:drawable/sym_def_app_icon`.
- **Splash screen:** the same emblem centered on the forest-canopy
  green gradient used in `ForestBackground`, shown via
  `androidx.core.splashscreen`, so cold start goes straight from the
  OS splash into a visually matching first frame instead of a flash of
  blank/default theme.
- **Screen style — Carved Wood Panel, everywhere:** `LobbyScreen`,
  `RosterPickScreen`, `DifficultyPickScreen`, and
  `WaitingForOpponentScreen` all get the `ForestBackground` canopy
  backdrop and the wood-plank-styled buttons/cards already built for
  `GameScreen`. A selected, pickable card gets a visible gold-notch
  border/glow, which currently doesn't exist at all.
- **Lobby/host-join/waiting specifics:**
  - "Host Game"/"Join Game" become wood-plank buttons; the "You are:
    {name}" line and any error/permission messaging sit in a
    wood-plank readout matching the match screen's equation panel.
  - Discovered devices during "Join" render as tappable wood-plank
    list rows, not bare `Text` with a `clickable` modifier, so they
    read as buttons rather than accidental-looking text.
  - The incoming-connection confirmation dialog keeps using a system
    `AlertDialog` (so the OS-level trust signal stays intact) but
    themed via the app's color scheme instead of stock Material
    defaults.
  - `WaitingForOpponentScreen` moves onto the forest background and
    replaces the bare `CircularProgressIndicator` with a small themed
    animation in the same world — exact treatment left to the builder.
- **Result screen:** yes, `ResultScreen` is in scope for this pass —
  the Goals list it explicitly. It gets the `ForestBackground` backdrop
  and wood-plank "Play Again"/"Choose New Team"/"Rematch" buttons, same
  as the other reskinned screens. Its existing win/loss celebration
  content (confetti, trophy, bouncing star-eyed critters on a win; the
  warm "Good game" tone with no sad imagery on a loss) is untouched —
  that content and copy were already decided in the original game
  design doc and aren't being redesigned here, only the screen's
  background and button chrome are being brought in line with
  everywhere else.
- **Insets:** call `enableEdgeToEdge()` in `MainActivity.onCreate`;
  apply `Modifier.windowInsetsPadding(WindowInsets.safeDrawing)` once,
  at the root of `MathTugOfWarApp`'s content.
- **Rope:** draw the rope as a quadratic Bézier sagging between two
  fixed grip anchors near each screen edge (matching the brainstormed
  `Q` curve). The flag/knot's position along that curve is driven by
  `pullCount`, sliding toward whichever side is ahead. Critter trios
  stay planted at their own side and no longer move.

## What's left to the builder

- Exact rope sag depth/curvature constants and exact selection-highlight
  color/stroke width — tuned to look right, not derivable from first
  principles.
- Exact waiting-screen animation treatment, within the direction above.
- Exact adaptive-icon safe-zone sizing/export, built from the approved
  badge artwork, per Android's adaptive icon spec.
