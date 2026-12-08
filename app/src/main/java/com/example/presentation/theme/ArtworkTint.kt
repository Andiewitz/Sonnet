package com.example.presentation.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Extracts an artwork-derived dark backdrop color per Section 3.6:
 * - Samples artwork around ~64x64
 * - Converts dominant color to OKLCH (L ~ 0.30, C <= 0.12)
 * - Falls back to Surface1 if extraction fails or artwork is near-grayscale (C < 0.02)
 * - Validates WCAG 2.x contrast (>= 7.0 for TextPrimary, >= 4.5 for TextSecondary)
 */
object ArtworkTintExtractor {

    private val cache = LruCache<String, Int>(64)
    private val cardColorCache = LruCache<String, Int>(64)

    /** Curated rich Encore-style fallback colors for monochrome or missing art. */
    val CuratedMatteCardPalette: List<Color> = listOf(
        Color(0xFF8E2420), // Rich crimson terracotta
        Color(0xFF0E5A6D), // Deep vibrant petrol
        Color(0xFF1F6B3B), // Punchy forest emerald
        Color(0xFF28428C), // Bold cobalt indigo
        Color(0xFF6E225B), // Deep magenta plum
        Color(0xFF333138)  // Crisp charcoal
    )

    fun peekCachedTint(artworkUri: String?): Color? {
        if (artworkUri.isNullOrBlank()) return null
        return cache.get(artworkUri)?.let { Color(it) }
    }

    fun peekCachedCardColor(artworkUri: String?): Color? {
        if (artworkUri.isNullOrBlank()) return null
        return cardColorCache.get(artworkUri)?.let { Color(it) }
    }

    suspend fun extractTint(context: Context, artworkUri: String?): Color {
        if (artworkUri.isNullOrBlank()) return Surface1
        cache.get(artworkUri)?.let { return Color(it) }

        val color = withContext(Dispatchers.IO) {
            val bitmap = decodeSmallBitmap(context, artworkUri) ?: return@withContext Surface1
            try {
                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                val rawRgb = palette.dominantSwatch?.rgb
                    ?: palette.vibrantSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
                    ?: return@withContext Surface1

                val tuned = tuneOklchAndValidateContrast(rawRgb)
                cache.put(artworkUri, tuned.toArgb())
                tuned
            } catch (_: Exception) {
                Surface1
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        }
        return color
    }

    /**
     * Extracts a flat, rich, matte card color inspired by Spotify's Encore color system:
     * - Scores all Palette swatches by vibrancy (chroma^1.4 * sqrt(populationRatio)) instead of
     *   naive dominant color, pruning near-black/near-white/muddy-gray extremes.
     * - Clamps the winning hue into a uniform OKLCH matte editorial band (L ~ 0.28..0.38,
     *   C ~ 0.09..0.16) so side-by-side cards feel cohesive with crisp white text contrast.
     * - Falls back to [fallback] when artwork is missing or purely monochrome.
     */
    suspend fun extractCardColor(
        context: Context,
        artworkUri: String?,
        fallback: Color = CuratedMatteCardPalette.first()
    ): Color {
        if (artworkUri.isNullOrBlank()) return fallback
        cardColorCache.get(artworkUri)?.let { return Color(it) }

        val color = withContext(Dispatchers.IO) {
            val bitmap = decodeSmallBitmap(context, artworkUri) ?: return@withContext fallback
            try {
                val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                val swatches = palette.swatches
                if (swatches.isEmpty()) return@withContext fallback

                val totalPop = swatches.sumOf { it.population }.coerceAtLeast(1).toDouble()
                var bestRgb: Int? = null
                var bestScore = -1.0

                for (swatch in swatches) {
                    val rgb = swatch.rgb
                    val r = ((rgb shr 16) and 0xFF) / 255.0
                    val g = ((rgb shr 8) and 0xFF) / 255.0
                    val b = (rgb and 0xFF) / 255.0
                    val (okL, chroma, _) = srgbToOklch(r, g, b)

                    // Prune near-black, near-white, and dull neutral grays
                    if (okL < 0.10 || okL > 0.90 || chroma < 0.025) continue

                    val popRatio = (swatch.population / totalPop).coerceIn(0.001, 1.0)
                    val score = chroma.pow(1.85) * sqrt(popRatio)
                    if (score > bestScore) {
                        bestScore = score
                        bestRgb = rgb
                    }
                }

                val chosenRgb = bestRgb ?: return@withContext fallback
                val tuned = tuneMatteCardOklch(chosenRgb, fallback)
                cardColorCache.put(artworkUri, tuned.toArgb())
                tuned
            } catch (_: Exception) {
                fallback
            } finally {
                if (!bitmap.isRecycled) {
                    bitmap.recycle()
                }
            }
        }
        return color
    }

    private fun decodeSmallBitmap(context: Context, uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            val sampleSize = if (maxDim > 64) {
                var s = 1
                while (maxDim / (s * 2) >= 64) s *= 2
                s
            } else 1

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun tuneOklchAndValidateContrast(rgb: Int): Color {
        val r = ((rgb shr 16) and 0xFF) / 255.0
        val g = ((rgb shr 8) and 0xFF) / 255.0
        val b = (rgb and 0xFF) / 255.0

        val (_, cRaw, h) = srgbToOklch(r, g, b)
        if (cRaw < 0.02) {
            return Surface1
        }

        val cappedC = min(cRaw, 0.12)
        var targetL = 0.30

        while (targetL >= 0.16) {
            val candidate = oklchToSrgbColor(targetL, cappedC, h)
            val cWhite = contrastRatio(candidate, TextPrimary)
            val cSecondary = contrastRatio(candidate, TextSecondary)
            if (cWhite >= 7.0 && cSecondary >= 4.5) {
                return candidate
            }
            targetL -= 0.02
        }
        return oklchToSrgbColor(0.20, min(cappedC, 0.08), h)
    }

    internal fun tuneMatteCardOklch(rgb: Int, fallback: Color): Color {
        val r = ((rgb shr 16) and 0xFF) / 255.0
        val g = ((rgb shr 8) and 0xFF) / 255.0
        val b = (rgb and 0xFF) / 255.0

        val (_, cRaw, h) = srgbToOklch(r, g, b)
        if (cRaw < 0.025) return fallback

        // Boost chroma into a bold, saturated Spotify-Encore-style band
        val boostedC = (cRaw * 1.55).coerceIn(0.14, 0.24)
        var targetL = 0.46

        while (targetL >= 0.28) {
            val fitC = fitChromaToSrgbGamut(targetL, boostedC, h)
            val candidate = oklchToSrgbColor(targetL, fitC, h)
            if (contrastRatio(candidate, Color.White) >= 4.5) {
                return candidate
            }
            targetL -= 0.015
        }
        val safeC = fitChromaToSrgbGamut(0.32, boostedC, h)
        return oklchToSrgbColor(0.32, safeC, h)
    }

    /** Reduces chroma smoothly until (okL, c, hue) sits cleanly inside sRGB without hue clipping. */
    private fun fitChromaToSrgbGamut(okL: Double, desiredC: Double, hue: Double): Double {
        if (isInsideSrgbGamut(okL, desiredC, hue)) return desiredC
        var lo = 0.0
        var hi = desiredC
        repeat(10) {
            val mid = (lo + hi) * 0.5
            if (isInsideSrgbGamut(okL, mid, hue)) lo = mid else hi = mid
        }
        return lo
    }

    private fun isInsideSrgbGamut(okL: Double, chroma: Double, hue: Double): Boolean {
        val okA = chroma * cos(hue)
        val okB = chroma * sin(hue)
        val l = (okL + 0.3963377774 * okA + 0.2158037573 * okB).pow(3.0)
        val m = (okL - 0.1055613458 * okA - 0.0638541728 * okB).pow(3.0)
        val s = (okL - 0.0894841775 * okA - 1.2914855480 * okB).pow(3.0)
        val lr = +4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s
        val lg = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s
        val lb = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s
        return lr in 0.0..1.0 && lg in 0.0..1.0 && lb in 0.0..1.0
    }

    private fun srgbToLinear(c: Double): Double =
        if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun linearToSrgb(c: Double): Double {
        val clamped = c.coerceIn(0.0, 1.0)
        return if (clamped <= 0.0031308) 12.92 * clamped else 1.055 * clamped.pow(1.0 / 2.4) - 0.055
    }

    private fun srgbToOklch(r: Double, g: Double, b: Double): Triple<Double, Double, Double> {
        val lr = srgbToLinear(r)
        val lg = srgbToLinear(g)
        val lb = srgbToLinear(b)

        val l = cbrt(0.4122214708 * lr + 0.5363325363 * lg + 0.0514459929 * lb)
        val m = cbrt(0.2119034982 * lr + 0.6806995451 * lg + 0.1073969566 * lb)
        val s = cbrt(0.0883024619 * lr + 0.2817188376 * lg + 0.6299787005 * lb)

        val okL = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s
        val okA = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
        val okB = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s

        val chroma = sqrt(okA * okA + okB * okB)
        val hue = kotlin.math.atan2(okB, okA)
        return Triple(okL, chroma, hue)
    }

    private fun oklchToSrgbColor(okL: Double, chroma: Double, hue: Double): Color {
        val okA = chroma * cos(hue)
        val okB = chroma * sin(hue)

        val l = (okL + 0.3963377774 * okA + 0.2158037573 * okB).pow(3.0)
        val m = (okL - 0.1055613458 * okA - 0.0638541728 * okB).pow(3.0)
        val s = (okL - 0.0894841775 * okA - 1.2914855480 * okB).pow(3.0)

        val lr = +4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s
        val lg = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s
        val lb = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s

        return Color(
            red = linearToSrgb(lr).toFloat(),
            green = linearToSrgb(lg).toFloat(),
            blue = linearToSrgb(lb).toFloat(),
            alpha = 1f
        )
    }

    private fun relativeLuminance(color: Color): Double {
        val r = srgbToLinear(color.red.toDouble())
        val g = srgbToLinear(color.green.toDouble())
        val b = srgbToLinear(color.blue.toDouble())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    internal fun contrastRatio(bg: Color, fg: Color): Double {
        val l1 = relativeLuminance(bg)
        val l2 = relativeLuminance(fg)
        val bright = max(l1, l2)
        val dark = min(l1, l2)
        return (bright + 0.05) / (dark + 0.05)
    }
}

@Composable
fun rememberArtworkTint(
    artworkUri: String?,
    animationDurationMs: Int = 600,
    fallback: Color = Surface1
): State<Color> {
    val context = LocalContext.current
    val initialColor = remember(artworkUri, fallback) {
        ArtworkTintExtractor.peekCachedTint(artworkUri) ?: fallback
    }
    var targetColor by remember(artworkUri) { mutableStateOf(initialColor) }

    LaunchedEffect(artworkUri) {
        if (ArtworkTintExtractor.peekCachedTint(artworkUri) == null) {
            targetColor = ArtworkTintExtractor.extractTint(context, artworkUri)
        }
    }

    return animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = animationDurationMs),
        label = "artwork_tint_crossfade"
    )
}

@Composable
fun rememberArtworkCardColor(
    artworkUri: String?,
    fallback: Color,
    animationDurationMs: Int = 360
): State<Color> {
    val context = LocalContext.current
    val initialColor = remember(artworkUri, fallback) {
        ArtworkTintExtractor.peekCachedCardColor(artworkUri) ?: fallback
    }
    var targetColor by remember(artworkUri, fallback) { mutableStateOf(initialColor) }

    LaunchedEffect(artworkUri, fallback) {
        val cached = ArtworkTintExtractor.peekCachedCardColor(artworkUri)
        targetColor = cached ?: ArtworkTintExtractor.extractCardColor(context, artworkUri, fallback)
    }

    return animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = animationDurationMs),
        label = "artwork_card_color_crossfade"
    )
}
