package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.ai.SonnetAiService
import com.example.data.datastore.UserPreferencesDataStore
import com.example.data.db.AppDatabase
import com.example.data.repository.PlayHistoryRepositoryImpl
import com.example.data.repository.PlaylistRepositoryImpl
import com.example.data.repository.TrackRepositoryImpl
import com.example.data.scanner.MediaStoreScanner
import com.example.domain.usecase.AddToPlaylistUseCase
import com.example.domain.usecase.GetAllTracksUseCase
import com.example.domain.usecase.GetPlayHistoryUseCase
import com.example.domain.usecase.GetPlaylistsUseCase
import com.example.player.AudioPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppContainer(private val context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database = Room.databaseBuilder(context, AppDatabase::class.java, "sonnet_db")
        .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
        .build()

    val userPreferencesDataStore = UserPreferencesDataStore(context)
    val audioPlayer = AudioPlayer(context, userPreferencesDataStore)

    val trackDao = database.trackDao()
    val playlistDao = database.playlistDao()
    val playHistoryDao = database.playHistoryDao()
    val trackNoteDao = database.trackNoteDao()

    val sonnetAiService: SonnetAiService by lazy { SonnetAiService() }

    val mediaStoreScanner = MediaStoreScanner(context)

    val trackRepository = TrackRepositoryImpl(trackDao, mediaStoreScanner)
    val playlistRepository = PlaylistRepositoryImpl(playlistDao)
    val playHistoryRepository = PlayHistoryRepositoryImpl(playHistoryDao)

    val getAllTracksUseCase = GetAllTracksUseCase(trackRepository)
    val getTrackByIdUseCase = com.example.domain.usecase.GetTrackByIdUseCase(trackRepository)
    val getMostPlayedTracksUseCase = com.example.domain.usecase.GetMostPlayedTracksUseCase(trackRepository)
    val getLeastPlayedTracksUseCase = com.example.domain.usecase.GetLeastPlayedTracksUseCase(trackRepository)
    val getRecentTracksUseCase = com.example.domain.usecase.GetRecentTracksUseCase(trackRepository)
    val getPlaylistsUseCase = GetPlaylistsUseCase(playlistRepository)
    val getTracksForPlaylistUseCase = com.example.domain.usecase.GetTracksForPlaylistUseCase(playlistRepository)
    val createPlaylistUseCase = com.example.domain.usecase.CreatePlaylistUseCase(playlistRepository)
    val updatePlaylistUseCase = com.example.domain.usecase.UpdatePlaylistUseCase(playlistRepository)
    val deletePlaylistUseCase = com.example.domain.usecase.DeletePlaylistUseCase(playlistRepository)
    val addToPlaylistUseCase = AddToPlaylistUseCase(playlistRepository)
    val removeFromPlaylistUseCase = com.example.domain.usecase.RemoveFromPlaylistUseCase(playlistRepository)
    val getPlayHistoryUseCase = GetPlayHistoryUseCase(playHistoryRepository)
    val recordPlayUseCase = com.example.domain.usecase.RecordPlayUseCase(playHistoryRepository)

    init {
        audioPlayer.onTrackPlayed = { trackId ->
            appScope.launch {
                recordPlayUseCase(trackId)
            }
        }
        audioPlayer.onListeningSessionFinished = { trackId, listenedMs, completed ->
            appScope.launch {
                playHistoryDao.updateLatestSessionDuration(
                    trackId = trackId,
                    listenedMs = listenedMs,
                    completed = completed
                )
            }
        }
        appScope.launch {
            try {
                val savedTrackId = userPreferencesDataStore.lastPlayedTrackId.first()
                if (!savedTrackId.isNullOrBlank()) {
                    val tracks = trackRepository.getAllTracks().first { it.isNotEmpty() }
                    withContext(Dispatchers.Main.immediate) {
                        audioPlayer.restoreLastPlayedTrack(tracks, savedTrackId)
                    }
                }
            } catch (_: Exception) {
                // Ignore if cancelled or unavailable
            }
        }
    }
}
