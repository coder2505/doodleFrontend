package com.example.doodlefrontend.views.updatetext

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

data class ColorOption(
    val displayName: String,
    val colorOption: Color
)

data class SizeOption(
    val displayName: String,
    val fontSize: TextUnit
)

val listOfColor = listOf(
    ColorOption(displayName = "White", colorOption = Color.White),
    ColorOption(displayName = "Red", colorOption = Color(0xffc11d1d)),
    ColorOption(displayName = "Black", colorOption = Color(0xFF2B2B2B)),
    ColorOption(displayName = "Yellow", colorOption = Color(0xffF2E199)),
    ColorOption(displayName = "Green", colorOption = Color(0xff4F6815)),
    ColorOption(displayName = "Blue", colorOption = Color(0xFF7FB6E8)),
    ColorOption(displayName = "Pink", colorOption = Color(0xFFF7899C)),
    ColorOption(displayName = "Purple", colorOption = Color(0xFFB987F7))
)

val listofSizes = listOf(
    SizeOption(displayName = "S", fontSize = 20.sp),
    SizeOption(displayName = "M", fontSize = 35.sp),
    SizeOption(displayName = "L", fontSize = 50.sp),
    SizeOption(displayName = "XL", fontSize = 70.sp)
)
