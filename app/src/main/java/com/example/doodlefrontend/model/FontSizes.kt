package com.example.doodlefrontend.model

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

val fontSizes: Map<String, TextUnit> = mapOf(
    "S" to 20.sp,
    "M" to 35.sp,
    "L" to 50.sp,
    "XL" to 70.sp
)


fun getFontSize(size: String?): TextUnit = fontSizes[size] ?: 35.sp
