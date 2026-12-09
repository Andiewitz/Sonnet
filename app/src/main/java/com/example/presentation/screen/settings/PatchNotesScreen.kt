package com.example.presentation.screen.settings

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.R
import com.example.presentation.theme.BgPrimary
import com.example.presentation.theme.appleTopRubberBandOverscroll
import com.example.presentation.theme.LiquidGlassIconButton
import com.example.presentation.theme.MonoTextStyle
import com.example.presentation.theme.SeparatorColor
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TextTertiary

const val ROUTE_PATCH_NOTES = "patch_notes"

@Composable
fun PatchNotesScreen(
    navController: NavController,
    releases: List<ReleaseNote> = ReleaseNotesCatalog.releases
) {
    PatchNotesContent(
        releases = releases,
        onBackClick = { navController.popBackStack() }
    )
}

@Composable
internal fun PatchNotesContent(
    releases: List<ReleaseNote>,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        containerColor = BgPrimary,
        contentWindowInsets = WindowInsets(0.dp),
        modifier = modifier
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
            ) {
                // Smooth charcoal Liquid Glass back button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 13.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("patch_notes_back_button")
                    ) {
                        Icon(
                            imageVector = SonnetIcons.ChevronLeft,
                            contentDescription = stringResource(R.string.patch_notes_back_cd),
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .appleTopRubberBandOverscroll()
                        .testTag("patch_notes_list"),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 12.dp,
                        bottom = 160.dp
                    )
                ) {
                    item(key = "patch_notes_header") {
                        Text(
                            text = stringResource(R.string.patch_notes_title),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    itemsIndexed(
                        items = releases,
                        key = { _, release -> release.version }
                    ) { index, release ->
                        ReleaseNoteEntry(release = release)
                        if (index < releases.lastIndex) {
                            HorizontalDivider(
                                color = SeparatorColor,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(vertical = 22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseNoteEntry(release: ReleaseNote) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("patch_notes_release_${release.version}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "v${release.version}",
                style = MonoTextStyle.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp
                ),
                color = TextPrimary
            )

            val meta = if (release.isCurrent) {
                stringResource(R.string.patch_notes_current_meta, release.date)
            } else {
                release.date
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            release.changes.forEach { line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(TextSecondary)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            lineHeight = 21.sp
                        ),
                        color = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
