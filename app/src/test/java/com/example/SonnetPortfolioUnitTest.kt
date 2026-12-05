package com.example

import com.example.ai.SonnetAiService
import com.example.data.db.entity.PlayHistoryEntity
import com.example.domain.analytics.ListeningInsightsAggregator
import com.example.domain.model.Track
import com.example.player.EqualizerPreset
import com.example.player.SpectrumAudioProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.sin

class SonnetPortfolioUnitTest {

    @Test
    fun spectrumBands_silenceProducesZeros() {
        val silence = FloatArray(SpectrumAudioProcessor.FFT_SIZE)
        val bands = SpectrumAudioProcessor.computeSpectrumBands(silence, sampleRate = 44_100)
        assertEquals(SpectrumAudioProcessor.BAND_COUNT, bands.size)
        assertTrue(bands.all { it == 0f })
    }

    @Test
    fun spectrumBands_440HzSinePeaksInExpectedLogBand() {
        val sampleRate = 44_100
        val n = SpectrumAudioProcessor.FFT_SIZE
        val samples = FloatArray(n) { i ->
            (0.8 * sin(2.0 * PI * 440.0 * i / sampleRate)).toFloat()
        }
        val bands = SpectrumAudioProcessor.computeSpectrumBands(samples, sampleRate = sampleRate)
        assertEquals(SpectrumAudioProcessor.BAND_COUNT, bands.size)
        assertTrue(bands.all { it in 0f..1f })

        val peakIndex = bands.indices.maxByOrNull { bands[it] } ?: -1
        // 440Hz on a 40Hz..16kHz 24-band log scale lands around band 9..10
        assertTrue("Expected 440Hz peak near band 8..11 but got $peakIndex", peakIndex in 8..11)
        assertTrue("Expected strong peak magnitude, got ${bands[peakIndex]}", bands[peakIndex] > 0.5f)
    }

    @Test
    fun listeningInsights_computesTotalsStreakHourlyAndTopStats() {
        val tz = TimeZone.getTimeZone("UTC")
        fun epochAt(year: Int, monthZeroBased: Int, day: Int, hour: Int): Long {
            return Calendar.getInstance(tz).apply {
                set(year, monthZeroBased, day, hour, 15, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        val trackA = Track(id = 1L, title = "Midnight Echo", artist = "Aria", album = "Nocturne", durationMs = 200_000L, uri = "content://1", albumArtUri = null)
        val trackB = Track(id = 2L, title = "Glass Horizon", artist = "Aria", album = "Nocturne", durationMs = 180_000L, uri = "content://2", albumArtUri = null)
        val trackC = Track(id = 3L, title = "Pulse Drive", artist = "Kaito", album = "Kinetic", durationMs = 240_000L, uri = "content://3", albumArtUri = null)

        val nowMs = epochAt(2026, Calendar.MAY, 10, 22)
        val history = listOf(
            PlayHistoryEntity(1, 1L, epochAt(2026, Calendar.MAY, 10, 21), listenedMs = 190_000L, completed = true),
            PlayHistoryEntity(2, 1L, epochAt(2026, Calendar.MAY, 9, 21), listenedMs = 120_000L, completed = false),
            PlayHistoryEntity(3, 2L, epochAt(2026, Calendar.MAY, 8, 9), listenedMs = 180_000L, completed = true),
            // Gap on May 7 breaks streak before May 6
            PlayHistoryEntity(4, 3L, epochAt(2026, Calendar.MAY, 6, 14), listenedMs = 60_000L, completed = false)
        )

        val insights = ListeningInsightsAggregator.compute(
            history = history,
            tracks = listOf(trackA, trackB, trackC),
            nowMs = nowMs,
            timeZone = tz
        )

        assertEquals(4, insights.totalPlays)
        assertEquals(550_000L, insights.totalListenedMs)
        assertEquals(2, insights.completedPlays)
        assertEquals(3, insights.uniqueTracksPlayed)
        assertEquals(3, insights.currentDayStreak)
        assertEquals(2, insights.hourlyDistribution[21])
        assertEquals(1, insights.hourlyDistribution[9])
        assertEquals(1, insights.hourlyDistribution[14])
        assertEquals(1L, insights.topTracks.first().track.id)
        assertEquals(2, insights.topTracks.first().playCount)
        assertEquals("Aria", insights.topArtists.first().artist)
        assertEquals(3, insights.topArtists.first().playCount)
    }

    @Test
    fun parseMoodPlaylistJson_filtersHallucinatedIdsAndPreservesRealOnes() {
        val raw = """
            {
              "title": "Late Night Glass",
              "description": "Calm synth textures for midnight driving.",
              "trackIds": [10, 9999, 20, 10, 42]
            }
        """.trimIndent()

        val result = SonnetAiService.parseMoodPlaylistJson(raw, validTrackIds = setOf(10L, 20L, 30L))
        assertEquals("Late Night Glass", result.title)
        assertEquals("Calm synth textures for midnight driving.", result.description)
        assertEquals(listOf(10L, 20L), result.trackIds)
    }

    @Test(expected = IllegalArgumentException::class)
    fun parseMoodPlaylistJson_throwsWhenNoValidTracksMatch() {
        val raw = """{"title":"Ghost Mix","description":"None","trackIds":[888,999]}"""
        SonnetAiService.parseMoodPlaylistJson(raw, validTrackIds = setOf(1L, 2L))
    }

    @Test
    fun extractPresetFromLinerNotes_parsesPresetAndStripsMarker() {
        val raw = "Warm analog chords open into a spacious late-night groove.\n\nEQ_PRESET: ELECTRONIC"
        val (clean, preset) = SonnetAiService.extractPresetFromLinerNotes(raw)
        assertEquals("Warm analog chords open into a spacious late-night groove.", clean)
        assertEquals(EqualizerPreset.ELECTRONIC, preset)
    }
}
