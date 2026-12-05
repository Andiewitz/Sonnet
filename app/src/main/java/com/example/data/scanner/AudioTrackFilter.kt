package com.example.data.scanner

data class ScannedAudioCandidate(
    val title: String,
    val displayName: String,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
    val sizeBytes: Long,
    val relativePath: String?,
    val absolutePath: String?,
    val isMusic: Boolean = true,
    val isRingtone: Boolean = false,
    val isNotification: Boolean = false,
    val isAlarm: Boolean = false,
    val isPodcast: Boolean = false,
    val isRecording: Boolean = false
)

/**
 * Multi-signal filter that keeps non-music / generic MP3 clutter (voice notes, chat audio,
 * call recordings, ringtones, alarms, notifications, short sound effects, and low-bitrate
 * untagged clips) out of Sonnet's library while preserving real tagged and untagged songs.
 */
object AudioTrackFilter {

    const val MIN_DURATION_MS = 30_000L
    const val MIN_SIZE_BYTES = 500L * 1024L // 500 KB
    const val MIN_UNTAGGED_BITRATE_KBPS = 96.0

    private val excludedPathTokens = listOf(
        "/whatsapp/",
        "/telegram/",
        "/recordings/",
        "/recording/",
        "/call/",
        "/calls/",
        "/callrecordings/",
        "/call recording/",
        "/voice recorder/",
        "/voicerecorder/",
        "/voicenotes/",
        "/voice notes/",
        "/soundrecorder/",
        "/sound_recorder/",
        "/miui/sound_recorder/",
        "/notifications/",
        "/ringtones/",
        "/alarms/",
        "/podcasts/",
        "/audiobooks/",
        "/android/data/",
        "/android/obb/",
        "/android/media/",
        "/viber/",
        "/signal/",
        "/discord/",
        "/slack/",
        "/snapchat/",
        "/tiktok/",
        "/ui/"
    )

    private val genericAlbumNames = setOf(
        "",
        "<unknown>",
        "unknown",
        "unknown album",
        "download",
        "downloads",
        "music",
        "audio",
        "recordings",
        "whatsapp audio",
        "telegram audio",
        "voice recorder",
        "sounds",
        "bluetooth",
        "documents"
    )

    private val genericArtistNames = setOf(
        "",
        "<unknown>",
        "unknown",
        "unknown artist",
        "various",
        "none"
    )

    private val recorderFilenameRegex = Regex(
        pattern = "^(aud|ptt|img|vid)[-_]\\d{4,}.*|^(recording|record|voice|voicenote|voice_note|call|memo|audio|sound|clip)[-_\\s]*\\d+.*|^\\d{8}[-_]?\\d{4,6}.*|^\\d{10,}$",
        option = RegexOption.IGNORE_CASE
    )

    fun isLikelyMusicTrack(candidate: ScannedAudioCandidate): Boolean {
        // 1. Strict Android MediaStore category flags
        if (!candidate.isMusic ||
            candidate.isRingtone ||
            candidate.isNotification ||
            candidate.isAlarm ||
            candidate.isPodcast ||
            candidate.isRecording
        ) {
            return false
        }

        // 2. Duration & file size floors (ignore size if MediaStore reports 0/unavailable)
        if (candidate.durationMs < MIN_DURATION_MS) return false
        if (candidate.sizeBytes in 1 until MIN_SIZE_BYTES) return false

        // 3. Automatic junk folder exclusion
        if (isInExcludedFolder(candidate.relativePath) || isInExcludedFolder(candidate.absolutePath)) {
            return false
        }

        // 4. Recorder / auto-generated filename check (strip extension first)
        val rawName = candidate.displayName.ifBlank { candidate.title }
        val baseName = rawName.substringBeforeLast('.').trim()
        if (baseName.isNotEmpty() && recorderFilenameRegex.matches(baseName)) {
            return false
        }

        // 5. Metadata + estimated bitrate heuristic for generic untagged files
        val normalizedArtist = candidate.artist?.trim()?.lowercase().orEmpty()
        val normalizedAlbum = candidate.album?.trim()?.lowercase().orEmpty()
        val hasGenericArtist = normalizedArtist in genericArtistNames
        val hasGenericAlbum = normalizedAlbum in genericAlbumNames

        if (hasGenericArtist && hasGenericAlbum && candidate.sizeBytes > 0L && candidate.durationMs > 0L) {
            val estimatedKbps = (candidate.sizeBytes * 8.0) / candidate.durationMs
            if (estimatedKbps < MIN_UNTAGGED_BITRATE_KBPS) {
                return false
            }
        }

        return true
    }

    internal fun isInExcludedFolder(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val normalized = "/" + path.replace('\\', '/').trim('/').lowercase() + "/"
        return excludedPathTokens.any { token -> normalized.contains(token) }
    }
}
