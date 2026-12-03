package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.utils.DoodleColorUtils
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun TextOptionsSection(
    fontSelected: MutableStateFlow<DoodleFont>,
    sizeSelected: MutableStateFlow<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Typography",
            style = TextStyle(
                fontFamily = notcursiveFont,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = Color.Black
            )
        )
        TypographyRow(fontSelected)
        Spacer(modifier = Modifier.height(4.dp))
        SizeRow(fontSelected, sizeSelected)
    }
}

@Preview(showBackground = true)
@Composable
fun TextOptionsSectionPreview() {
    DoodleFrontendTheme {
        val fontSelected = remember { MutableStateFlow(DoodleFont.DEFAULT) }
        val sizeSelected = remember { MutableStateFlow(DoodleColorUtils.DEFAULT_SIZE) }
        Box(modifier = Modifier.background(Color(0xfffffbec)).padding(8.dp)) {
            TextOptionsSection(fontSelected = fontSelected, sizeSelected = sizeSelected)
        }
    }
}
