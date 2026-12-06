package com.example.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val artworkUris: List<String> = emptyList(),
    val description: String = "",
    val customCoverUri: String? = null
)
