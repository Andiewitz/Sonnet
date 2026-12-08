# Sonnet

Local Android music player built with Kotlin, Jetpack Compose, Media3 (ExoPlayer + MediaSession), Room, and Firebase AI Logic.

Current release: **v1.1.0** (`versionCode = 3`)

## Features

- Local audio library indexing and search across tracks, albums, artists, and playlists
- Queue playback with shuffle, repeat all, repeat one, crossfade transitions, equalizer, and volume normalization
- Full-screen playlist creation and editing with custom Photo Picker covers, preset covers, descriptions, inline song removal, and delete confirmation
- Gemini playlist curator with a single search bar, portrait template cards, song-generated vertical barcodes, and artwork-derived flat OKLCH colors
- Live PCM audio spectrum view and listening insights
- Background playback service with custom notification controls and Bluetooth/lockscreen media session support
- In-app **What's new?** and **Patch Notes** screen under Settings

## Project Structure

- `app/src/main/java/com/example/data/` — Room database, DAOs, repositories, and DataStore preferences
- `app/src/main/java/com/example/domain/` — Domain models and use cases
- `app/src/main/java/com/example/player/` — `AudioPlayer`, `QueueManager`, `AlwaysNavigablePlayer`, `PlaybackService`, crossfade, equalizer, and spectrum processing
- `app/src/main/java/com/example/presentation/` — Compose screens, components, theme tokens, Liquid Glass surfaces, and OKLCH artwork color extraction
- `app/src/main/java/com/example/ai/` — Gemini playlist curation service
- `app/src/test/java/com/example/` — Local JVM unit and Robolectric tests
- `docs/` — Versioning convention and release changelog

## Running Tests

Run the local JVM and Robolectric test suite without an emulator:

```bash
./gradlew :app:testDebugUnitTest
```

## Documentation

- [Versioning Convention](docs/VERSIONING.md)
- [Changelog](docs/CHANGELOG.md)
