# ADR 0001: Kotlin + Jetpack Compose over React Native

## Status

Accepted

## Context

Math Tug-of-War is explicitly an Android-only, native app (see
`docs/superpowers/specs/2026-12-05-math-tug-of-war-design.md`,
Constraints and Non-goals — "iOS version" is listed as a non-goal, not
a future phase). The person who requested the project decided on
native Android; what was left to the builder was the tech stack
*within* that choice ("Kotlin + Jetpack Compose as the standard modern
default, absent a reason to prefer otherwise").

React Native was the main cross-platform alternative worth naming
explicitly, since it's the most common reason a team reaches for a
non-native stack even on a single-platform project (keeping the door
open for iOS later, or reusing web/JS skills). Three concrete aspects
of this specific app make that trade-off resolve clearly in favor of
staying native, rather than being a close call:

1. **The core networking requirement is a native Android API with no
   first-party cross-platform binding.** The game's entire pairing
   model is Google Play Services' Nearby Connections API
   (`com.google.android.gms.nearby.connection`) — chosen specifically
   because it auto-discovers nearby devices over whichever of
   Bluetooth/BLE/Wi-Fi works, with no shared network and no typed
   codes (see the design doc's "Approaches considered" for
   connectivity). This is a first-party Google Play Services SDK with
   no official React Native module. Using it from RN would mean either
   writing a custom native bridge by hand (the exact native Kotlin
   code this ADR is about, just wrapped in a bridge instead of used
   directly) or depending on a third-party community wrapper for a
   connection-lifecycle API (advertise/discover/connect/disconnect,
   bidirectional payloads) that's easy to get subtly wrong and costly
   to debug through an extra bridge layer.
2. **The visual design is bespoke `Canvas`-drawn art with per-frame
   animation**, not a nestable-dashboard of boxes and text. Every
   critter is hand-drawn geometry (ears, tail, neckerchief, leaning
   rotation around a grip point), composed into an animated rope scene
   whose flag position is driven by live match state every frame.
   Jetpack Compose's `Canvas`/`DrawScope` is a first-party, zero-extra-
   dependency fit for exactly this. The React Native equivalent
   (react-native-skia, or an SVG library) is a third-party dependency
   for the same capability Compose already ships with.
3. **There is no second platform to amortize the cross-platform tax
   against.** React Native's entire value proposition is sharing one
   codebase across Android and iOS. With iOS explicitly out of scope,
   adopting RN here would mean paying its costs — a JS bridge/Hermes
   runtime, native-module maintenance for the two points above, a
   larger APK, slower cold start — for zero platform-sharing benefit.

## Decision

Build natively in Kotlin, using Jetpack Compose (Material3) for UI and
`Canvas` for the critter/rope art, as the implementation plan already
assumes (`docs/superpowers/plans/2026-12-05-math-tug-of-war.md`, Tech
Stack). React Native (or any other cross-platform framework) is not
used anywhere in this app.

## Consequences

**Positive:**

- Direct, first-party access to Nearby Connections with no bridging
  layer between the connection-lifecycle callbacks and the app's own
  state — one less place for a subtle native/JS boundary bug to hide
  in code that two kids' phones depend on pairing correctly.
- `Canvas`/`DrawScope` custom drawing and Compose's animation APIs
  (`animateFloatAsState`, `rememberInfiniteTransition`, etc.) are used
  directly, with no third-party rendering dependency to track for
  version compatibility.
- A single, consistent toolchain (Kotlin, Gradle, Android Studio) for
  the whole app, including its test suite (JUnit, Robolectric,
  Compose UI testing) — no JS/TypeScript layer alongside the native
  one.
- Smaller APK and faster cold start than an RN app of comparable
  complexity, since there's no JS engine/bridge runtime bundled in.

**Negative / accepted trade-offs:**

- No code reuse if an iOS version is ever wanted later — iOS support
  would mean a separate native build (or revisiting this decision
  entirely), not extending this codebase. This is accepted because iOS
  is an explicit non-goal today, not a near-term plan being deferred.
- Android-specific UI/animation code (the critter rig, the rope's
  Bézier math, the wood-panel theming) is not portable to any other
  platform without a rewrite.
- Fewer web-adjacent engineers can casually contribute without
  ramping up on Kotlin/Compose/Android specifically, versus a
  JS/React-based stack.

## Alternatives considered

- **React Native.** Rejected for the three reasons in Context above:
  no first-party Nearby Connections binding, a third-party rendering
  dependency needed to match what Compose `Canvas` gives for free, and
  no second platform to justify the cross-platform tax.
- **Flutter.** Not seriously evaluated — same core issue as React
  Native (no first-party Nearby Connections binding, same
  single-platform-only tax), with the added cost of introducing Dart
  as a second language on top of the Kotlin/Gradle Android tooling
  already required for any native Play Services integration work.
