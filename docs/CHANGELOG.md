# Changelog

All notable changes to Sonnet are documented here, ordered newest first.
See [VERSIONING.md](VERSIONING.md) for version naming rules.

## [1.2.0] - 2026-12-09

### Added
- Queue management controls inside Now Playing to remove individual tracks or clear all upcoming songs.
- Sleep Timer sheet in Now Playing with 15/30/45/60 minute presets, **End of current song**, live countdown, and a 3-second smooth fade-out before pausing.
- Last-played song restoration on relaunch (restored paused without auto-play) and dedicated Home/Library recovery prompts for missing audio permission or empty device scans.

### Fixed
- Playback errors now surface a root snackbar notice and auto-skip to the next track within a bounded retry limit instead of stopping silently.
- Search keyboard now includes an IME Search action and dismisses automatically when scrolling or selecting results.

### Removed
- Removed unused `highQualityAudio` and `gaplessPlayback` dead preference stubs.

## [1.1.1] - 2026-12-09

### Fixed
- Eliminated 1-second audio cutouts when opening or closing Live PCM, Equalizer, and other menus by keeping playback continuously on the seamless 16-bit PCM audio pipeline instead of toggling hardware offload mid-playback.

## [1.1.0] - 2026-12-08

### Added
- First-launch Home state (**"Your music is ready"**) directly on the background with a large icon and **`#0071E3` Browse All Songs** pill button until your first play, replacing indefinite loading skeletons.
- Mandatory **All Songs** entry pinned across both Playlists (Home and Library) and Albums (Library and Album Detail).
- Custom `51×31dp` elastic toggle switches across Settings, Equalizer, and Developer HUD with hold widening, Gaussian bell-curve squash-and-stretch, underdamped spring overshoot, and drag support.

### Changed
- Upgraded primary pill buttons app-wide with two-stage spring press compression, minimum quick-tap dip, and underdamped release rebound.

## [1.0.1] - 2026-12-07

### Fixed
- Notification play and pause button staying stuck on one icon instead of reflecting live playback state.
- Notification button lag caused by repeated artwork/palette work, duplicate refresh dispatches, and crossfade delays on notification skips.
- Repeat all (`REPEAT_MODE_ALL`) looping only the current track instead of advancing through and looping the entire queue.
- Tracks occasionally stopping instead of looping due to `REPEAT_MODE_ONE` relying on `STATE_ENDED`, crossfade fade-in swallowing `STATE_ENDED`, empty-queue lookup running before repeat-one, transient notification audio-focus pauses, and a first-boot preference restore race.

### Added
- **What's new?** row in Settings (`About`) linking to a dedicated **Patch Notes** page.
- Project documentation (`README.md`, `docs/VERSIONING.md`, `docs/CHANGELOG.md`).
- Unit and Robolectric regression tests covering repeat-all/repeat-one queue cycling, notification play/pause state mapping, release-note versioning, and Patch Notes UI rendering.

## [1.0.0] - 2026-12-07

### Added
- Local audio library indexing, playback, queue management, shuffle, repeat modes, equalizer, volume normalization, and crossfade.
- Full-screen playlist creator and editor with custom Photo Picker covers, preset gradient covers, descriptions, inline song removal with undo, and destructive delete confirmation.
- Gemini playlist curator with a single Liquid Glass search bar, horizontal portrait player-style template cards, song-generated vertical barcodes, and flat artwork-derived OKLCH colors.
- Listening insights, live PCM audio spectrum view, and custom playback notifications.
