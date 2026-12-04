package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont

@Composable
fun BackgroundOptionsSection(
    selectedColorHex: String,
    onColorSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Background Color",
            style = TextStyle(
                fontFamily = notcursiveFont,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = Color.Black
            )
        )
        BackgroundColorRow(
            selectedColorHex = selectedColorHex,
            onColorSelected = onColorSelected
        )
    }
}

@Preview(showBackground = true)
@Composable
fun BackgroundOptionsSectionPreview() {
    DoodleFrontendTheme {
        Box(modifier = Modifier.background(Color(0xfffffbec)).padding(8.dp)) {
            BackgroundOptionsSection(
                selectedColorHex = "#FFFFFF",
                onColorSelected = {}
            )
        }
    }
}
