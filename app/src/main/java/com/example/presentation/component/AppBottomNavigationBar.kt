package com.example.presentation.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.presentation.theme.LiquidGlassSurface
import com.example.presentation.theme.LocalMotionSettings
import com.example.presentation.theme.LocalSonnetHaptics
import com.example.presentation.theme.PillShape
import com.example.presentation.theme.SonnetIcons
import com.example.presentation.theme.SonnetMotion
import com.example.presentation.theme.TextPrimary
import com.example.presentation.theme.TextSecondary
import com.example.presentation.theme.TintBlue
import com.example.presentation.theme.sonnetPressScale

/**
 * Floating Liquid Glass bottom navigation per Sections 5.4 & 10:
 * - Main 64dp glass capsule with a gliding highlight pill across Home, Library, and Settings
 * - Detached 64dp circular glass Search button on the trailing side
 * - Crisp press compression and tactile tap haptics on every tab
 */
@Composable
fun AppBottomNavigationBar(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val haptics = LocalSonnetHaptics.current
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    fun navigateToTab(route: String) {
        haptics.tap()
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val selectedTabIndex = when (currentRoute) {
        "home" -> 0
        "library" -> 1
        "settings" -> 2
        else -> -1
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .weight(1f)
                .height(64.dp),
            shape = PillShape,
            elevation = 12.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                val slotWidth = maxWidth / 3f
                val targetOffset = if (selectedTabIndex >= 0) slotWidth * selectedTabIndex else 0.dp
                val pillOffsetXState = animateDpAsState(
                    targetValue = targetOffset,
                    animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.flexSpring(),
                    label = "tab_pill_offset"
                )
                val pillAlphaState = animateFloatAsState(
                    targetValue = if (selectedTabIndex >= 0) 1f else 0f,
                    animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
                    label = "tab_pill_alpha"
                )
                val showPill by remember { derivedStateOf { pillAlphaState.value > 0.01f } }

                if (showPill) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(pillOffsetXState.value.roundToPx(), 0) }
                            .width(slotWidth)
                            .fillMaxHeight()
                            .graphicsLayer { alpha = pillAlphaState.value }
                            .clip(PillShape)
                            .background(Color.White.copy(alpha = 0.09f))
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    GlassNavItem(
                        selected = currentRoute == "home",
                        onClick = { navigateToTab("home") },
                        selectedIcon = SonnetIcons.HomeFilled,
                        unselectedIcon = SonnetIcons.HomeOutline,
                        label = "Home",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_home_tab")
                    )

                    GlassNavItem(
                        selected = currentRoute == "library",
                        onClick = { navigateToTab("library") },
                        selectedIcon = SonnetIcons.LibraryFilled,
                        unselectedIcon = SonnetIcons.LibraryOutline,
                        label = "Library",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_library_tab")
                    )

                    GlassNavItem(
                        selected = currentRoute == "settings",
                        onClick = { navigateToTab("settings") },
                        selectedIcon = SonnetIcons.SettingsFilled,
                        unselectedIcon = SonnetIcons.SettingsOutline,
                        label = "Settings",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_settings_tab")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        val isSearchSelected = currentRoute == "search"
        val searchInteractionSource = remember { MutableInteractionSource() }
        val searchIconColor by animateColorAsState(
            targetValue = if (isSearchSelected) TintBlue else TextPrimary,
            animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
            label = "search_btn_color"
        )
        val searchBgColor by animateColorAsState(
            targetValue = if (isSearchSelected) Color.White.copy(alpha = 0.11f) else Color.Transparent,
            animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
            label = "search_btn_bg"
        )
        val searchIconScaleState = animateFloatAsState(
            targetValue = if (!reducedMotion && isSearchSelected) 1.08f else 1f,
            animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.iconPopSpring(),
            label = "search_icon_scale"
        )

        LiquidGlassSurface(
            modifier = Modifier
                .size(64.dp)
                .sonnetPressScale(interactionSource = searchInteractionSource, scaleDown = 0.92f)
                .testTag("nav_search_button"),
            shape = CircleShape,
            elevation = 12.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(searchBgColor)
                    .clickable(
                        interactionSource = searchInteractionSource,
                        indication = ripple(bounded = true),
                        role = Role.Tab,
                        onClick = { navigateToTab("search") }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSearchSelected) SonnetIcons.SearchFilled else SonnetIcons.SearchOutline,
                    contentDescription = "Search",
                    tint = searchIconColor,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            val s = searchIconScaleState.value
                            scaleX = s
                            scaleY = s
                        }
                )
            }
        }
    }
}

@Composable
private fun GlassNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val reducedMotion = LocalMotionSettings.current.reducedMotion

    val contentColor by animateColorAsState(
        targetValue = if (selected) TintBlue else TextSecondary,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.stateTween(),
        label = "nav_content_color"
    )
    val iconScaleState = animateFloatAsState(
        targetValue = if (!reducedMotion && selected) 1.08f else 1f,
        animationSpec = if (reducedMotion) SonnetMotion.reducedFadeTween() else SonnetMotion.iconPopSpring(),
        label = "nav_icon_scale"
    )

    Column(
        modifier = modifier
            .fillMaxHeight()
            .sonnetPressScale(interactionSource = interactionSource, scaleDown = 0.94f)
            .clip(PillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Tab,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    val s = iconScaleState.value
                    scaleX = s
                    scaleY = s
                }
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
