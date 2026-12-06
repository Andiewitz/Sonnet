package com.example.presentation.component

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.example.presentation.theme.BgTertiary
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.TextTertiary

@Composable
fun AlbumArt(
    uri: String?,
    modifier: Modifier = Modifier,
    maxSizePx: Int = 384
) {
    if (uri.isNullOrBlank()) {
        Box(
            modifier = modifier.background(BgTertiary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = SonnetIcons.Album,
                contentDescription = null,
                tint = TextTertiary
            )
        }
        return
    }

    var loadFailed by remember(uri) { mutableStateOf(false) }

    if (loadFailed) {
        Box(
            modifier = modifier.background(BgTertiary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = SonnetIcons.Album,
                contentDescription = null,
                tint = TextTertiary
            )
        }
    } else {
        val context = LocalContext.current
        val imageRequest = remember(uri, maxSizePx) {
            ImageRequest.Builder(context)
                .data(uri)
                .size(maxSizePx)
                .bitmapConfig(Bitmap.Config.RGB_565)
                .allowHardware(true)
                .crossfade(false)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .precision(Precision.INEXACT)
                .scale(Scale.FILL)
                .build()
        }

        AsyncImage(
            model = imageRequest,
            contentDescription = "Album Art",
            onError = { loadFailed = true },
            modifier = modifier.background(BgTertiary),
            contentScale = ContentScale.Crop
        )
    }
}
