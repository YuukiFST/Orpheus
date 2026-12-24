# Orpheus design

The decisions every screen follows, so a later change keeps them instead of undoing them.
Code is the source of truth; this file says where each decision lives and why.

## Priorities

What the owner wants first, in order, whenever two goals compete:

1. **How the app feels to use:** response to a tap, search results, screen changes, song start and skip, smooth motion.
2. **Quality:** audio, artwork, text and animation stay at their best; no speedup or saving is worth a visible or audible loss.
3. **Battery,** the first resource to save once 1 and 2 are kept, above all while music plays with the screen off.
4. **CPU, memory and download size,** saved when it costs nothing above. Spending memory to answer a tap sooner is a good trade.

`.perf/ratchet.json` measures all four; a change that speeds up 3 or 4 by slowing 1 or lowering 2 is rejected.

## Identity

- **Terminal phosphor in Dark and Light, Sakura as the soft theme.** Palettes live in `ui/theme/Color.kt` and `ColorRoles.kt`; no new palette or accent.
- **JetBrains Mono in Dark and Light.** `TerminalTypography` in `ui/theme/Type.kt` carries it, so screens use type roles and never set `fontFamily`.
  Sakura gets `RoundedSans` from its own `Typography`; a bespoke font style is allowed only behind `if (!LocalTerminalChrome.current)`.
- **Terminal chrome only when `LocalTerminalChrome` is true** (Dark, Light): `terminalBorder`, `phosphorGlow`, `terminalPressScale`, the `>` prompt and the blinking cursor.
- **Secondary text is `onSurfaceVariant`,** 70% of the text color in Dark and Light, so title and metadata read as two levels.
- **Selected and highlighted fills are `onSurface` at 6–12% over the surface,** never a `*Container` role, which equals the page in the mono themes.

## Tokens

- **Spacing:** `OrpheusSpacing` (4, 8, 12, 16, 24, 32 dp). Screens share one text edge: 16 dp on Home and Stats, 12 dp on Library lists, whose end padding stays constant.
- **Motion:** `OrpheusMotion`. Open in `DurationFast` (250 ms), close in `DurationQuick` (150 ms), both on `EaseSmoothOut`; no overshoot on controls in a row, presses or selection.
  Entrances start at 0.9 scale or more, list stagger stops after 7 rows and never replays on scroll, and every infinite loop checks `rememberReduceMotion()`.
- **Type roles:** Title, Meta and Label as documented in `Type.kt`; headings use `LineBreak.Heading`.

## Shared components

- `presentation/components/OrpheusEmptyState.kt`: every empty state, in three sizes (Page, Card, Inline), with a title that names what is missing and at most one action.
- `presentation/components/DelayedLoading.kt`: `rememberDelayedLoading` hides a spinner for the first 300 ms and keeps it at least 500 ms once shown.
  Content with a shape loads with skeleton rows (`ShimmerBox`, `EnhancedSongListItem(isLoading = true)`) instead.
- `presentation/components/OrpheusToast.kt`: a new toast replaces the one on screen instead of queueing behind it.

## Behavior

- **Deletes:** one that can be undone happens at once with Undo; one that cannot asks in place ("Tap again to delete", error color, resets after 3 s); a dialog names the item and what stays.
- **Errors** say what failed in the reader's words and end in an action (Try again, Back); raw exception text goes to the log, not the screen.
- **Gestures** follow the finger 1:1 and keep the throw: a fast flick dismisses even short of the distance threshold.
- **Copy:** sentence case, except the product names "Daily Mix" and "Your Mix"; `…` for an action that opens a dialog.

## Rules source

These come from the owner's UI playbook (`YuukiFST/ui-playbook`), applied in the 2026-12 polish of every screen outside Settings.
