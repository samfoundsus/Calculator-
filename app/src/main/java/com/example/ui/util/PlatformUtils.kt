package com.example.ui.util

import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

enum class CalculatorHapticType {
    KEY_PRESS,
    EQUALS,
    CLEAR,
    ERROR,
    LONG_PRESS
}

object PlatformCompat {
    fun isDynamicColorSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun areSystemAnimationsEnabled(context: Context): Boolean {
        return try {
            val animatorScale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            animatorScale > 0f
        } catch (_: Throwable) {
            true
        }
    }

    fun performHaptic(view: View, enabled: Boolean, type: CalculatorHapticType) {
        if (!enabled) return
        val constant = when (type) {
            CalculatorHapticType.KEY_PRESS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    HapticFeedbackConstants.KEYBOARD_PRESS
                } else {
                    HapticFeedbackConstants.KEYBOARD_TAP
                }
            }
            CalculatorHapticType.EQUALS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                }
            }
            CalculatorHapticType.CLEAR -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    HapticFeedbackConstants.TEXT_HANDLE_MOVE
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                }
            }
            CalculatorHapticType.ERROR -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
            }
            CalculatorHapticType.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
        }
        try {
            view.performHapticFeedback(constant)
        } catch (_: Throwable) {
            // Gracefully degrade on devices without vibrator or restricted haptic constants
        }
    }
}

@Composable
fun rememberSystemAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember(context) {
        mutableStateOf(PlatformCompat.areSystemAnimationsEnabled(context))
    }

    DisposableEffect(context) {
        val resolver = context.contentResolver
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = PlatformCompat.areSystemAnimationsEnabled(context)
            }
        }
        try {
            resolver.registerContentObserver(uri, false, observer)
        } catch (_: Throwable) {
            // Ignore on restricted environments
        }
        onDispose {
            try {
                resolver.unregisterContentObserver(observer)
            } catch (_: Throwable) {
                // Ignore
            }
        }
    }

    return enabled
}
