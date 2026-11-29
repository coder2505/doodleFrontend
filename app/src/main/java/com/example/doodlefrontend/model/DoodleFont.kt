package com.example.doodlefrontend.model

import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.example.doodlefrontend.R

/** Supported doodle fonts with their bundled TTF resources and string key mapping. */
enum class DoodleFont(
    val displayName: String,
    @param:FontRes val fontRes: Int
) {
    HAND_WRITTEN("hand written", R.font.notcursivehand),
    CURSIVE("cursive", R.font.cursivehand),
    BEBAS_NEUE("bebas neue", R.font.bebas),
    INSTRUMENT_SERIF("instrument serif", R.font.instrumentserif),
    INTER("Inter", R.font.inter),
    PLAYFAIR_DISPLAY("playfair display", R.font.playfair),
    TYPEWRITER("typewriter", R.font.spacemono);

    val fontFamily: FontFamily by lazy { FontFamily(Font(fontRes)) }

    companion object {
        @JvmField
        val DEFAULT: DoodleFont = HAND_WRITTEN

        @JvmStatic
        fun fromKeyOrNull(key: String?): DoodleFont? {
            val normalized = key?.trim() ?: return null
            return entries.firstOrNull {
                it.name.equals(normalized, ignoreCase = true) ||
                    it.displayName.equals(normalized, ignoreCase = true)
            }
        }

        @JvmStatic
        fun fromKey(key: String?): DoodleFont = fromKeyOrNull(key) ?: DEFAULT
    }
}
