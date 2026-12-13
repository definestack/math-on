# Privacy Policy screen — design

## Intent / why

Math-On is heading toward a real Play Store release (`docs/play-store/` already
has the listing copy). Google Play Console requires a publicly hosted privacy
policy URL in the store listing — that hosting requirement exists either way
and is a store-listing task, not an app-code one. Separately, the app should
let a player (or a parent) read the policy from inside the app itself, the
way "How to Play" and "About" already work from Settings.

## Goals

- Add a "Privacy Policy" entry to Settings, next to "How to Play" and "About".
- Render the policy natively in-app, fully offline — no browser, no network
  call, consistent with the app's "no internet needed" identity.
- Match the existing About/Help visual pattern (`WoodenPlank` cards, jungle
  background, home button) so it feels like part of the same app, not a bolt-on.

## Non-goals

- No link from inside the app to the externally hosted copy (that was
  Approach C, considered and dropped — see below).
- Not changing the policy's wording. `docs/privacy-policy.md` is the canonical
  text; this just gives it a second, in-app presentation.

## Anti-goals

- A privacy policy screen that itself requires network access to view would
  be a bad joke for a no-data-collection app — must not happen.

## Constraints

- `docs/privacy-policy.md` still needs to be hosted at a public URL for the
  Play Console listing field. That's a repo/release-process task (e.g. GitHub
  Pages off `docs/`), independent of this app change, and out of scope here.

## Approaches considered

- **A — External link**: Settings button opens the hosted page via
  `Intent.ACTION_VIEW`. Simplest code, single source of truth, but pulls the
  player out of the app into a browser — at odds with the app's offline,
  kid-friendly identity.
- **B — Native in-app screen (chosen)**: a `PrivacyPolicyScreen`, styled like
  `AboutScreen`/`HelpScreen`, reachable from Settings. Fully offline, visually
  consistent. Trade-off: the policy text now exists in two places (hosted
  markdown for Play Console, Compose text here) that must be kept in sync by
  hand — acceptable since policy text changes rarely and the app already
  keeps other such duplication (e.g. version info) without issue.
- **C — Hybrid**: B plus an in-app link out to the hosted page. Dropped: no
  real benefit for this audience, and it reintroduces the "leaves the app"
  problem Approach B was chosen to avoid.

## The design

- New `PrivacyPolicyScreen.kt` under
  `app/src/main/java/com/mathtugofwar/app/ui/privacy/`, following
  `HelpScreen`'s layout: `JungleBackground`, scrollable `Column`, one or more
  `WoodenPlank` cards holding the policy's sections, a `HomeButton` top-right
  (`testTag("home-button")`), matching the existing `onHome: () -> Unit = {}`
  signature.
- `SettingsScreen`: add a `PlankButton` labeled "Privacy Policy" below
  "About", wired through a new `onPrivacyPolicy: () -> Unit = {}` parameter —
  same shape as the existing `onHelp`/`onAbout`.
- `Navigation.kt`: add `data object PrivacyPolicy : Screen`, wire
  `Screen.Settings`'s new `onPrivacyPolicy` to it, and add the
  `Screen.PrivacyPolicy -> PrivacyPolicyScreen(onHome = ::backToLobby)` branch,
  matching how `Screen.Help`/`Screen.About` are wired.
- Tests: a `PrivacyPolicyScreenTest` (Robolectric, same shape as
  `AboutScreenTest`/existing Help tests) checking the screen renders its
  content and its home button fires `onHome`; extend `SettingsScreenTest` with
  a case for the new button calling `onPrivacyPolicy`, mirroring the existing
  "About button calls onAbout" test.

## What's left to the builder

- Exact section/card breakdown of `docs/privacy-policy.md` into
  `WoodenPlank` cards (e.g. one card per `##` heading, or grouped) — follow
  `HelpScreen`'s precedent of a card per logical topic.
- Test tag names for the new cards (`privacy-...-card`, following
  `help-vs-computer-card`'s convention).
