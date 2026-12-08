---
name: compose-canvas-illustration
description: Use when hand-drawing characters, mascots, critters, avatars, icons, or other illustrated art directly with Jetpack Compose's 2D drawing API (Canvas, DrawScope, Path) instead of image/vector assets — especially multi-part figures that must be positioned, scaled, mirrored to face either direction, or posed/animated.
---

# Compose Canvas Illustration

## Overview

Procedural vector art in Compose is built from `DrawScope` primitives (`Path`,
`drawOval`, `drawCircle`, `drawArc`, `drawLine`) composed into small reusable
functions. The core principle: **separate what a character looks like (pure
geometry, written once in a fixed local coordinate system) from how it's
placed on screen** (position, scale, facing, pose) — one shared transform
applied before any drawing happens.

## When to use

- Drawing a mascot/critter/avatar/game character purely with `Canvas` +
  `DrawScope` — no PNG/SVG/vector-drawable assets.
- The character must face left or right, scale to arbitrary sizes, or support
  a continuous "pose" (leaning, excited, idle-bob).
- Building a *family* of similar characters that should share limbs, eyes,
  ears, or accessories instead of each being a one-off monolithic function.

Not for: static icons that never move/scale/mirror (a plain `Icon` or single
`Path` is simpler), or anything raster-photographic (use an image asset).

## The core pattern: local coordinate system + one shared transform

Write every `drawXxx` function in fixed, arbitrary units (e.g. a 100×120
box) — never in real pixels. Then write **one** transform helper that every
character passes through before its geometry is drawn:

```kotlin
private const val LOCAL_WIDTH = 100f
private const val LOCAL_HEIGHT = 120f

data class CharacterStyle(
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
    val facingRight: Boolean = true,
    val poseAmount: Float = 0f, // 0..1, drives whatever the pose is (lean, flap, etc.)
)

private fun DrawScope.withCharacterTransform(style: CharacterStyle, block: DrawScope.() -> Unit) {
    val uniformScale = (size.height / LOCAL_HEIGHT) * style.scale // fit-by-height, X and Y together
    val letterbox = (size.width - LOCAL_WIDTH * uniformScale) / 2f
    withTransform({
        translate(left = style.x + letterbox, top = style.y)
        scale(scaleX = uniformScale, scaleY = uniformScale, pivot = Offset.Zero)
        // Mirror INSIDE local space, before drawing — see "Mirroring" below.
        if (!style.facingRight) scale(scaleX = -1f, scaleY = 1f, pivot = Offset(LOCAL_WIDTH / 2f, 0f))
        if (style.poseAmount != 0f) {
            rotate(degrees = -6f * style.poseAmount, pivot = Offset(ANCHOR_X, ANCHOR_Y))
        }
    }) { block() }
}
```

Every species function (`drawFox`, `drawOwl`, ...) is then just raw geometry
against the 0–100/0–120 numbers and never touches pixels, position, scaling,
mirroring, or pose — all of that lives in one place.

**Why uniform scale only:** scaling X and Y independently to fit a non-square
`Canvas` squashes the character. Always scale by one factor (fit-by-height or
fit-by-width) and let the composable's `Modifier` control aspect ratio instead.

## Mirroring: reflect the coordinate space, not the rendered layer

The tempting shortcut is `Modifier.graphicsLayer { scaleX = -1f }` on the
whole `Canvas`. **This silently breaks on any asymmetric feature** — a tail
only described on one side, a bag on one shoulder, a scar — because it flips
already-rendered pixels without knowing which features are handedness-aware.
Reflecting the *local coordinate system* before you draw (as in the transform
above) is correct because the same drawing code runs both times; features
that are genuinely symmetric look identical, and features placed at a
specific local X correctly end up mirrored.

Only use the whole-layer flip if you've verified every single visual element
is perfectly symmetric and will stay that way.

## Build characters from small reusable primitives

Don't write one 300-line function per character. Extract parts shared across
the whole family, each independent and documented with where it attaches:

```kotlin
/** A short limb ending in a rounded, offset foot. */
internal fun DrawScope.drawLeg(x: Float, topY: Float, width: Float, height: Float,
    legColor: Color, footColor: Color, footOffsetX: Float = 0f) {
    drawRoundRect(color = legColor, topLeft = Offset(x, topY), size = Size(width, height),
        cornerRadius = CornerRadius(width / 2f, width / 2f))
    drawOval(color = footColor, topLeft = Offset(x + footOffsetX - width * 0.15f, topY + height - width * 0.45f),
        size = Size(width * 1.3f, width * 0.9f))
}

/** A pointed triangular ear with a smaller inner triangle. */
internal fun DrawScope.drawPointedEar(center: Offset, width: Float, height: Float,
    outerColor: Color, innerColor: Color) {
    val outer = Path().apply {
        moveTo(center.x - width / 2f, center.y + height / 2f)
        lineTo(center.x, center.y - height / 2f)
        lineTo(center.x + width / 2f, center.y + height / 2f)
        close()
    }
    drawPath(path = outer, color = outerColor)
    // ...smaller inner triangle at ~55% size, same shape
}
```

A species function is then a short list of calls to primitives plus a couple
of shapes unique to it (silhouette, face), e.g. a fox: tail → legs → body →
belly → head → ears (via `drawPointedEar`) → arms (via `drawArm`) → face.
Each primitive takes an **eye-style / variant parameter** where relevant
(e.g. normal eyes vs. star eyes for a "celebrating" state) so expression
states don't require duplicating whole-species functions.

## Never bake a fixed size into the component's own Modifier

```kotlin
// WRONG — the LAST .size() in a modifier chain wins the layout pass, so this
// silently overrides whatever size the caller already put on `modifier`,
// even though it reads like a "default that only applies if unset."
Canvas(modifier = modifier.size(160.dp)) { ... }

// RIGHT — accept the caller's modifier as-is; derive every proportion from
// the real `size: Size` DrawScope gives you. If you want a fallback default,
// apply it to a fresh Modifier and let the caller's modifier come after:
Canvas(modifier = Modifier.size(160.dp).then(modifier)) { ... }
```

Baking in a size also prevents reuse at arbitrary scale (a roster screen, a
game board with many characters at different sizes) — exactly what the local
coordinate system above is designed to make trivial.

## Quick reference

| Need | API |
|---|---|
| Organic/freeform silhouette | `Path().apply { moveTo/cubicTo/lineTo; close() }`, `drawPath` |
| Simple round/oval/rect part | `drawOval`, `drawCircle`, `drawRoundRect` |
| Open curve (mouth, brow) | `drawArc(useCenter = false, style = Stroke(width = ...))` |
| Limb / line-like part | `drawLine(strokeWidth = ..., cap = StrokeCap.Round)` |
| Position/scale/mirror/pose | `withTransform { translate(); scale(); rotate() }` — compose once, reuse everywhere |
| Rotate around a meaningful point (grip, pivot) | `rotate(degrees = ..., pivot = Offset(x, y))` |
| Shading / depth accent | `Brush.linearGradient` / `radialGradient` passed to `drawPath`/`drawOval` |
| Sparkle/star accent (e.g. "excited" eyes) | build an explicit star `Path` (alternate outer/inner radius per point) rather than a canned shape |

## Common mistakes

| Mistake | Why it's wrong | Fix |
|---|---|---|
| Flipping the whole rendered layer (`graphicsLayer scaleX = -1f`) to face the other way | Breaks any asymmetric feature; looks fine until someone adds one | Mirror inside the local coordinate system, before drawing |
| Scaling X/Y independently to fit the canvas | Squashes/stretches the character | One uniform scale factor; let aspect ratio come from the `Modifier` |
| `Canvas(modifier = modifier.size(Xdp))` | Last `.size()` in the chain wins — silently ignores the caller's size despite reading like a fallback | Put the default *before* the caller's modifier (`Modifier.size(X).then(modifier)`), or don't default at all |
| One giant function per character | Unreadable, nothing shared across species, every tweak touches everything | Extract primitives (leg, ear, arm, eyes) parameterized by position/size/color |
| Hardcoding a pose as a separate whole-function variant | Doubles code per pose, doesn't blend | A continuous `poseAmount: Float` driving a `rotate`/`translate` around a named anchor point |
| Writing geometry directly against pixel `size.width/height` inside each species function | Every function re-derives scaling/centering math; easy to get inconsistent proportions across species | Establish the local coordinate system once (`withCharacterTransform`); species functions use only the fixed local units |
