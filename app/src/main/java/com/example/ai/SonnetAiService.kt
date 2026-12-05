package com.example.ai

import com.example.domain.model.Track
import com.example.player.EqualizerPreset
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

data class LinerNotesResult(
    val text: String,
    val suggestedPreset: EqualizerPreset?,
    val isComplete: Boolean
)

data class GeneratedMoodPlaylist(
    val title: String,
    val description: String,
    val trackIds: List<Long>
)

sealed interface AiUiState<out T> {
    data object Idle : AiUiState<Nothing>
    data object Loading : AiUiState<Nothing>
    data class Streaming<T>(val data: T) : AiUiState<T>
    data class Success<T>(val data: T) : AiUiState<T>
    data class Error(val message: String) : AiUiState<Nothing>
}

class SonnetAiService {

    companion object {
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val moshi: Moshi = Moshi.Builder().build()
        private val mapAdapter: JsonAdapter<Map<String, Any?>> = moshi.adapter(
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )

        private val selectablePresets: List<EqualizerPreset> = EqualizerPreset.entries.filter {
            it != EqualizerPreset.CUSTOM
        }

        /**
         * Parses structured playlist JSON returned by Schema.obj(...) and filters
         * trackIds strictly against the real on-device library catalog.
         */
        fun parseMoodPlaylistJson(
            rawJson: String,
            validTrackIds: Set<Long>
        ): GeneratedMoodPlaylist {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) {
                throw IllegalArgumentException("Empty AI response.")
            }
            val map = mapAdapter.fromJson(trimmed)
                ?: throw IllegalArgumentException("Could not parse playlist response.")

            val title = (map["title"] as? String)?.trim().orEmpty()
                .ifBlank { "Curated Mix" }
                .take(48)
            val description = (map["description"] as? String)?.trim().orEmpty()
                .ifBlank { "Curated from your local library." }
                .take(180)

            val rawIds = (map["trackIds"] as? List<*>) ?: emptyList<Any?>()
            val filteredIds = rawIds.mapNotNull { entry ->
                when (entry) {
                    is Number -> entry.toLong()
                    is String -> entry.trim().toLongOrNull()
                    else -> null
                }
            }.distinct().filter { it in validTrackIds }

            if (filteredIds.isEmpty()) {
                throw IllegalArgumentException("No matching tracks from your library were selected.")
            }

            return GeneratedMoodPlaylist(
                title = title,
                description = description,
                trackIds = filteredIds
            )
        }

        /**
         * Extracts an optional "EQ_PRESET: <NAME>" trailing marker from streamed liner notes
         * and returns cleaned editorial body text plus the resolved EqualizerPreset.
         */
        fun extractPresetFromLinerNotes(rawText: String): Pair<String, EqualizerPreset?> {
            val lines = rawText.lines()
            var detectedPreset: EqualizerPreset? = null
            val keptLines = mutableListOf<String>()

            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.startsWith("EQ_PRESET:", ignoreCase = true)) {
                    val token = trimmed.substringAfter(":").trim().uppercase()
                    detectedPreset = selectablePresets.firstOrNull { preset ->
                        preset.name.equals(token, ignoreCase = true) ||
                            preset.displayName.equals(token, ignoreCase = true)
                    }
                } else {
                    keptLines.add(line)
                }
            }
            return keptLines.joinToString("\n").trim() to detectedPreset
        }

        internal fun isTransientFailoverError(t: Throwable): Boolean {
            if (t is TimeoutCancellationException ||
                t is RequestTimeoutException ||
                t is QuotaExceededException
            ) {
                return true
            }
            if (t is ServerException) {
                val msg = t.message?.lowercase().orEmpty()
                if (msg.contains("app check") ||
                    msg.contains("400") ||
                    msg.contains("401") ||
                    msg.contains("403")
                ) {
                    return false
                }
                return msg.contains("429") ||
                    msg.contains("503") ||
                    msg.contains("504") ||
                    msg.contains("unavailable") ||
                    msg.contains("overloaded") ||
                    msg.contains("resource exhausted")
            }
            return false
        }

        internal fun toUserErrorMessage(t: Throwable): String {
            val msg = t.message?.lowercase().orEmpty()
            return when {
                t is TimeoutCancellationException || t is RequestTimeoutException ->
                    "The request timed out. Check your connection and try again."
                t is QuotaExceededException || msg.contains("429") ->
                    "AI service is temporarily busy. Please try again in a moment."
                msg.contains("app check") || msg.contains("403") ->
                    "App attestation failed. Please relaunch and try again."
                msg.contains("unable to resolve host") || msg.contains("network") ->
                    "No internet connection. Connect to use AI features."
                else -> t.message?.take(140)?.ifBlank { null }
                    ?: "Something went wrong while contacting the AI service."
            }
        }
    }

    private val primaryTextModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.65f
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackTextModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.65f
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val playlistSchema: Schema by lazy {
        Schema.obj(
            mapOf(
                "title" to Schema.string("Short evocative playlist title, 2 to 4 words."),
                "description" to Schema.string("One concise editorial sentence describing the vibe."),
                "trackIds" to Schema.array(
                    Schema.long("Exact numeric track ID from the provided catalog.")
                )
            )
        )
    }

    private val primaryPlaylistModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.5f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = playlistSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackPlaylistModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.5f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = playlistSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    /**
     * Streams concise editorial liner notes for [track] plus a recommended EQ preset.
     */
    fun generateLinerNotesStream(track: Track): Flow<LinerNotesResult> = flow {
        val allowedPresets = selectablePresets.joinToString(", ") { it.name }
        val durationSec = (track.durationMs / 1000L).coerceAtLeast(0L)
        val prompt = buildString {
            appendLine("Write concise, tasteful Apple Music-style album liner notes for this audio track.")
            appendLine("Title: ${track.title}")
            appendLine("Artist: ${track.artist}")
            appendLine("Album: ${track.album}")
            if (durationSec > 0) {
                appendLine("Duration: ${durationSec / 60}:${(durationSec % 60).toString().padStart(2, '0')}")
            }
            appendLine()
            appendLine("Guidelines:")
            appendLine("- 2 short paragraphs (90 to 130 words total). Plain prose only, no markdown, no bullet lists, no emojis.")
            appendLine("- Focus on sonic texture, arrangement mood, and listening context. If the track is unfamiliar or an original/local recording, describe the mood hinted by its title and instrumentation without fabricating specific chart facts or release years.")
            appendLine("- On the very last line, output exactly: EQ_PRESET: <ONE_OF: $allowedPresets>")
        }

        val collected = StringBuilder()
        var succeeded = false

        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryTextModel.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        collected.append(piece)
                        val (clean, preset) = extractPresetFromLinerNotes(collected.toString())
                        if (clean.isNotBlank()) {
                            emit(LinerNotesResult(clean, preset, isComplete = false))
                        }
                    }
                }
            }
            succeeded = true
        } catch (t: Throwable) {
            if (t is CancellationException && t !is TimeoutCancellationException) throw t
            if (!isTransientFailoverError(t)) {
                throw IllegalStateException(toUserErrorMessage(t), t)
            }
        }

        if (!succeeded) {
            collected.clear()
            try {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    fallbackTextModel.generateContentStream(prompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            collected.append(piece)
                            val (clean, preset) = extractPresetFromLinerNotes(collected.toString())
                            if (clean.isNotBlank()) {
                                emit(LinerNotesResult(clean, preset, isComplete = false))
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                if (t is CancellationException && t !is TimeoutCancellationException) throw t
                throw IllegalStateException(toUserErrorMessage(t), t)
            }
        }

        val (finalClean, finalPreset) = extractPresetFromLinerNotes(collected.toString())
        if (finalClean.isBlank()) {
            throw IllegalStateException("No liner notes were returned. Please try again.")
        }
        emit(LinerNotesResult(finalClean, finalPreset, isComplete = true))
    }

    /**
     * Generates a curated playlist matching [moodPrompt] using ONLY real track IDs from [catalog].
     */
    suspend fun generateMoodPlaylist(
        moodPrompt: String,
        catalog: List<Track>
    ): GeneratedMoodPlaylist {
        if (catalog.isEmpty()) {
            throw IllegalArgumentException("Your local library has no tracks to curate yet.")
        }

        val boundedCatalog = catalog.take(160)
        val validIds = boundedCatalog.map { it.id }.toSet()
        val targetMax = boundedCatalog.size.coerceAtMost(15)
        val targetMin = boundedCatalog.size.coerceAtMost(3)

        val catalogLines = boundedCatalog.joinToString("\n") { t ->
            "${t.id} | ${t.title} | ${t.artist} | ${t.album}"
        }

        val prompt = buildString {
            appendLine("You are a music curator building a playlist strictly from the user's local library.")
            appendLine("Requested mood/context: \"$moodPrompt\"")
            appendLine("Select between $targetMin and $targetMax tracks ordered for smooth listening flow.")
            appendLine("ONLY return numeric trackIds that appear verbatim in the catalog below. Never invent IDs.")
            appendLine()
            appendLine("Catalog (id | title | artist | album):")
            appendLine(catalogLines)
        }

        val rawJson = streamFullTextWithFailover(
            primary = primaryPlaylistModel,
            fallback = fallbackPlaylistModel,
            prompt = prompt
        )
        return parseMoodPlaylistJson(rawJson, validIds)
    }

    private suspend fun streamFullTextWithFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String {
        try {
            val sb = StringBuilder()
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primary.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
            }
            if (sb.isNotBlank()) return sb.toString()
        } catch (t: Throwable) {
            if (t is CancellationException && t !is TimeoutCancellationException) throw t
            if (!isTransientFailoverError(t)) {
                throw IllegalStateException(toUserErrorMessage(t), t)
            }
        }

        try {
            val sb = StringBuilder()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallback.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
            }
            return sb.toString()
        } catch (t: Throwable) {
            if (t is CancellationException && t !is TimeoutCancellationException) throw t
            throw IllegalStateException(toUserErrorMessage(t), t)
        }
    }
}
