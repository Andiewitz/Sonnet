package com.example.presentation.screen.settings

import androidx.compose.runtime.Immutable

@Immutable
data class ReleaseNote(
    val version: String,
    val date: String,
    val isCurrent: Boolean,
    val changes: List<String>
)

object ReleaseNotesCatalog {
    val releases: List<ReleaseNote> = listOf(
        ReleaseNote(
            version = "1.2.0",
            date = "Dec 9, 2026",
            isCurrent = true,
            changes = listOf(
                "Added queue editing in Now Playing: remove individual tracks from the queue or clear all upcoming songs with one tap.",
                "Added a Sleep Timer sheet in Now Playing with 15, 30, 45, and 60 minute presets, End of current song, live countdown, and smooth 3-second fade-out before pausing.",
                "Added last-played song restoration on relaunch (ready and paused in MiniPlayer) plus automatic recovery prompts when audio permission is missing or the library is empty.",
                "Fixed playback errors failing silently by surfacing a notice and bounded auto-skipping to the next playable track.",
                "Polished Search with a keyboard Search IME button and automatic keyboard dismissal when scrolling or tapping results, and removed unused audio-quality and gapless preference stubs."
            )
        ),
        ReleaseNote(
            version = "1.1.1",
            date = "Dec 9, 2026",
            isCurrent = false,
            changes = listOf(
                "Fixed 1-second audio cutouts when switching into or out of Live PCM, Equalizer, and playback menus by keeping playback locked on a seamless 16-bit PCM audio pipeline instead of toggling hardware offload mid-song."
            )
        ),
        ReleaseNote(
            version = "1.1.0",
            date = "Dec 8, 2026",
            isCurrent = false,
            changes = listOf(
                "Added a clean first-launch Home state (\"Your music is ready\") with a Browse All Songs button before your first play, replacing idle loading skeletons.",
                "Added All Songs as a mandatory, always-available Album and Playlist across Home and Library.",
                "Upgraded primary pill buttons with physical spring press compression and subtle overshoot rebound on release.",
                "Replaced toggle switches with custom elastic switches that widen on hold, stretch along a bell curve while sliding, overshoot softly before settling, and support dragging."
            )
        ),
        ReleaseNote(
            version = "1.0.1",
            date = "Dec 7, 2026",
            isCurrent = false,
            changes = listOf(
                "Fixed notification play and pause button staying stuck on one icon instead of reflecting live playback state.",
                "Fixed notification control lag by caching track artwork tints, removing duplicate refreshes, and skipping crossfade on notification skips.",
                "Fixed repeat all looping only the current track instead of advancing through and looping the full queue.",
                "Fixed songs stopping instead of looping when repeat one is active, a track ends during crossfade, the queue is empty on first boot, or a notification sound interrupts playback.",
                "Added What's new? in Settings and a dedicated Patch Notes page."
            )
        ),
        ReleaseNote(
            version = "1.0.0",
            date = "Dec 7, 2026",
            isCurrent = false,
            changes = listOf(
                "Initial release with local audio library playback, queue controls, shuffle, repeat modes, equalizer, volume normalization, and crossfade.",
                "Full-screen playlist creator and editor with custom photo covers, preset covers, descriptions, inline song removal, and delete confirmation.",
                "Gemini playlist curator with a single search bar, portrait player-style template cards, song-generated barcodes, and flat artwork-derived colors.",
                "Listening insights, live audio spectrum view, and custom playback notifications."
            )
        )
    )
}
