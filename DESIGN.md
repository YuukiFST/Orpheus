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

Orpheus is the player of a myth: a singer who goes down into the dark with a lyre.
The screen is that dark, the music is what is lit, and the line of the song is the string he plucks.

- **Near-black page, one accent.** The accent marks what plays, what is selected and the one main action of a screen; nothing else wears it.
- **Six dark themes, each with its own voice.** Lyre (default), Styx, Ember, Eurydice, Phosphor and Cover change the accent, the weight and roundness of the type, the corners and the way the progress line moves.
  They live in `ui/theme/OrpheusLook.kt`; a new theme is one `OrpheusLook` and one `darkLook(...)` there, never a branch in a screen.
  Cover takes its colors from the playing artwork. Light and Sakura stay available and follow the same layout.
- **A title is cut to its line.** `FittedTitle` widens the font for a short name and narrows it for a long one, so the name of a song, album, artist or playlist fills the width of its screen.
  One per screen, on the thing the screen is about. Everything else uses the type roles.
- **The progress is a string.** `OrpheusSeekBar` in the player, `PluckedProgressLine` on the mini player: it vibrates when a song starts and then rests, so it costs nothing while music plays.
- **Artwork bleeds to the edges** where it is the subject (player, album, artist, playlist) and fades into the page.
- **No boxes around rows.** A list row is artwork, two lines of text and its trailing control on the page itself: no card, border, shadow or divider.
  Space and type separate things; a filled surface means "this is raised" (dock, sheet, dialog, menu) or "this is a control".
- **Quiet chrome:** no gradients other than the artwork fade and the playing-row tint, no glow, no `>` prompts, no blinking cursors, no decorative icons in tiles.

## Tokens

- **Color roles:** `background`/`surface` page, `surfaceContainer` raised (dock, sheets, dialogs), `surfaceContainerHigh` controls and fields, `surfaceContainerHighest`/`outlineVariant` hairlines and tracks,
  `onSurface` text, `onSurfaceVariant` secondary text and idle icons, `outline` inactive marks, `primary`/`onPrimary` accent, `error` destructive.
  Selected chip or segment: `primary` fill with `onPrimary`. Selected or playing row: title in `primary` over `primary` at 12% fading to nothing at the right.
- **Type roles:** headings (`display*`, `headline*`, `titleLarge`) carry the voice; `titleMedium` row title, `bodySmall` row detail, `labelLarge` buttons, `labelMedium` chips and times.
  Screens never set `fontFamily`, and never add `fontWeight` to a heading: its weight belongs to the theme.
- **Shapes:** `TerminalCornerShape` artwork and tiles, `OrpheusButtonShape` buttons, `OrpheusSearchBarShape` fields, `CircleShape` only for the play button and avatars. Read them from the theme, never a fixed radius.
- **Spacing:** `OrpheusSpacing` (4, 8, 12, 16, 24 dp). Every screen has one text edge at 16 dp, left and right. A row is 64 dp with 48 dp artwork; a compact track row is 48 dp.
- **Density:** controls of a screen share one row; a lone button never takes a row of its own while there is room. No empty band between a header and its content.
- **Motion:** `OrpheusMotion`. Open in `DurationFast` (250 ms), close in `DurationQuick` (150 ms), both on `EaseSmoothOut`; no overshoot on controls in a row, presses or selection.
  Entrances start at 0.9 scale or more, list stagger stops after 7 rows and never replays on scroll, and every infinite loop checks `rememberReduceMotion()`.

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

These come from the owner's UI playbook (`YuukiFST/ui-playbook`) and the dark redesign the owner approved on 2026-12-24.
