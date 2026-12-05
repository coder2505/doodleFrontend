package com.example.doodlefrontend.utils

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt

object DoodleColorUtils {
    const val DEFAULT_COLOR: String = "#FFFFFF"
    const val DEFAULT_WIDGET_COLOR: String = "#800522"

    fun parseColor(rawColor: String, fallback: Color = Color.White): Color =
        rawColor.toIntOrNull()?.let { Color(it) }
            ?: runCatching { Color(rawColor.toColorInt()) }.getOrDefault(fallback)
}
