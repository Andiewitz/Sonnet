package com.example.data.scanner

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import com.example.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreScanner(
    private val context: Context
) {
    /**
     * Scans device MediaStore audio using strict music flags and [AudioTrackFilter].
     * Returns null if the query fails so callers avoid pruning valid cached tracks on error.
     */
    suspend fun scanLocalAudioOrNull(): List<Track>? = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projectionList = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.IS_MUSIC,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_NOTIFICATION,
            MediaStore.Audio.Media.IS_ALARM,
            MediaStore.Audio.Media.IS_PODCAST
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            projectionList.add(MediaStore.Audio.Media.IS_RECORDING)
        }

        val selectionBuilder = StringBuilder()
            .append("${MediaStore.Audio.Media.IS_MUSIC} != 0")
            .append(" AND ${MediaStore.Audio.Media.IS_RINGTONE} = 0")
            .append(" AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0")
            .append(" AND ${MediaStore.Audio.Media.IS_ALARM} = 0")
            .append(" AND ${MediaStore.Audio.Media.IS_PODCAST} = 0")
            .append(" AND ${MediaStore.Audio.Media.DURATION} >= ${AudioTrackFilter.MIN_DURATION_MS}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            selectionBuilder.append(" AND ${MediaStore.Audio.Media.IS_RECORDING} = 0")
        }

        try {
            val cursor = context.contentResolver.query(
                collection,
                projectionList.toTypedArray(),
                selectionBuilder.toString(),
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            ) ?: return@withContext null

            cursor.use { c ->
                val idColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val displayNameColumn = c.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeColumn = c.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val dataColumn = c.getColumnIndex(MediaStore.Audio.Media.DATA)
                val isMusicColumn = c.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
                val isRingtoneColumn = c.getColumnIndex(MediaStore.Audio.Media.IS_RINGTONE)
                val isNotificationColumn = c.getColumnIndex(MediaStore.Audio.Media.IS_NOTIFICATION)
                val isAlarmColumn = c.getColumnIndex(MediaStore.Audio.Media.IS_ALARM)
                val isPodcastColumn = c.getColumnIndex(MediaStore.Audio.Media.IS_PODCAST)
                val relativePathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    c.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                val isRecordingColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    c.getColumnIndex(MediaStore.Audio.Media.IS_RECORDING)
                } else -1

                while (c.moveToNext()) {
                    val id = c.getLong(idColumn)
                    val rawTitle = c.getString(titleColumn)?.trim().orEmpty()
                    val displayName = if (displayNameColumn >= 0) c.getString(displayNameColumn).orEmpty() else ""
                    val rawArtist = c.getString(artistColumn)
                    val rawAlbum = c.getString(albumColumn)
                    val albumId = c.getLong(albumIdColumn)
                    val duration = c.getLong(durationColumn)
                    val sizeBytes = if (sizeColumn >= 0) c.getLong(sizeColumn) else 0L
                    val absolutePath = if (dataColumn >= 0) c.getString(dataColumn) else null
                    val relativePath = if (relativePathColumn >= 0) c.getString(relativePathColumn) else null

                    val candidate = ScannedAudioCandidate(
                        title = rawTitle,
                        displayName = displayName,
                        artist = rawArtist,
                        album = rawAlbum,
                        durationMs = duration,
                        sizeBytes = sizeBytes,
                        relativePath = relativePath,
                        absolutePath = absolutePath,
                        isMusic = if (isMusicColumn >= 0) c.getInt(isMusicColumn) != 0 else true,
                        isRingtone = isRingtoneColumn >= 0 && c.getInt(isRingtoneColumn) != 0,
                        isNotification = isNotificationColumn >= 0 && c.getInt(isNotificationColumn) != 0,
                        isAlarm = isAlarmColumn >= 0 && c.getInt(isAlarmColumn) != 0,
                        isPodcast = isPodcastColumn >= 0 && c.getInt(isPodcastColumn) != 0,
                        isRecording = isRecordingColumn >= 0 && c.getInt(isRecordingColumn) != 0
                    )

                    if (!AudioTrackFilter.isLikelyMusicTrack(candidate)) {
                        continue
                    }

                    val title = rawTitle.ifBlank {
                        displayName.substringBeforeLast('.').ifBlank { "Unknown Title" }
                    }
                    val artist = rawArtist?.trim()?.takeUnless {
                        it.isEmpty() || it.equals("<unknown>", ignoreCase = true)
                    } ?: "Unknown Artist"
                    val album = rawAlbum?.trim()?.takeUnless {
                        it.isEmpty() || it.equals("<unknown>", ignoreCase = true)
                    } ?: "Unknown Album"

                    val contentUri = ContentUris.withAppendedId(collection, id).toString()
                    val albumArtUri = if (albumId > 0) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId
                        ).toString()
                    } else null

                    tracks.add(
                        Track(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumArtUri = albumArtUri,
                            durationMs = duration,
                            uri = contentUri
                        )
                    )
                }
            }
            tracks
        } catch (e: Exception) {
            Log.e("MediaStoreScanner", "Error scanning media: ${e.message}")
            null
        }
    }

    suspend fun scanLocalAudio(): List<Track> = scanLocalAudioOrNull().orEmpty()
}
