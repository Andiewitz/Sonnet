package com.example.presentation.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.Radius1
import com.example.presentation.theme.Radius2
import com.example.presentation.theme.Radius3
import com.example.presentation.theme.Surface1
import com.example.presentation.theme.Surface2

val LocalShimmerAlpha = staticCompositionLocalOf<State<Float>?> { null }

@Composable
fun ProvideShimmer(
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    if (!enabled || reducedMotion) {
        content()
        return
    }
    val infiniteTransition = rememberInfiniteTransition(label = "sharedPulse")
    val animatedAlphaState = infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sharedPulseAlpha"
    )
    CompositionLocalProvider(LocalShimmerAlpha provides animatedAlphaState) {
        content()
    }
}

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radius3)
) {
    val reducedMotion = LocalMotionSettings.current.reducedMotion
    val providedAlphaState = LocalShimmerAlpha.current
    val fallbackAlphaState = if (providedAlphaState == null && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "pulse")
        infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.90f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
    } else {
        null
    }
    val activeAlphaState = providedAlphaState ?: fallbackAlphaState

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = activeAlphaState?.value ?: 0.65f
            }
            .clip(shape)
            .background(Surface2)
    )
}

@Composable
fun PlaylistCardSkeleton() {
    Column(
        modifier = Modifier.width(156.dp)
    ) {
        SkeletonBox(
            modifier = Modifier.size(156.dp),
            shape = RoundedCornerShape(Radius3)
        )
        Spacer(modifier = Modifier.height(8.dp))
        SkeletonBox(
            modifier = Modifier
                .width(104.dp)
                .height(14.dp),
            shape = RoundedCornerShape(Radius1)
        )
        Spacer(modifier = Modifier.height(4.dp))
        SkeletonBox(
            modifier = Modifier
                .width(64.dp)
                .height(12.dp),
            shape = RoundedCornerShape(Radius1)
        )
    }
}

@Composable
fun RecentTrackCardSkeleton(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(Radius3))
            .background(Surface1)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkeletonBox(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(Radius2)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxHeight()
                .weight(1f)
        ) {
            SkeletonBox(
                modifier = Modifier
                    .width(96.dp)
                    .height(14.dp),
                shape = RoundedCornerShape(Radius1)
            )
        }
    }
}

@Composable
fun RecommendedTrackCardSkeleton() {
    Column(
        modifier = Modifier.width(160.dp)
    ) {
        SkeletonBox(
            modifier = Modifier.size(160.dp),
            shape = RoundedCornerShape(Radius3)
        )
        Spacer(modifier = Modifier.height(8.dp))
        SkeletonBox(
            modifier = Modifier
                .width(120.dp)
                .height(16.dp),
            shape = RoundedCornerShape(Radius1)
        )
        Spacer(modifier = Modifier.height(4.dp))
        SkeletonBox(
            modifier = Modifier
                .width(80.dp)
                .height(12.dp),
            shape = RoundedCornerShape(Radius1)
        )
    }
}

@Composable
fun TrackItemSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkeletonBox(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(Radius2)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            SkeletonBox(
                modifier = Modifier
                    .width(140.dp)
                    .height(14.dp),
                shape = RoundedCornerShape(Radius1)
            )
            Spacer(modifier = Modifier.height(6.dp))
            SkeletonBox(
                modifier = Modifier
                    .width(90.dp)
                    .height(12.dp),
                shape = RoundedCornerShape(Radius1)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        SkeletonBox(
            modifier = Modifier
                .width(36.dp)
                .height(12.dp),
            shape = RoundedCornerShape(Radius1)
        )
    }
}
