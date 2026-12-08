package com.example.presentation.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Track
import com.example.presentation.theme.ArtworkTintExtractor
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.rememberArtworkCardColor
import com.example.presentation.theme.sonnetPressScale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
internal data class CuratorTemplate(
    val id: String,
    val title: String,
    val fallbackSubtitle: String,
    val prompt: String,
    val featuredTrack: Track?,
    val fallbackColor: Color
)

/**
 * Builds 6 personalized, deterministic playlist curation templates anchored by distinct real
 * tracks/albums from the user's local library so each portrait card displays unique album art,
 * a unique song-generated audio barcode, and a distinct Encore-tuned matte OKLCH card color.
 */
internal fun buildPersonalizedTemplates(libraryTracks: List<Track>): List<CuratorTemplate> {
    val palette = ArtworkTintExtractor.CuratedMatteCardPalette

    // Prefer tracks with distinct album artwork first so every carousel card looks distinct
    val withDistinctArt = libraryTracks
        .filter { !it.albumArtUri.isNullOrBlank() }
        .distinctBy { it.albumArtUri }
    val pool = if (withDistinctArt.isNotEmpty()) withDistinctArt else libraryTracks

    val topArtistEntry = libraryTracks
        .filter {
            it.artist.isNotBlank() &&
                !it.artist.equals("<unknown>", ignoreCase = true) &&
                !it.artist.equals("Unknown Artist", ignoreCase = true)
        }
        .groupBy { it.artist.trim() }
        .maxByOrNull { it.value.size }

    val usedUris = mutableSetOf<String>()
    fun pickTrack(preferred: Track? = null, slotIndex: Int): Track? {
        if (preferred != null) {
            preferred.albumArtUri?.takeIf(String::isNotBlank)?.let(usedUris::add)
            return preferred
        }
        if (pool.isEmpty()) return null
        val fresh = pool.firstOrNull { track ->
            val uri = track.albumArtUri
            uri.isNullOrBlank() || uri !in usedUris
        }
        val chosen = fresh ?: pool[slotIndex % pool.size]
        chosen.albumArtUri?.takeIf(String::isNotBlank)?.let(usedUris::add)
        return chosen
    }

    val lateNightTrack = pickTrack(slotIndex = 0)

    val artistSlot = if (topArtistEntry != null && topArtistEntry.value.size >= 2) {
        val artistName = topArtistEntry.key
        val artistPreferred = topArtistEntry.value
            .firstOrNull { !it.albumArtUri.isNullOrBlank() && it.albumArtUri !in usedUris }
            ?: topArtistEntry.value.firstOrNull { !it.albumArtUri.isNullOrBlank() }
            ?: topArtistEntry.value.firstOrNull()
        CuratorTemplate(
            id = "artist_blend",
            title = "$artistName & Similar",
            fallbackSubtitle = "Personalized artist blend",
            prompt = "Build a cohesive mix centered around $artistName with complementary tracks from similar artists in my library.",
            featuredTrack = pickTrack(preferred = artistPreferred, slotIndex = 1),
            fallbackColor = palette[1 % palette.size]
        )
    } else {
        CuratorTemplate(
            id = "golden_hour",
            title = "Golden Hour Walk",
            fallbackSubtitle = "Warm sunset grooves",
            prompt = "Warm, feel-good songs with laid-back grooves for a golden hour sunset walk.",
            featuredTrack = pickTrack(slotIndex = 1),
            fallbackColor = palette[1 % palette.size]
        )
    }

    return listOf(
        CuratorTemplate(
            id = "late_night",
            title = "Late Night Drive",
            fallbackSubtitle = "Nocturnal & atmospheric",
            prompt = "Moody, atmospheric tracks with smooth low-end and nocturnal energy for a late night drive.",
            featuredTrack = lateNightTrack,
            fallbackColor = palette[0 % palette.size]
        ),
        artistSlot,
        CuratorTemplate(
            id = "deep_focus",
            title = "Deep Work Flow",
            fallbackSubtitle = "Steady focus rhythm",
            prompt = "Steady, unobtrusive tracks with clean textures and consistent tempo for deep focus coding or studying.",
            featuredTrack = pickTrack(slotIndex = 2),
            fallbackColor = palette[2 % palette.size]
        ),
        CuratorTemplate(
            id = "high_energy",
            title = "High-Tempo Warmup",
            fallbackSubtitle = "Driving beats & momentum",
            prompt = "High-energy, punchy tracks that build momentum quickly for a workout or morning boost.",
            featuredTrack = pickTrack(slotIndex = 3),
            fallbackColor = palette[3 % palette.size]
        ),
        CuratorTemplate(
            id = "rainy_sunday",
            title = "Rainy Sunday",
            fallbackSubtitle = "Soft & unhurried",
            prompt = "Soft, comforting, unhurried songs perfect for a quiet rainy Sunday with coffee.",
            featuredTrack = pickTrack(slotIndex = 4),
            fallbackColor = palette[4 % palette.size]
        ),
        CuratorTemplate(
            id = "hidden_gems",
            title = "Forgotten Gems",
            fallbackSubtitle = "Overlooked deep cuts",
            prompt = "Surprise me with overlooked deep cuts and underrated tracks from my library that flow nicely together.",
            featuredTrack = pickTrack(slotIndex = 5),
            fallbackColor = palette[5 % palette.size]
        )
    )
}

private val PortraitCardShape = RoundedCornerShape(12.dp)
private val PortraitArtShape = RoundedCornerShape(6.dp)
private val CardPrimaryInk = Color(0xFFFFFFFF)
private val CardSecondaryInk = Color(0xCCFFFFFF) // 80% white

/**
 * Large portrait player-style template card with a single solid flat matte OKLCH color extracted
 * from its featured song's album art (zero gradients), 1:1 framed artwork, a deterministic
 * song-generated vertical-bar barcode strip, and player-style title/album hierarchy.
 */
@Composable
internal fun CuratorPortraitCard(
    template: CuratorTemplate,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val interaction = remember { MutableInteractionSource() }

    val cardColor by rememberArtworkCardColor(
        artworkUri = template.featuredTrack?.albumArtUri,
        fallback = template.fallbackColor,
        animationDurationMs = if (reducedMotion) 0 else 360
    )

    val borderColor by animateColorAsState(
        targetValue = if (selected) Color.White else Color.Transparent,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "portrait_card_border"
    )

    val barcodeSeed = remember(template.id, template.featuredTrack) {
        buildBarcodeSeed(template.id, template.featuredTrack)
    }

    val subtitleText = remember(template.featuredTrack, template.fallbackSubtitle) {
        val track = template.featuredTrack
        val cleanAlbum = track?.album?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("<unknown>", ignoreCase = true) && !it.equals("Unknown Album", ignoreCase = true)
        }
        val cleanArtist = track?.artist?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("<unknown>", ignoreCase = true) && !it.equals("Unknown Artist", ignoreCase = true)
        }
        when {
            cleanAlbum != null && cleanArtist != null -> "$cleanAlbum · $cleanArtist"
            cleanAlbum != null -> cleanAlbum
            cleanArtist != null -> cleanArtist
            else -> template.fallbackSubtitle
        }
    }

    Surface(
        shape = PortraitCardShape,
        color = cardColor,
        border = if (selected) BorderStroke(2.dp, borderColor) else null,
        modifier = modifier
            .width(256.dp)
            .height(384.dp)
            .sonnetPressScale(interaction, scaleDown = 0.97f, enabled = enabled)
            .clip(PortraitCardShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .testTag("ai_template_card_${template.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Subtle miniature player drag handle mirroring NowPlayingScreen
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.26f))
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 1:1 Framed real library album art
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(PortraitArtShape)
                    .background(Color.Black.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                val uri = template.featuredTrack?.albumArtUri
                if (!uri.isNullOrBlank()) {
                    AlbumArt(
                        uri = uri,
                        maxSizePx = 512,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = SonnetIcons.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.42f),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(15.dp))

            // Deterministic song-generated vertical-bar music barcode (Spotify Code aesthetic)
            SongBarcodeStrip(
                seed = barcodeSeed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            )

            Spacer(modifier = Modifier.weight(1f))

            // Player-style title & album subtitle slot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = template.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = CardPrimaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = CardSecondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = SonnetIcons.Check,
                            contentDescription = null,
                            tint = cardColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Leading 4-point Gemini glyph paired with a 25-bar vertical capsule barcode uniquely derived
 * from the featured song's identity (discrete quantized domino heights + short guard bars).
 */
@Composable
private fun SongBarcodeStrip(
    seed: Long,
    modifier: Modifier = Modifier,
    barCount: Int = 25
) {
    val heights = remember(seed, barCount) {
        generateQuantizedBarcodeHeights(seed, barCount)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = SonnetIcons.Gemini,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.90f),
            modifier = Modifier.size(15.dp)
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(26.dp)
        ) {
            if (barCount <= 0 || size.width <= 0f || size.height <= 0f) return@Canvas
            val step = size.width / barCount
            val barWidth = (step * 0.56f).coerceIn(2.dp.toPx(), 3.8.dp.toPx())
            val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
            val centerY = size.height / 2f
            val barColor = Color.White.copy(alpha = 0.90f)

            for (i in 0 until barCount) {
                val barHeight = (size.height * heights[i]).coerceAtLeast(barWidth)
                val x = i * step + (step - barWidth) / 2f
                val top = centerY - barHeight / 2f
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = corner
                )
            }
        }
    }
}

private fun buildBarcodeSeed(templateId: String, track: Track?): Long {
    var h = -3750763034362895579L // FNV-1a 64-bit offset basis
    fun mixString(s: String) {
        for (ch in s) {
            h = (h xor ch.code.toLong()) * 1099511628211L
        }
    }
    if (track != null) {
        h = (h xor track.id) * 1099511628211L
        h = (h xor track.durationMs) * 1099511628211L
        mixString(track.title)
        mixString(track.artist)
        mixString(track.album)
    } else {
        mixString(templateId)
    }
    return h
}

private fun generateQuantizedBarcodeHeights(seed: Long, count: Int): FloatArray {
    var state = seed
    fun nextUnit(): Float {
        // SplitMix64 mixing step for crisp, non-repeating bar distribution
        state += -7046029254386353131L
        var z = state
        z = (z xor (z ushr 30)) * -4658895280553007687L
        z = (z xor (z ushr 27)) * -7723592293110705685L
        z = z xor (z ushr 31)
        return ((z ushr 40).toInt() and 0xFFFFFF) / 16777215f
    }

    // 7 discrete levels mirror real scannable music barcode aesthetics
    val levels = floatArrayOf(0.18f, 0.30f, 0.44f, 0.58f, 0.72f, 0.86f, 1.0f)
    return FloatArray(count) { i ->
        when {
            i == 0 || i == count - 1 -> levels[0] // Short anchor guard bars
            i == 1 || i == count - 2 -> levels[1 + (nextUnit() * 2f).roundToInt().coerceIn(0, 2)]
            else -> {
                val t = i.toFloat() / (count - 1).toFloat()
                // Gentle symmetrical musical envelope (peaks slightly fuller in the interior)
                val envelope = 0.55f + 0.45f * sin(t * PI).toFloat()
                val raw = (nextUnit() * 0.78f + 0.22f) * envelope
                val bucket = (raw * (levels.lastIndex)).roundToInt().coerceIn(0, levels.lastIndex)
                levels[bucket]
            }
        }
    }
}
