package com.example.presentation.screen.insights

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.R
import com.example.SonnetApplication
import com.example.domain.analytics.ListeningInsightsAggregator
import com.example.domain.model.Track
import com.example.presentation.component.AlbumArt
import com.example.presentation.component.TrackNotesAndLinerSheet
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius4
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetHapticType
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2
import com.example.presentation.theme.Surface3
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.sonnetClickable
import com.example.presentation.theme.sonnetPressScale
import java.text.DateFormat
import java.util.Date

@Composable
fun InsightsScreen(navController: NavController) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as SonnetApplication).container
    val haptics = LocalSonnetHaptics.current

    val allHistory by remember {
        appContainer.playHistoryDao.getAllHistory()
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val allTracks by remember {
        appContainer.getAllTracksUseCase()
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val journalEntries by remember {
        appContainer.trackNoteDao.observeAllJournalEntries()
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val insights = remember(allHistory, allTracks) {
        ListeningInsightsAggregator.compute(allHistory, allTracks)
    }
    val trackById = remember(allTracks) { allTracks.associateBy { it.id } }

    var editingNoteTrack by remember { mutableStateOf<Track?>(null) }

    Scaffold(
        containerColor = BgPrimary,
        contentWindowInsets = WindowInsets(0.dp)
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 140.dp)
            ) {
                // Header with Apple-style circular Back button
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        val backInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                navController.popBackStack()
                            },
                            interactionSource = backInteraction,
                            modifier = Modifier
                                .size(48.dp)
                                .sonnetPressScale(backInteraction, scaleDown = 0.88f)
                                .testTag("insights_back_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Surface2),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = SonnetIcons.ChevronLeft,
                                    contentDescription = "Back",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.insights_title),
                            style = MaterialTheme.typography.displayMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.insights_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // KPI Summary Grid (2x2 tabular DM Mono cards)
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InsightStatCard(
                                label = stringResource(R.string.insights_stat_time),
                                value = formatListeningDuration(insights.totalListenedMs),
                                modifier = Modifier.weight(1f)
                            )
                            InsightStatCard(
                                label = stringResource(R.string.insights_stat_plays),
                                value = insights.totalPlays.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InsightStatCard(
                                label = stringResource(R.string.insights_stat_streak),
                                value = if (insights.currentDayStreak == 1) "1 day" else "${insights.currentDayStreak} days",
                                accent = insights.currentDayStreak > 0,
                                modifier = Modifier.weight(1f)
                            )
                            InsightStatCard(
                                label = stringResource(R.string.insights_stat_unique),
                                value = insights.uniqueTracksPlayed.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 24-Hour Listening Activity Bar Chart
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    SectionHeading(stringResource(R.string.insights_hourly_title))
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = Surface1,
                        shape = RoundedCornerShape(Radius4),
                        border = BorderStroke(1.dp, SeparatorColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            val maxCount = (insights.hourlyDistribution.maxOrNull() ?: 0).coerceAtLeast(1)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                            ) {
                                val count = 24
                                val gap = 4.dp.toPx()
                                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                                val corner = CornerRadius(barW / 2f, barW / 2f)

                                for (h in 0 until count) {
                                    val value = insights.hourlyDistribution.getOrElse(h) { 0 }
                                    val frac = (value.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                                    val barH = if (value == 0) 4.dp.toPx() else (frac * size.height).coerceAtLeast(8.dp.toPx())
                                    drawRoundRect(
                                        color = if (value > 0) TintBlue.copy(alpha = 0.45f + frac * 0.55f) else Surface3,
                                        topLeft = Offset(h * (barW + gap), size.height - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = corner
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf("12a", "6a", "12p", "6p", "11p").forEach { label ->
                                    Text(
                                        text = label,
                                        style = MonoTextStyle.copy(fontSize = 11.sp),
                                        color = TextTertiary
                                    )
                                }
                            }
                        }
                    }
                }

                // Top Artists
                if (insights.topArtists.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeading(stringResource(R.string.insights_top_artists))
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = Surface1,
                            shape = RoundedCornerShape(Radius4),
                            border = BorderStroke(1.dp, SeparatorColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                insights.topArtists.forEachIndexed { idx, stat ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sonnetClickable(scaleDown = 0.985f, hapticType = SonnetHapticType.TAP) {
                                                navController.navigate("artist/${Uri.encode(stat.artist)}")
                                            }
                                            .padding(horizontal = 16.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MonoTextStyle,
                                            color = if (idx == 0) TintBlue else TextTertiary,
                                            modifier = Modifier.width(22.dp)
                                        )
                                        AlbumArt(
                                            uri = stat.artworkUri,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = stat.artist,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (stat.playCount == 1) "1 play" else "${stat.playCount} plays",
                                            style = MonoTextStyle,
                                            color = TextSecondary
                                        )
                                    }
                                    if (idx < insights.topArtists.lastIndex) {
                                        HorizontalDivider(
                                            color = SeparatorColor,
                                            modifier = Modifier.padding(start = 52.dp, end = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Top Tracks (tappable to play)
                if (insights.topTracks.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeading(stringResource(R.string.insights_top_tracks))
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = Surface1,
                            shape = RoundedCornerShape(Radius4),
                            border = BorderStroke(1.dp, SeparatorColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val tracksQueue = insights.topTracks.map { it.track }
                                insights.topTracks.forEachIndexed { idx, stat ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sonnetClickable(scaleDown = 0.985f, hapticType = SonnetHapticType.TAP) {
                                                appContainer.audioPlayer.setPlaylist(tracksQueue, idx)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MonoTextStyle,
                                            color = if (idx == 0) TintBlue else TextTertiary,
                                            modifier = Modifier.width(22.dp)
                                        )
                                        AlbumArt(
                                            uri = stat.track.albumArtUri,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(Radius2))
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stat.track.title,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = stat.track.artist,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${stat.playCount}×",
                                            style = MonoTextStyle,
                                            color = TextSecondary
                                        )
                                    }
                                    if (idx < insights.topTracks.lastIndex) {
                                        HorizontalDivider(
                                            color = SeparatorColor,
                                            modifier = Modifier.padding(start = 52.dp, end = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Personal Music Journal Entries
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    SectionHeading(stringResource(R.string.insights_journal_title))
                    Spacer(modifier = Modifier.height(8.dp))

                    val resolvedEntries = journalEntries.mapNotNull { entry ->
                        trackById[entry.trackId]?.let { it to entry }
                    }

                    if (resolvedEntries.isEmpty()) {
                        Surface(
                            color = Surface1,
                            shape = RoundedCornerShape(Radius4),
                            border = BorderStroke(1.dp, SeparatorColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = stringResource(R.string.insights_journal_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.insights_journal_empty_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        val dateFormatter = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            resolvedEntries.forEach { (track, entry) ->
                                Surface(
                                    color = Surface1,
                                    shape = RoundedCornerShape(Radius4),
                                    border = BorderStroke(1.dp, SeparatorColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sonnetClickable(scaleDown = 0.985f, hapticType = SonnetHapticType.TAP) {
                                            editingNoteTrack = track
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            AlbumArt(
                                                uri = track.albumArtUri,
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(Radius2))
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = track.artist,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (!entry.moodTag.isNullOrBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(PillShape)
                                                        .background(Surface2)
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = entry.moodTag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TintBlue
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = entry.note,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (entry.updatedAt > 0L) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = dateFormatter.format(Date(entry.updatedAt)),
                                                style = MonoTextStyle.copy(fontSize = 11.sp),
                                                color = TextTertiary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingNoteTrack?.let { track ->
        TrackNotesAndLinerSheet(
            track = track,
            initialTab = 1,
            onDismiss = { editingNoteTrack = null }
        )
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun InsightStatCard(
    label: String,
    value: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Surface1,
        shape = RoundedCornerShape(Radius4),
        border = BorderStroke(1.dp, SeparatorColor),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MonoTextStyle.copy(
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = if (accent) TintBlue else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatListeningDuration(ms: Long): String {
    if (ms <= 0L) return "0m"
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        totalMinutes > 0L -> "${totalMinutes}m"
        else -> "${(ms / 1000L).coerceAtLeast(1L)}s"
    }
}
