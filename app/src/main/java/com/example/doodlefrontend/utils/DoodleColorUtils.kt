package com.example.doodlefrontend.utils

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt

object DoodleColorUtils {
    const val DEFAULT_COLOR: String = "#ffffff"
    const val DEFAULT_FCM_COLOR: String = "#77314d"
    const val DEFAULT_WIDGET_COLOR: String = "#800522"
    const val DEFAULT_SIZE: String = "M"

    fun parseColor(rawColor: String, fallback: Color = Color.White): Color =
        rawColor.toIntOrNull()?.let { Color(it) }
            ?: runCatching { Color(rawColor.toColorInt()) }.getOrDefault(fallback)

    fun normalizeColorHex(rawColor: String?, fallback: String = DEFAULT_FCM_COLOR): String {
        val trimmed = rawColor?.trim()?.takeIf { it.isNotEmpty() } ?: return fallback
        trimmed.toIntOrNull()?.let { intColor ->
            return String.format("#%06X", 0xFFFFFF and intColor)
        }
        return if (trimmed.startsWith("#")) trimmed else fallback
    }
}
