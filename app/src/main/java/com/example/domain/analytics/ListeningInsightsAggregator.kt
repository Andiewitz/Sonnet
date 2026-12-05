package com.example.domain.analytics

import com.example.data.db.entity.PlayHistoryEntity
import com.example.domain.model.Track
import java.util.Calendar
import java.util.TimeZone

data class TopTrackStat(
    val track: Track,
    val playCount: Int,
    val totalListenedMs: Long
)

data class TopArtistStat(
    val artist: String,
    val playCount: Int,
    val totalListenedMs: Long,
    val artworkUri: String?
)

data class ListeningInsights(
    val totalPlays: Int = 0,
    val totalListenedMs: Long = 0L,
    val completedPlays: Int = 0,
    val uniqueTracksPlayed: Int = 0,
    val currentDayStreak: Int = 0,
    val hourlyDistribution: List<Int> = List(24) { 0 },
    val topTracks: List<TopTrackStat> = emptyList(),
    val topArtists: List<TopArtistStat> = emptyList()
)

object ListeningInsightsAggregator {

    fun compute(
        history: List<PlayHistoryEntity>,
        tracks: List<Track>,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): ListeningInsights {
        if (history.isEmpty()) return ListeningInsights()

        val trackById = tracks.associateBy { it.id }
        val hourly = IntArray(24)
        val playCountByTrack = mutableMapOf<Long, Int>()
        val listenedMsByTrack = mutableMapOf<Long, Long>()
        val dayKeys = mutableSetOf<Int>()

        var totalListenedMs = 0L
        var completedCount = 0
        val cal = Calendar.getInstance(timeZone)

        for (entry in history) {
            cal.timeInMillis = entry.playedAt
            val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            hourly[hour]++

            val dayKey = toEpochDay(cal)
            dayKeys.add(dayKey)

            val trackDuration = trackById[entry.trackId]?.durationMs ?: 0L
            // Use accurate measured duration when available; fall back to track duration if marked completed.
            val effectiveMs = when {
                entry.listenedMs > 0L -> entry.listenedMs
                entry.completed && trackDuration > 0L -> trackDuration
                else -> 0L
            }
            totalListenedMs += effectiveMs
            if (entry.completed) completedCount++

            playCountByTrack[entry.trackId] = (playCountByTrack[entry.trackId] ?: 0) + 1
            listenedMsByTrack[entry.trackId] = (listenedMsByTrack[entry.trackId] ?: 0L) + effectiveMs
        }

        val topTracks = playCountByTrack.entries
            .mapNotNull { (trackId, count) ->
                val track = trackById[trackId] ?: return@mapNotNull null
                TopTrackStat(
                    track = track,
                    playCount = count,
                    totalListenedMs = listenedMsByTrack[trackId] ?: 0L
                )
            }
            .sortedWith(
                compareByDescending<TopTrackStat> { it.playCount }
                    .thenByDescending { it.totalListenedMs }
                    .thenBy { it.track.title }
            )
            .take(5)

        val artistPlays = mutableMapOf<String, Int>()
        val artistDuration = mutableMapOf<String, Long>()
        val artistArt = mutableMapOf<String, String?>()

        for ((trackId, count) in playCountByTrack) {
            val track = trackById[trackId] ?: continue
            val artistName = track.artist.ifBlank { "Unknown Artist" }
            artistPlays[artistName] = (artistPlays[artistName] ?: 0) + count
            artistDuration[artistName] = (artistDuration[artistName] ?: 0L) + (listenedMsByTrack[trackId] ?: 0L)
            if (artistArt[artistName] == null && !track.albumArtUri.isNullOrBlank()) {
                artistArt[artistName] = track.albumArtUri
            }
        }

        val topArtists = artistPlays.entries
            .map { (artist, count) ->
                TopArtistStat(
                    artist = artist,
                    playCount = count,
                    totalListenedMs = artistDuration[artist] ?: 0L,
                    artworkUri = artistArt[artist]
                )
            }
            .sortedWith(
                compareByDescending<TopArtistStat> { it.playCount }
                    .thenByDescending { it.totalListenedMs }
                    .thenBy { it.artist }
            )
            .take(5)

        val streak = computeDayStreak(dayKeys, nowMs, timeZone)

        return ListeningInsights(
            totalPlays = history.size,
            totalListenedMs = totalListenedMs,
            completedPlays = completedCount,
            uniqueTracksPlayed = playCountByTrack.size,
            currentDayStreak = streak,
            hourlyDistribution = hourly.toList(),
            topTracks = topTracks,
            topArtists = topArtists
        )
    }

    private fun computeDayStreak(
        dayKeys: Set<Int>,
        nowMs: Long,
        timeZone: TimeZone
    ): Int {
        if (dayKeys.isEmpty()) return 0
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        val todayKey = toEpochDay(cal)

        // Streak counts if the user listened today or yesterday
        var cursor = when {
            todayKey in dayKeys -> todayKey
            (todayKey - 1) in dayKeys -> todayKey - 1
            else -> return 0
        }

        var streak = 0
        while (cursor in dayKeys) {
            streak++
            cursor--
        }
        return streak
    }

    private fun toEpochDay(cal: Calendar): Int {
        val localMidnightMs = cal.clone() as Calendar
        localMidnightMs.set(Calendar.HOUR_OF_DAY, 12)
        localMidnightMs.set(Calendar.MINUTE, 0)
        localMidnightMs.set(Calendar.SECOND, 0)
        localMidnightMs.set(Calendar.MILLISECOND, 0)
        return (localMidnightMs.timeInMillis / 86_400_000L).toInt()
    }
}
