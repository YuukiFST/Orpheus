# Changelog

All notable changes to Orpheus will be documented in this file.

## [Unreleased]

## [1.0.52] - 2026-12-24

### Added
- Six dark themes, each with its own colors, lettering, corners and progress line: Lyre (the new default), Styx, Ember, Eurydice, Phosphor and Cover, which follows the playing cover. Light and Sakura stay available.
- Settings, Appearance shows every theme as a tile drawn in its own look.

### Changed
- Every screen has a new look: covers run edge to edge in the player and on album, artist and playlist pages, titles are large, and lists have no boxes around them.
- The mini player and the navigation bar are one dock, and the song's progress is a string along its top that vibrates when a song starts.
- The full-width dock is the default for anyone who never chose a navigation bar style; the floating bar is still in Settings.

## [1.0.51] - 2026-12-24

### Fixed
- New versions install over this one and keep your likes, playlists and settings. Until 1.0.50 every version was signed with a different key, so Android refused the update. Coming from 1.0.50 or earlier needs one last reinstall: export a backup in Settings, Backup & Restore, uninstall, install 1.0.51 and import it.

## [1.0.50] - 2026-12-24

### Changed
- The first three YouTube search results start playing in about 0.3 s; the second and third used to take about 0.85 s.
- Opening and closing the player is smoother: about half as many late frames.
- The songs list, its scrolling and "play all" read a large library many times faster, and liking a song no longer reloads the lists.
- Switching between Library, Search and Downloads is smoother and takes about 19% less processor time.
- Screens open with their content already in place instead of flashing an empty state or losing the scroll position.
- The small equalizer beside the current song moves at full smoothness again; 1.0.49 had cut it to 20 frames a second.
- The app download is about 3 MB smaller: the Japanese dictionary for lyrics keeps only what the app reads, with the same result.

### Fixed
- "Rebuild database" in Settings no longer deletes your likes, saved lyrics and artist pictures.
- The volume adjustment of a song applies from its first note after a skip.

## [1.0.49] - 2026-12-24

### Changed
- The app download is about 19% smaller (33.8 MB instead of 41.6 MB on 64-bit phones): the bundled fonts no longer carry thousands of icons the app never shows. Text looks the same.
- A YouTube track starts and downloads sooner: finding its audio takes about 1.5 s instead of 2.5 s the first time and 0.6 s instead of 1.3 s after that, because the app no longer waits for related videos it does not show.
- The Albums tab loads about 8x faster and the Artists tab about 1.4x faster when only some folders are allowed.
- The app shows its first screen about 17% sooner and holds about 11 MB less memory once open.
- The library reads the first songs page once at startup instead of up to twice, and loads the rest of the library after it.
- Playing music with the library open uses less than half the processor time: the small equalizer beside the current song redrew the screen 60 times a second and now does it 20 times.
- Less work while music plays: the saved queue is rewritten only when it changes, widgets cost nothing when none is placed, and the position updates once per second while the player is closed.
- Changing song, dragging the player, reading synced lyrics and collapsing artist or genre headers redraw only what changed.
- The title of the current song in a list stops scrolling while playback is paused, as in the player.

## [1.0.48] - 2026-12-23

### Changed
- Cover shapes in the queue, genre and song info screens follow a theme change right away.

### Removed
- The hidden brick breaker game in About.
- "Force Daily Mix" and "Force stats" in Settings: they only fed screens the app no longer opened.
- The Home, Stats, Daily Mix, Recently Played and DJ Space screens, which had no way in.
- Bluetooth, Wi-Fi state, local network and location permissions, which nothing used.

## [1.0.47] - 2026-12-18

### Changed
- Dark and Light use JetBrains Mono everywhere outside Settings; leftover rounded and variable fonts on rows, sheets, detail titles and Stats are gone. Sakura keeps its rounded font.
- Secondary text (artist, album, dates) is a step lighter than titles, so each row reads as title and detail.
- Selected tabs, rows and range chips get a visible tint in Dark and Light instead of a fill that matched the page.
- Home: one text edge for every section, no gradient band or repeated thumbnails on the Daily Mix card, and a lighter stats card.
- Stats: the two totals share one strip, only the top bar of each ranking is full color, future days show a dash instead of zero, the donut slices are drawn to their real size, and a range with no plays shows one message instead of seven empty cards.
- Empty screens (Library, Search, Downloads, playlists, Stats, Recently played) share one design that says what is missing and offers one action, such as "Show all sources" or "Search all types".
- Spinners wait 300 ms before appearing, so fast screens open without a flash; YouTube search and the Folders tab load with placeholder rows.
- Animations no longer bounce on buttons, rows, tabs or the mini player, list entrances do not replay when scrolling back, and looping animations stop when Android's "Remove animations" is on.
- A fast flick now dismisses the mini player or a queue song even when it has not been dragged far.
- Reorder in Liked sits in the action row beside sort, and long folder paths in the breadcrumb collapse to the first and last folders.
- Messages and errors are rewritten in plain sentence case, and errors end in an action: Try again, Back, or Search all types.

### Fixed
- Deleting a downloaded file or several playlists now asks for a second tap first, and blocking a YouTube channel can be undone from its message.
- "Added to queue" and similar messages no longer pile up one after another.
- TalkBack can move and remove queue songs, adjust equalizer bands, and hears which bottom tab is selected.
- The equalizer curve dots are visible in the Light theme.
- The crash report opens with a short message instead of a raw stack trace, and copies as a Markdown report with the app and Android versions.

## [1.0.46] - 2026-12-11

### Fixed
- A downloaded YouTube track no longer fails with "Couldn't play this track" when it was already in the queue as a stream, or was in the queue the app restored: it now plays from the downloaded file, with or without a connection.
- YouTube tracks added to the queue from the library, put back with Undo, or reshuffled no longer fail to play.

## [1.0.45] - 2026-12-04

### Added
- YouTube downloads now go through a queue: one at a time, in order, and kept across app restarts.
- The Downloads screen shows the queue: the current download with progress and speed, "Up next" with drag to reorder and "Download next", and failed downloads with Retry and Retry all.
- YouTube search results offer "Download next" and show a mark for queued, downloading, and downloaded tracks.

### Changed
- YouTube downloads are about 257x faster: they now use range requests over 4 parallel connections instead of one plain request that YouTube throttles to about 32 KB/s. On the test connection a 3.4 MB track took 0.41 s instead of 106.6 s.
- The Library "Songs" tab is now "Offline".

## [1.0.44] - 2026-11-25

### Added
- Block a YouTube channel from a search result menu to hide its videos; unblock it in Settings under YouTube Search.

### Changed
- App themes are now Dark, Light, Sakura, or follow system. A removed dark theme falls back to Dark, and Rose Pine to Light.

### Fixed
- Downloading a YouTube search result no longer fails with EPERM when the audio is WebM.
- Setting a YouTube track as a phone sound downloads it first instead of failing.
- Playlists with YouTube tracks no longer show 0 songs.

## [1.0.43] - 2026-11-25

### Changed
- Swiping the app away from Recents silences audio right away instead of after the playback position is saved.
- Playback starts after 1 second of buffer instead of 2.5 seconds, and resumes after a rebuffer at 2 seconds instead of 5.
- Swiping the mini player away cuts the audio when the swipe commits, not after the slide-out animation.
- The player buffers the first seconds of the next queue item, so a skip starts from memory.
- Tapping a Library song starts it before the full queue is built; the rest of the queue is attached while it plays.

## [1.0.40] - 2026-08-29

### Changed
- YouTube Search paints after the first NewPipe page; later pages still merge in without duplicate videoIds.
- YouTube playlist start no longer waits on Room `recordPlayed` before extract; history still records in the background.
- Prefetch and play share one in-flight stream extract per video and quality.
- Skip/next neighbors attach as each stream resolves instead of after the full queue extract.
- Foreground library catch-up uses the same 6 hour interval as startup sync (60s flap guard and MediaStore-change sync unchanged).

## [1.0.39] - 2026-08-28

### Added
- YouTube Search settings: audio quality (High default, Medium ~128 kbps, Low ~64 kbps), search-as-you-type toggle, and debounce delay. Prefs export with global settings backup.

### Fixed
- Tapping a YouTube Search result no longer reports a false offline error when search HTTP is cancelled.
- Artist/title search loads up to three result pages (deduped).
- Recent searches record playing a result, not only Enter.
- Reordering the playlist that is playing updates the player queue so Next follows the new order.
- Recents TaskDescription uses API 33 Builder behind an SDK check so lintDebug NewApi passes.

## [1.0.38] - 2026-08-12

### Fixed
- App launch crash on Android 13+: `TaskDescription.Builder.setIcon` rejected `Icon.createWithBitmap` (`TYPE_RESOURCE` only); use drawable resource id instead.

## [1.0.37] - 2026-08-12

### Fixed
- Splash/install/recents no longer use light-mode chrome: dark splash always, composed gold-on-black splash glyph, monochrome themed-icon layer removed, recents uses decoded composed bitmap.

## [1.0.36] - 2026-08-12

### Fixed
- Launcher icon restored to gold logo on black (brand asset); splash uses transparent gold with black icon plate; overview/recents forced to composed `ic_launcher` via TaskDescription.

## [1.0.35] - 2026-08-12

### Fixed
- Launcher/splash/recents icon contrast: dark ink on light adaptive plate, dedicated splash drawable (no washed-out light-on-light logo).

## [1.0.34] - 2026-08-11

### Fixed
- YouTube Search history only records explicit searches (IME submit / suggestion tap), not intermediate typing debounce queries.
- Liked backup restore applies manual order in the UI (`liked_manual` sort) so reordered Liked lists survive import.
- Launcher icon uses a light adaptive background and monochrome layer so the Orpheus logo is visible on the home screen (not only on splash).
- Liked/YouTube mixed playback attaches the rest of the queue with `addMediaItems` instead of mid-play `setMediaItems`+`prepare`, avoiding the early pause/resume; Liked tab prefetches the first YouTube streams for faster cold-start taps.

## [1.0.33] - 2026-08-08

### Fixed
- Explicit Add to queue trims playlist continuation after the current track, plays queued items next, and stops when the user queue ends (no Liked wrap-back).
- Playlist backup export/restore round-trips YouTube Search tracks in `playlist_youtube_tracks`.
- Liked/library fast-start queue attach no longer storms timeline listeners mid-playback (pause/resume around ~00:11).
- Playlists Import button outline settles faster when switching from Liked.

## [1.0.32] - 2026-08-01

### Added
- Library Liked and Playlists tabs support Reorder mode: drag to set a manual order (local + YouTube Liked; user playlists). Choosing another sort leaves Manual.
- Room v5: `liked_order` table and `playlists.display_order`; included in Liked/Playlists backup.
- Stats Top 20 most-played section with All / Local / YouTube filters.
- YouTube Search add-to-playlist sheet can create a playlist when none exist.

### Fixed
- YouTube Search field clear (X); recent searches persist after successful search.
- Library default tab order puts Playlists immediately after Liked.
- Liked YouTube tracks add to playlists via the YouTube playlist table; Remove (not Delete) for YouTube items in playlist detail.
- Mixed local + YouTube playlist drag reorder persists correctly across reopen.

## [1.0.31] - 2026-07-26

### Fixed
- Switching tracks (YouTube or local) now silences the previous audio immediately on tap, instead of waiting for the next stream/media item to resolve.

## [1.0.30] - 2026-07-26

### Changed
- Playlist import no longer wipes existing playlists; new playlists are added automatically.
- Conflicting playlists (same id or name) ask for Merge, Replace, or Ignore during restore in Settings and Setup.

## [1.0.29] - 2026-07-26

### Changed
- YouTube search tap publishes the mini player optimistically before stream resolution.
- YouTube search uses shorter adaptive debounce, suggestion cache, and no longer cross-cancels concurrent NewPipe HTTP calls.
- Soft-chrome taps get Material ripple; press scale is faster; play/pause and favorite toggle optimistically.
- Full-player controls appear earlier (default delay off, lower content appear threshold).
- Cold start defers SyncManager construction, non-Library flows, and one-shot favorites migration.
- First search result stream URL is prefetched into the stream cache.

## [1.0.28] - 2026-07-25

### Fixed
- Cold start no longer crashes when deferred `SyncManager.start()` registered a lifecycle observer off the main thread.
- Night splash theme includes required `Theme.SplashScreen` attributes (`postSplashScreenTheme`, icon, background).

### Changed
- Commit generated Baseline Profiles so ART can AOT hot Orpheus startup and first-screen paths on install.

## [1.0.27] - 2026-07-25

### Changed
- Player, library, and search screens collect narrow UI state slices to reduce recomposition during playback.
- Cold start defers notification channel setup, YouTube init, sync, and DataStore mirror refresh to a background scope.
- Media controller connects on demand instead of binding during `MainActivity` creation.
- Setup theme picker no longer marks Dark Mode as recommended.

### Fixed
- YouTube search and download requests cancel in-flight OkHttp calls when superseded.
- YouTube thumbnails pick the correct URL variant for list target sizes.

## [1.0.26] - 2026-07-25

### Added
- Orpheus brand logo as launcher icon, README header, and About screen artwork.

### Changed
- README screenshots updated to current Now Playing and Appearance UI.

## [1.0.25] - 2026-07-25

### Fixed
- Mini player reappears after swipe-dismiss when starting a new song (stale dismiss clear no longer wipes the new session).

## [1.0.24] - 2026-07-25

### Fixed
- Library Liked song rows no longer use NavBar corner radius as card chrome; default list shape restored.
- Mini player keeps Rounded corners on screens where the tab NavBar is hidden (e.g. Settings).
- Setup Back/Next sit above system navigation via `navigationBarsPadding()`.

## [1.0.23] - 2026-07-25

### Added
- Settings-only themes: Ethereal, Rose Pine, Catppuccin Mocha (Omarchy palettes), and Sakura (creative pink), with ThemePersonality soft chrome.

### Fixed
- Setup Next no longer uses square FAB/outline chrome; matches Back IconButton family.
- Rounded Visual Style: navbar tips and corner-radius preview coerce radius 0 → 28; dp label matches preview.

## [1.0.22] - 2026-07-25

### Fixed
- App defaults to Rounded corners; navbar radius promotes from 0 to 28 when Rounded is on (legacy installs no longer show square tips).
- Setup Back/Next share the same directional icon slide+fade (no spinning FAB).
- Library bottom-nav tap no longer sticks when the nav graph was briefly unavailable.

### Changed
- Pixel theme surface/container roles filled for closer PixelPlayerOSS look; CRT overlay experiment removed.
- Device helper script `scripts/celular.sh` for opening the emulator without agent UI driving.

## [1.0.21] - 2026-07-25

### Changed
- Design-system foundation: shared `OrpheusSpacing` scale, motion distance tokens, documented Title/Meta/Label type roles, and `LocalTerminalChrome` gates for terminal borders/press chrome.
- Player and mini player layout rhythm, typography roles, and spacing tokens; mini player height 72dp for readable title/meta.
- Library song rows, Search/YouTube insets and row chrome, Settings row borders and hub chevrons, Setup page padding and heading roles — polish in place on the existing Orpheus look (no new palette).

## [1.0.20] - 2026-07-25

### Changed
- Setup: Next/Back use directional icon slide instead of the large spinning FAB morph.
- Mini player swipe dismiss stops playback without the Playlist dismissed undo bar.

### Fixed
- System media notification swipe pauses audio but keeps the in-app mini player so playback can resume from the same point.
- Closing Orpheus from Recents always stops and unloads playback.

## [1.0.19] - 2026-07-24

### Added
- Setup: Back control on the bottom bar for previous steps.

### Fixed
- Notification swipe unload no longer falls through to Media3 sticky start and revive playback.
- Mini player stay hidden after Playlist dismissed undo timeout; DualPlayer engines cleared on dismiss.

## [1.0.18] - 2026-07-24

### Fixed
- Mini player no longer flashes behind the Playlist dismissed undo bar after swipe dismiss.
- Swiping away the media notification stops and unloads playback (both DualPlayer engines).
- YouTube Search/player artist label prefers the publishing channel when NewPipe returns a collab byline (e.g. `nikmouu and Novatroop` → `nikmouu`).

## [1.0.17] - 2026-07-24

### Added
- Search: Add to queue menu action for appending tracks while playback is active.

### Changed
- Setup: corner radius customization removed from first-run flow.
- Search: Play Once menu item removed; tap-to-play remains the default action.
- Search: artist label and click use YouTube uploader when available.

### Fixed
- Mini player dismiss clears the queue so a second bar does not appear.
- Processing playback action notification is no longer shown.
- Search playback is isolated from Liked so switching contexts does not continue the wrong queue.

## [1.0.16] - 2026-07-23

### Added
- Pixel theme mode with Google-style pastel palette, selectable in Settings and setup.

### Changed
- Settings category tiles use monochrome styling in Light, Dark, and Follow System; pastel fills remain for Pixel theme only.
- Search bars show a terminal-style `>` prompt instead of a search icon.
- Settings navigation transitions use OrpheusMotion fast duration (250ms) instead of 450ms.

### Fixed
- Liked queue wraps to the first track at the end of the list when repeat is off.
- Dismissing the mini player or swiping away the notification stops playback; sheet no longer revives after a single dismiss swipe.
- Corner radius preview, Liked song rows, and mini player sheet honor the nav bar radius preference.
- About screen no longer shows GitHub Sponsors links.

## [1.0.15] - 2026-07-22

### Fixed
- About screen now credits YuukiFST and links to the Orpheus repository instead of upstream PixelPlayer maintainers.
- Search playback switches tracks correctly when selecting another song while one is already playing.

## [1.0.14] - 2026-07-22

### Changed
- Light mode is now the default theme for new installs and unset preferences.

### Fixed
- Light mode search bar and library tabs now show black outlines.
- Library header tabs and surfaces honor the rounded visual style setting instead of staying square.

## [1.0.13] - 2026-07-22

### Added
- Visual style setting: square or rounded corners for buttons, cards, and search bar.
- `OrpheusSwitch` respects the visual style preference (square track/thumb in square mode).

### Changed
- App theme uses monochrome black/white palette: light mode white background with black text and outlines; dark mode inverted.
- Settings screens no longer block input during navigation transitions and scroll the collapsible top bar without per-frame coroutine churn.

### Fixed
- Search playback keeps optimistic mini player updates while ExoPlayer still reports the previous track.
- Switches no longer stay rounded when square visual style is selected.

## [1.0.12] - 2026-07-22

### Changed
- Unified `Orpheus*` button components across sheets, dialogs, settings, and player.
- Tokenized motion with typed `OrpheusMotion` tween helpers (open 250ms / close 150ms).
- Terminal press scale and phosphor glow feedback on interactive controls.

### Fixed
- YouTube-liked tracks no longer reuse local MediaController queue when the playback context includes YouTube media IDs.

## [1.0.11] - 2026-07-22

### Changed
- Mini player updates instantly when selecting a new track from search or library; optimistic UI state applies before async queue prep.
- Faster mini player color transition (120ms) when switching songs.

## [1.0.10] - 2026-07-22

### Fixed
- Liked tab playback: full-queue handoff no longer cancels itself before `playSongs` starts; favorites queue now includes YouTube likes via `getFavoriteSongsForSelection()`.

### Changed
- CRT overlay, motion tokens, and list stagger polish across library and player UI.
- Replaced ad-hoc animation durations with `OrpheusMotion` in scroll bar, full player, queue sheet, and setup flows.

## [1.0.9] - 2026-07-21

### Fixed
- Library crash on v1.0.8 (`pageEventFlow` double collection) when opening Liked with YouTube favorites: stop merging YouTube into the local pager flow; show YouTube likes above the paged local list and collect paging only on the visible tab.

## [1.0.8] - 2026-07-21

### Fixed
- Library crash (`pageEventFlow` double collection) when opening Library after liking a YouTube track: cache paging flows in `LibraryStateHolder`, collect only per visible tab, and merge YouTube favorites without re-subscribing to the local pager.

## [1.0.7] - 2026-07-21

### Fixed
- Library crash from collecting the same Paging 3 flow twice (`pageEventFlow` IllegalStateException) when opening songs/albums/artists/liked tabs.
- Removed duplicate `cachedIn` subscription on `songsPagingFlow` in `PlayerViewModel` and simplified repository `Pager` wiring.

## [1.0.6] - 2026-07-21

### Changed
- CRT/terminal UI redesign: flat corners everywhere, black monochrome palette, green accent, JetBrains Mono Nerd typography.
- Sliders, scrollbars, widgets, equalizer, and canvas draws use square shapes instead of rounded pills/circles.
- Default player theme is now static DEFAULT instead of album-art-driven colors for new installs.

### Removed
- RoundedStarShape and remaining smooth-corner shape helpers superseded by TerminalCornerShape.

## [0.1.0] - 2026-06-09

### Initial release
- First public FOSS release of Orpheus, an OSS-focused Android music player.
- Includes local music playback, playlists, favorites, lyrics, listening stats, dynamic Material 3 theming, widgets, and backup/restore.
- Keeps self-hosted library support for Navidrome/Subsonic and Jellyfin, plus optional LRCLIB lyrics and Deezer artist artwork lookups.

### Removed for FOSS
- Removed non-FOSS and Google Play oriented integrations: Telegram, NetEase, QQ Music, Google Drive, Gemini, Cast, Wear OS, Play Store billing, Firebase, Crashlytics, and Google Play Services runtime dependencies.
- Removed public scrobbling integrations such as Last.fm and ListenBrainz; self-hosted Navidrome/Subsonic playback reporting remains scoped to the user's own server.
- Removed bundled translations and the in-app language selector for the first FOSS release; the initial source release ships with English resources only.
- Removed release paths that depended on local/private signing artifacts, dummy signing values, or app-store-only assumptions.

### Release readiness
- Added privacy notes, security notes, and contributor guidance.
- Release builds now stay unsigned when local signing keys are absent, and `orpheus.disableReleaseSigning=true` forces unsigned verification builds even on a maintainer machine.
- Documented third-party asset and dependency licenses, including native/binary Maven artifacts and JitPack source trails.

### Security and privacy
- The loopback cloud-stream proxy now requires a per-session token so other apps on the device cannot stream the user's cloud library by guessing local proxy URLs.
- Backup restore now ignores preference keys owned by dedicated module handlers, preventing crafted global-settings payloads from bypassing module validation.
- Release logging is tightened so HTTP request headers and remaining raw Android logs do not bypass the Timber release filter.

### App polish included in this FOSS release
- Added smart playlist persistence, duplicate-track scanning, playback speed control, clearer playback/sync failure messages, and retry actions on album/artist detail failures.
- Improved accessibility for toggle states and song row actions.
