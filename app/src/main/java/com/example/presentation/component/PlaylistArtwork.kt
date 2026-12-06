package com.example.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextTertiary

@Composable
fun PlaylistArtwork(
    artworkUris: List<String?>,
    modifier: Modifier = Modifier,
    isAllSongs: Boolean = false
) {
    val validUris = remember(artworkUris) { artworkUris.filter { !it.isNullOrBlank() } }
    val firstUri = validUris.firstOrNull()
    val matchedPreset = remember(firstUri) { PlaylistCoverPresets.fromUri(firstUri) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(Radius3))
            .background(Surface2),
        contentAlignment = Alignment.Center
    ) {
        if (matchedPreset != null) {
            PlaylistPresetArtwork(
                preset = matchedPreset,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isAllSongs && validUris.size < 4) {
            Icon(
                imageVector = SonnetIcons.MusicLibrary,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(28.dp)
            )
        } else if (validUris.size >= 4) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AlbumArt(uri = validUris[0], maxSizePx = 192, modifier = Modifier.weight(1f).fillMaxHeight())
                    AlbumArt(uri = validUris[1], maxSizePx = 192, modifier = Modifier.weight(1f).fillMaxHeight())
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AlbumArt(uri = validUris[2], maxSizePx = 192, modifier = Modifier.weight(1f).fillMaxHeight())
                    AlbumArt(uri = validUris[3], maxSizePx = 192, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }
        } else if (firstUri != null) {
            AlbumArt(
                uri = firstUri,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = SonnetIcons.MusicLibrary,
                contentDescription = null,
                tint = TextTertiary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
