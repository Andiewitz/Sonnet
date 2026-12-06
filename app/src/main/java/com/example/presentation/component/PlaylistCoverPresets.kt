package com.example.presentation.component

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val PRESET_URI_PREFIX = "sonnet://preset/"

@Immutable
data class PlaylistCoverPreset(
    val id: String,
    val label: String,
    val baseStart: Color,
    val baseMid: Color,
    val baseEnd: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val ambientGlow: Color
) {
    val uri: String get() = "$PRESET_URI_PREFIX$id"
}

object PlaylistCoverPresets {
    val all: List<PlaylistCoverPreset> = listOf(
        PlaylistCoverPreset(
            id = "cobalt_pulse",
            label = "Blue",
            baseStart = Color(0xFF091B3A),
            baseMid = Color(0xFF0A4DA8),
            baseEnd = Color(0xFF050E1E),
            orbPrimary = Color(0xFF38A1FF),
            orbSecondary = Color(0xFF1D4ED8),
            ambientGlow = Color(0xFF0A84FF)
        ),
        PlaylistCoverPreset(
            id = "velvet_dusk",
            label = "Dusk",
            baseStart = Color(0xFF1B1035),
            baseMid = Color(0xFF4C237A),
            baseEnd = Color(0xFF0E091A),
            orbPrimary = Color(0xFFA855F7),
            orbSecondary = Color(0xFF4F46E5),
            ambientGlow = Color(0xFF8B5CF6)
        ),
        PlaylistCoverPreset(
            id = "crimson_tape",
            label = "Rose",
            baseStart = Color(0xFF2D0A16),
            baseMid = Color(0xFF8C1D40),
            baseEnd = Color(0xFF16070C),
            orbPrimary = Color(0xFFFF5E7E),
            orbSecondary = Color(0xFFBE123C),
            ambientGlow = Color(0xFFE11D48)
        ),
        PlaylistCoverPreset(
            id = "emerald_mist",
            label = "Mint",
            baseStart = Color(0xFF07221B),
            baseMid = Color(0xFF0F6B54),
            baseEnd = Color(0xFF04130F),
            orbPrimary = Color(0xFF34D399),
            orbSecondary = Color(0xFF0D9488),
            ambientGlow = Color(0xFF10B981)
        ),
        PlaylistCoverPreset(
            id = "amber_vinyl",
            label = "Gold",
            baseStart = Color(0xFF261405),
            baseMid = Color(0xFF8C4A0E),
            baseEnd = Color(0xFF140B04),
            orbPrimary = Color(0xFFFBBF24),
            orbSecondary = Color(0xFFEA580C),
            ambientGlow = Color(0xFFF59E0B)
        ),
        PlaylistCoverPreset(
            id = "obsidian_chrome",
            label = "Slate",
            baseStart = Color(0xFF1A1C20),
            baseMid = Color(0xFF3B3F47),
            baseEnd = Color(0xFF0E1012),
            orbPrimary = Color(0xFFD1D5DB),
            orbSecondary = Color(0xFF6B7280),
            ambientGlow = Color(0xFF9CA3AF)
        ),
        PlaylistCoverPreset(
            id = "nordic_iris",
            label = "Iris",
            baseStart = Color(0xFF111C33),
            baseMid = Color(0xFF2F4E8A),
            baseEnd = Color(0xFF0A101E),
            orbPrimary = Color(0xFF93C5FD),
            orbSecondary = Color(0xFF6366F1),
            ambientGlow = Color(0xFF60A5FA)
        )
    )

    private val byId: Map<String, PlaylistCoverPreset> = all.associateBy { it.id }

    fun fromUri(uri: String?): PlaylistCoverPreset? {
        if (uri.isNullOrBlank() || !uri.startsWith(PRESET_URI_PREFIX)) return null
        return byId[uri.removePrefix(PRESET_URI_PREFIX)]
    }
}

/**
 * Renders a layered abstract mesh gradient cover with subtle editorial vinyl ring arcs.
 * Uses pure Compose Canvas brushes for instant, zero-bitmap rendering at any thumbnail or hero size.
 */
@Composable
fun PlaylistPresetArtwork(
    preset: PlaylistCoverPreset,
    modifier: Modifier = Modifier,
    showGrooves: Boolean = true
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension

        // Diagonal tonal base
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to preset.baseStart,
                    0.52f to preset.baseMid,
                    1.0f to preset.baseEnd
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Upper-left luminous mesh orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    preset.orbPrimary.copy(alpha = 0.58f),
                    preset.orbPrimary.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * 0.24f, h * 0.22f),
                radius = minDim * 0.78f
            ),
            radius = minDim * 0.78f,
            center = Offset(w * 0.24f, h * 0.22f)
        )

        // Lower-right depth orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    preset.orbSecondary.copy(alpha = 0.52f),
                    Color.Transparent
                ),
                center = Offset(w * 0.84f, h * 0.82f),
                radius = minDim * 0.72f
            ),
            radius = minDim * 0.72f,
            center = Offset(w * 0.84f, h * 0.82f)
        )

        // Subtle overhead specular sheen
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.14f),
                    0.38f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = 0.28f)
                )
            )
        )

        // Delicate concentric vinyl-inspired arcs for unmistakable editorial polish
        if (showGrooves && minDim >= 64f) {
            val strokePx = (minDim * 0.0055f).coerceIn(1f, 2.2f)
            val center = Offset(w * 0.5f, h * 0.5f)
            val ringAlpha = 0.11f
            drawCircle(
                color = Color.White.copy(alpha = ringAlpha),
                radius = minDim * 0.36f,
                center = center,
                style = Stroke(width = strokePx)
            )
            drawCircle(
                color = Color.White.copy(alpha = ringAlpha * 0.65f),
                radius = minDim * 0.25f,
                center = center,
                style = Stroke(width = strokePx)
            )
            drawCircle(
                color = Color.White.copy(alpha = ringAlpha * 0.9f),
                radius = minDim * 0.08f,
                center = center,
                style = Stroke(width = strokePx)
            )
        }
    }
}

/**
 * Copies a user-picked Photo Picker image into app-private storage, center-cropped to a
 * crisp 1:1 square (max 720px) JPEG so it persists across reboots without storage permissions.
 */
suspend fun persistPickedPlaylistCover(
    context: Context,
    sourceUri: Uri,
    maxSizePx: Int = 720
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) return@runCatching null

        var sampleSize = 1
        val minSrc = minOf(srcW, srcH)
        while (minSrc / (sampleSize * 2) >= maxSizePx) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@runCatching null

        val cropSize = minOf(decoded.width, decoded.height)
        val xOff = (decoded.width - cropSize) / 2
        val yOff = (decoded.height - cropSize) / 2
        val scale = if (cropSize > maxSizePx) maxSizePx.toFloat() / cropSize else 1f
        val matrix = Matrix().apply { postScale(scale, scale) }
        val squared = Bitmap.createBitmap(decoded, xOff, yOff, cropSize, cropSize, matrix, true)
        if (squared !== decoded) decoded.recycle()

        val coversDir = File(context.filesDir, "playlist_covers").apply { mkdirs() }
        val outFile = File(coversDir, "cover_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { out ->
            squared.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        squared.recycle()
        outFile.toUri().toString()
    }.getOrNull()
}

/**
 * Deletes an app-private playlist cover file created by [persistPickedPlaylistCover].
 * Safely ignores preset tokens (`sonnet://preset/...`) and external content URIs.
 */
suspend fun deleteInternalPlaylistCover(
    context: Context,
    coverUri: String?
) = withContext(Dispatchers.IO) {
    if (coverUri.isNullOrBlank() || !coverUri.startsWith("file://")) return@withContext
    runCatching {
        val coversRoot = File(context.filesDir, "playlist_covers").canonicalFile
        val target = Uri.parse(coverUri).path?.let { File(it).canonicalFile } ?: return@runCatching
        if (target.parentFile == coversRoot && target.exists()) {
            target.delete()
        }
    }
}
