# Math Tug-of-War — Design Doc

## Intent

Two kids, physically together, each on their own Android phone, play a
head-to-head math tug-of-war: correctly answering your own equation pulls
a shared rope toward your side. It's adapted from a classroom game played
on one shared touchscreen, but splits the same core loop across two
personal phones so any two kids with phones can play on the spot, with no
classroom setup required.

The real goal isn't score-keeping — it's making kids want to keep playing.
Success looks like "can we play one more round?", not a technically
correct quiz app.

## Goals

- Local two-player math game for Android phones, no shared screen needed.
- Each player solves their own randomized equation; correct answers pull
  the rope toward them.
- Difficulty/level is selectable at the start of each game.
- Setup is nearly instant: no login, no accounts, no typing codes or IP
  addresses, and it works without a Wi-Fi network present.
- Wrong answers cost time, not standing — the game should never feel
  punishing.
- Short, fast, replayable rounds that invite "one more round."

## Non-goals (not now)

- Remote play / players in different locations.
- Accounts, logins, profiles, or any backend/server.
- Leaderboards, persistent stats, or social features.
- iOS version.

## Anti-goals (would mean this failed even if it technically works)

- Feels like a punishing quiz/flashcard drill rather than a game.
- Setup friction — typing pairing codes, matching Wi-Fi networks, or
  fumbling through permission screens — kills the fun before the first
  round starts.
- Fixed, non-adjustable difficulty that's wrong for the two kids playing.

## Prior art

A classroom tug-of-war math game played on one shared touchscreen: two
teams each see their own equation; the first team to answer correctly
pulls an on-screen rope toward their side; this repeats until one side
wins. This project keeps that core loop but splits it across two personal
phones instead of one shared screen in one room.

## Constraints

- Android only, native app.
- No backend/server; no internet dependency; no login.
- Two phones, used by two kids physically near each other.
- Connectivity via Google Play Services' Nearby Connections API (decided
  below).

## Approaches considered (phone-to-phone connectivity)

Three ways for two phones to discover and talk to each other without an
account or server:

1. **Nearby Connections API (Google Play Services)** — purpose-built for
   local multiplayer games. Auto-discovers nearby devices and picks
   whichever of Bluetooth/BLE/Wi-Fi works, with no shared Wi-Fi network
   needed and no codes to type. Requires Play Services plus a one-time
   Bluetooth/location permission grant.
2. **Raw Wi-Fi Direct (`WifiP2pManager`)** — peer-to-peer without Play
   Services, but the API is notoriously inconsistent across phone brands
   and Android versions, with more edge cases and flakier connections.
3. **Same-Wi-Fi sockets (local discovery + TCP)** — simplest networking
   once connected, but requires both phones already joined to the same
   Wi-Fi network, which isn't always available (no Wi-Fi at a park, an
   unknown password at a relative's house).

**Decided: Option 1, Nearby Connections API.** It best fits "two kids,
anywhere, instant setup" — no network dependency, no codes, and it's
Google's own recommended path for exactly this use case.

## Decided (by the person who requested this)

- Platform: native Android app.
- Players: exactly two, physically together, each on their own phone.
- No login, accounts, or backend of any kind.
- Difficulty/level is chosen at the start of each game — not fixed, not
  silently adaptive.
- Round mechanic: each phone shows its own randomized equation. A correct
  answer pulls the rope one unit toward that player's side. A wrong
  answer lets the player retry the same question immediately with no
  explicit penalty — but since the other player keeps answering in the
  meantime, lost time is the real cost of a wrong answer.
- Connectivity: Nearby Connections API (see Approaches above).
- Difficulty tiers: four, named to fit the game's world rather than school
  grades — 🌱 Sprout (addition/subtraction within 10), 🌿 Sapling
  (addition/subtraction within 100, with carrying/borrowing), 🌳 Timber
  (multiplication tables 1–12 and matching no-remainder division), 🌲
  Forest (mixed operations, bigger numbers, two-step problems). Loose age
  guidance is shown on the picker, but nothing is locked to an age.
  **Each player picks their own tier independently**, not one shared
  difficulty chosen by a host for both — this lets two kids of different
  ages or skill levels (e.g. an older and younger sibling) genuinely
  compete against each other, each solving problems suited to their own
  level while racing the same shared rope.
- Distribution: intended for eventual Play Store release, not just a
  personal/sideloaded build for known phones. This means budgeting for a
  privacy policy, justifying the Bluetooth/nearby-devices permissions in
  the Play Console, target-API-level compliance, and testing across a
  wider range of budget/older Android phones kids are likely to be
  handed — not just the builder's own device.
- Pairing safety: two phones discovering each other does not mean
  auto-connecting to whichever device is found first. Nearby Connections
  discovery can pick up other nearby phones too (a park, a classroom, a
  sibling's friend's phone), so the app must show the discovered device's
  name and require a one-tap confirmation before connecting — not a
  blind auto-pair. This is one extra tap, not meaningful setup friction,
  and it prevents accidentally pairing with a stranger's phone.
- Connection lifetime: the Nearby Connections link should stay alive
  across consecutive games in the same sitting. "Play again" reuses the
  existing connection and layers a rematch message on top of it; a full
  re-discovery/handshake only happens when starting a brand new session.
  This keeps "one more round" fast, which is the core retention goal.
- Character base rig: teams are represented by simple bean/blob-shaped
  critters, not human figures or anatomically detailed animals. Each
  critter is one rounded body, a single stubby arm gripping the rope,
  and two stubby feet planted behind it; the whole body leans back as
  one rigid piece from the point where its hand grips the rope, with
  legs/feet staying put to read as "bracing," which is what sells the
  tug-of-war pull. Species is conveyed only by swappable ears, tail, and
  color on top of this same base shape — no separate limb anatomy per
  species. This direction was chosen after mocking up both a
  human-figure version and a jointed-limb animal version first — both
  were harder to draw convincingly mid-pull and read as less appealing
  than the round blob style, which is simple to produce and reads as
  cute to kids regardless of how accurate the species silhouette is.
- Visual theme: a forest clearing, not a plain/neutral backdrop — canopy
  framing the corners, wood-plank styling on the scoreboard and equation
  panels, and a hand-drawn flag on a wooden pole marking the center/win
  line on the rope. The flag was deliberately drawn rather than left as
  an emoji glyph, since the emoji version didn't reliably read as "a
  flag" depending on how a device rendered it.
- Team roster and squad-building: before a match, each team
  independently picks **one** animal from a shared roster of seven —
  fox, bunny, bear, raccoon, chipmunk, koala, penguin — and that team's
  three critters are all copies of the picked animal. This replaces
  earlier ideas of a fixed mixed-species trio per team or a fixed
  single-species pairing; with a shared roster, any two of the seven can
  face off, not just one preset matchup. Both teams may pick the same
  animal if they want — team identity doesn't depend on species being
  different (see below) — so this isn't blocked.
- Team identity ("looks like a unit"): a team's species keeps its
  natural coloring; the only team-specific marker is a small neckerchief
  (a triangle of fabric plus a small wooden toggle ring at the knot) in
  the team's color, worn identically by all three teammates. Two earlier
  directions were tried and dropped: a colored headband across the
  forehead (read as "wearing a cap," not as team gear) and fully
  recoloring the whole body like a jersey (masked the animal's natural
  look). The neckerchief is the one that reads as "same troop" without
  either problem.
- Win/loss screens: the winning team's phone shows a full celebration —
  falling leaf/acorn confetti, a trophy icon, the trio bouncing with
  star-shaped eyes, a "Team X Wins!" banner, and Play Again / Choose New
  Team buttons. The losing team's phone stays warm and neutral instead:
  no sad imagery and no confetti, a "Good game — so close!" banner
  rather than anything harsh, and a Rematch button. This follows
  directly from the anti-goal that losing should never feel punishing.

## What's left to the builder

- Exact pairing/lobby flow beyond the confirmation step above: who
  initiates ("host"/"create game") versus who joins. (Difficulty is no
  longer part of this question — each player picks their own tier, see
  Decided above.)
- Win condition specifics: how many "pulls" drag the rope fully to one
  side (e.g. first to 10 correct answers), and whether there's a time
  limit per game.
- Tie-breaking: if both sides' pull counts reach the win threshold
  close together due to network message timing, which one the game
  resolves as the winner.
- Full art pass on the seven critters in the roster (fur texture/shading
  beyond flat placeholder shapes), plus any additional species to add to
  the roster later.
- Final design of the equation input (numeric keypad like the reference
  image vs. multiple choice).
- Exact wording/copy on the win and loss banners, beyond the tone
  already decided above.
- Equation generation logic: avoiding trivial repeats, and keeping both
  players' problems comparably difficult within a chosen level.
- Tech stack specifics within "native Android" (e.g. Kotlin + Jetpack
  Compose as the standard modern default, absent a reason to prefer
  otherwise).
- Sound/haptic feedback for correct/incorrect answers and round-end
  moments.
- Graceful handling of a mid-game disconnect (e.g. one phone loses its
  Bluetooth/Wi-Fi link) rather than the app crashing or hanging.
