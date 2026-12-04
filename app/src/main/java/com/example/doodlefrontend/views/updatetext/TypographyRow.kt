package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.utils.HapticUtils

@Composable
fun TypographyRow(
    selectedFont: DoodleFont,
    onFontSelected: (DoodleFont) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentView = LocalView.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    ) {
        DoodleFont.entries.forEach { font ->
            val isSelected = selectedFont == font
            Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .border(2.dp, Color.Black, shape = CircleShape)
                        .clip(CircleShape)
                        .background(if (isSelected) Color.Black else Color.White)
                        .clickable {
                            HapticUtils.performButtonHaptic(currentView)
                            onFontSelected(font)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aa",
                        fontFamily = font.fontFamily,
                        color = if (isSelected) Color.White else Color.Black,
                        fontSize = 22.sp
                    )
                }
            }
        }
    }
}
