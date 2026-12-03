package com.example.presentation.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

enum class SonnetHapticType {
    NONE,
    TAP,
    TICK,
    CONFIRM,
    TOGGLE_ON,
    TOGGLE_OFF,
    GESTURE_START,
    REJECT
}

@Immutable
interface SonnetHaptics {
    fun perform(type: SonnetHapticType)

    fun tap() = perform(SonnetHapticType.TAP)
    fun tick() = perform(SonnetHapticType.TICK)
    fun confirm() = perform(SonnetHapticType.CONFIRM)
    fun toggle(enabled: Boolean) = perform(
        if (enabled) SonnetHapticType.TOGGLE_ON else SonnetHapticType.TOGGLE_OFF
    )
    fun gestureStart() = perform(SonnetHapticType.GESTURE_START)
    fun reject() = perform(SonnetHapticType.REJECT)
}

object NoOpSonnetHaptics : SonnetHaptics {
    override fun perform(type: SonnetHapticType) = Unit
}

class AndroidViewSonnetHaptics(
    private val view: View
) : SonnetHaptics {
    override fun perform(type: SonnetHapticType) {
        if (type == SonnetHapticType.NONE) return
        val constant = when (type) {
            SonnetHapticType.NONE -> return
            SonnetHapticType.TAP -> HapticFeedbackConstants.KEYBOARD_TAP
            SonnetHapticType.TICK -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            }
            SonnetHapticType.CONFIRM -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.CONTEXT_CLICK
                }
            }
            SonnetHapticType.TOGGLE_ON -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.TOGGLE_ON
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            }
            SonnetHapticType.TOGGLE_OFF -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.TOGGLE_OFF
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            }
            SonnetHapticType.GESTURE_START -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.GESTURE_START
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            }
            SonnetHapticType.REJECT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
            }
        }
        view.performHapticFeedback(constant)
    }
}

val LocalSonnetHaptics = staticCompositionLocalOf<SonnetHaptics> { NoOpSonnetHaptics }

@Composable
fun rememberAndroidSonnetHaptics(): SonnetHaptics {
    val view = LocalView.current
    return remember(view) { AndroidViewSonnetHaptics(view) }
}
