package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.TextSizePreset
import com.example.doodlefrontend.utils.HapticUtils

@Composable
fun SizeRow(
    selectedFont: DoodleFont,
    selectedSize: String,
    onSizeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentView = LocalView.current

    Row(modifier = modifier.horizontalScroll(state = rememberScrollState())) {
        TextSizePreset.entries.forEach { preset ->
            val isSelected = selectedSize == preset.key
            Box(
                modifier = Modifier
                    .padding(horizontal = 6.dp)
                    .size(42.dp)
                    .border(width = 2.dp, color = Color.Black, shape = CircleShape)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.Black else Color.White)
                    .clickable {
                        HapticUtils.performButtonHaptic(currentView)
                        onSizeSelected(preset.key)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = preset.key,
                    color = if (isSelected) Color.White else Color.Black,
                    fontFamily = selectedFont.fontFamily
                )
            }
        }
    }
}
