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
            version = "1.1.0",
            date = "Dec 8, 2026",
            isCurrent = true,
            changes = listOf(
                "Added a clean first-launch Home state (\"Your music is ready\") with a Browse All Songs button before your first play, replacing idle loading skeletons.",
                "Added All Songs as a mandatory, always-available Album and Playlist across Home and Library."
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
