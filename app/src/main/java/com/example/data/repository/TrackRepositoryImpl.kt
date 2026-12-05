package com.example.data.repository

import android.os.SystemClock
import com.example.data.db.dao.TrackDao
import com.example.data.db.entity.TrackEntity
import com.example.data.scanner.MediaStoreScanner
import com.example.domain.model.Track
import com.example.domain.repository.TrackRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex

class TrackRepositoryImpl(
    private val trackDao: TrackDao,
    private val scanAudio: suspend () -> List<Track>?,
    private val cooldownMs: Long = DEFAULT_SCAN_COOLDOWN_MS,
    private val clockMs: () -> Long = { SystemClock.elapsedRealtime() }
) : TrackRepository {

    constructor(
        trackDao: TrackDao,
        scanner: MediaStoreScanner
    ) : this(
        trackDao = trackDao,
        scanAudio = { scanner.scanLocalAudioOrNull() }
    )

    private val scanMutex = Mutex()

    @Volatile
    private var lastScanElapsedMs: Long = Long.MIN_VALUE

    override fun getAllTracks(): Flow<List<Track>> {
        return trackDao.getAllTracks().map { list ->
            list.map { Track(it.id, it.title, it.artist, it.album, it.albumArtUri, it.durationMs, it.uri) }
        }.distinctUntilChanged()
    }

    override fun getMostPlayedTracks(): Flow<List<Track>> {
        return trackDao.getMostPlayedTracks().map { list ->
            list.map { Track(it.id, it.title, it.artist, it.album, it.albumArtUri, it.durationMs, it.uri) }
        }.distinctUntilChanged()
    }

    override fun getLeastPlayedTracks(): Flow<List<Track>> {
        return trackDao.getLeastPlayedTracks().map { list ->
            list.map { Track(it.id, it.title, it.artist, it.album, it.albumArtUri, it.durationMs, it.uri) }
        }.distinctUntilChanged()
    }

    override fun getRecentTracks(): Flow<List<Track>> {
        return trackDao.getRecentTracks().map { list ->
            list.map { Track(it.id, it.title, it.artist, it.album, it.albumArtUri, it.durationMs, it.uri) }
        }.distinctUntilChanged()
    }

    override suspend fun getTrackById(id: Long): Track? {
        return trackDao.getTrackById(id)?.let {
            Track(it.id, it.title, it.artist, it.album, it.albumArtUri, it.durationMs, it.uri)
        }
    }

    override suspend fun scanDeviceForTracks(force: Boolean) {
        if (!force && lastScanElapsedMs != Long.MIN_VALUE) {
            val elapsed = clockMs() - lastScanElapsedMs
            if (elapsed in 0 until cooldownMs) return
        }
        if (!scanMutex.tryLock()) return // Already scanning, skip duplicate concurrent scan
        try {
            if (!force && lastScanElapsedMs != Long.MIN_VALUE) {
                val elapsed = clockMs() - lastScanElapsedMs
                if (elapsed in 0 until cooldownMs) return
            }
            val scannedTracks = scanAudio() ?: return
            trackDao.syncScannedTracks(
                scannedTracks.map {
                    TrackEntity(
                        id = it.id,
                        title = it.title,
                        artist = it.artist,
                        album = it.album,
                        albumArtUri = it.albumArtUri,
                        durationMs = it.durationMs,
                        uri = it.uri
                    )
                }
            )
            lastScanElapsedMs = clockMs()
        } finally {
            scanMutex.unlock()
        }
    }

    companion object {
        const val DEFAULT_SCAN_COOLDOWN_MS = 60_000L
    }
}
