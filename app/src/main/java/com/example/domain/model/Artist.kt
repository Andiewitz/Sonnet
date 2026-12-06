package com.example.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Artist(
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val artworkUri: String?,
    val tracks: List<Track>
)
