package com.example

import com.example.data.scanner.AudioTrackFilter
import com.example.data.scanner.ScannedAudioCandidate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTrackFilterTest {

    private fun baseTrack() = ScannedAudioCandidate(
        title = "Midnight City",
        displayName = "Midnight City.mp3",
        artist = "M83",
        album = "Hurry Up, We're Dreaming",
        durationMs = 243_000L,
        sizeBytes = 5_800_000L,
        relativePath = "Music/M83/",
        absolutePath = "/storage/emulated/0/Music/M83/Midnight City.mp3"
    )

    @Test
    fun acceptsRealTaggedSong() {
        assertTrue(AudioTrackFilter.isLikelyMusicTrack(baseTrack()))
    }

    @Test
    fun acceptsRealUntaggedHighBitrateDownload() {
        // 3 minutes at ~192 kbps = ~4.3 MB
        val track = baseTrack().copy(
            title = "Summer Mix",
            displayName = "Summer Mix.mp3",
            artist = "<unknown>",
            album = "Download",
            durationMs = 180_000L,
            sizeBytes = 4_320_000L,
            relativePath = "Download/",
            absolutePath = "/storage/emulated/0/Download/Summer Mix.mp3"
        )
        assertTrue(AudioTrackFilter.isLikelyMusicTrack(track))
    }

    @Test
    fun rejectsLowBitrateUntaggedGenericMp3() {
        // 4 minutes at ~32 kbps = ~960 KB (> 500 KB floor, but low bitrate + untagged)
        val junk = baseTrack().copy(
            title = "lecture_clip",
            displayName = "lecture_clip.mp3",
            artist = "<unknown>",
            album = "Download",
            durationMs = 240_000L,
            sizeBytes = 960_000L,
            relativePath = "Download/",
            absolutePath = "/storage/emulated/0/Download/lecture_clip.mp3"
        )
        assertFalse(AudioTrackFilter.isLikelyMusicTrack(junk))
    }

    @Test
    fun rejectsSystemAudioFlags() {
        assertFalse(AudioTrackFilter.isLikelyMusicTrack(baseTrack().copy(isMusic = false)))
        assertFalse(AudioTrackFilter.isLikelyMusicTrack(baseTrack().copy(isRingtone = true)))
        assertFalse(AudioTrackFilter.isLikelyMusicTrack(baseTrack().copy(isNotification = true)))
        assertFalse(AudioTrackFilter.isLikelyMusicTrack(baseTrack().copy(isAlarm = true)))
        assertFalse(AudioTrackFilter.isLikelyMusicTrack(baseTrack().copy(isPodcast = true)))
        assertFalse(AudioTrackFilter.isLikelyMusicTrack(baseTrack().copy(isRecording = true)))
    }

    @Test
    fun rejectsJunkChatAndRecorderFolders() {
        val junkPaths = listOf(
            "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio/",
            "Telegram/Telegram Audio/",
            "Recordings/Voice Recorder/",
            "MIUI/sound_recorder/call_rec/",
            "Ringtones/",
            "Notifications/",
            "Alarms/",
            "Podcasts/"
        )
        junkPaths.forEach { path ->
            val candidate = baseTrack().copy(relativePath = path, absolutePath = "/storage/emulated/0/$path/file.mp3")
            assertFalse("Expected rejection for path: $path", AudioTrackFilter.isLikelyMusicTrack(candidate))
        }
    }

    @Test
    fun rejectsRecorderAndTimestampFilenames() {
        val junkNames = listOf(
            "AUD-20260510-WA0012.mp3",
            "PTT-20260510-WA0003.opus",
            "recording_042.mp3",
            "voice_12.m4a",
            "20260510_142011.mp3",
            "1715350000123.mp3"
        )
        junkNames.forEach { name ->
            val candidate = baseTrack().copy(displayName = name, title = name.substringBeforeLast('.'))
            assertFalse("Expected rejection for filename: $name", AudioTrackFilter.isLikelyMusicTrack(candidate))
        }
    }

    @Test
    fun rejectsShortAndTinyAudioFiles() {
        assertFalse(AudioTrackFilter.isLikelyMusicTrack(baseTrack().copy(durationMs = 18_000L)))
        assertFalse(AudioTrackFilter.isLikelyMusicTrack(baseTrack().copy(sizeBytes = 250_000L)))
    }
}
