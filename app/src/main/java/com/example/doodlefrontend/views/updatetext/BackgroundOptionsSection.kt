package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun BackgroundOptionsSection(
    colorSelected: MutableStateFlow<Color>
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
        BackgroundColorRow(colorSelected)
    }
}

@Preview(showBackground = true)
@Composable
fun BackgroundOptionsSectionPreview() {
    DoodleFrontendTheme {
        val colorSelected = remember { MutableStateFlow(listOfColor[0].colorOption) }
        Box(modifier = Modifier.background(Color(0xfffffbec)).padding(8.dp)) {
            BackgroundOptionsSection(colorSelected = colorSelected)
        }
    }
}
