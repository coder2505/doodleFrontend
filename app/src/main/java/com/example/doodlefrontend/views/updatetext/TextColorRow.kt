package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.doodlefrontend.model.EditorStateReducer
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.utils.DoodleColorUtils
import com.example.doodlefrontend.utils.HapticUtils

private val textColorPaletteHex: List<String> by lazy {
    val extras = listOfColor
        .map { EditorStateReducer.colorToHex(it.colorOption) }
        .filterNot { it == "#FFFFFF" || it == "#000000" }
    listOf("#000000", "#FFFFFF") + extras
}

@Composable
fun TextColorRow(
    selectedColorHex: String,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentView = LocalView.current
    val normalizedSelected = EditorStateReducer.normalizeColorToHex(selectedColorHex, "#000000")

    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        textColorPaletteHex.forEach { hex ->
            val swatchColor = DoodleColorUtils.parseColor(hex, Color.Black)
            val isSelected = normalizedSelected.equals(hex, ignoreCase = true)

            Box(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .size(if (isSelected) 38.dp else 34.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                        width = if (isSelected) 3.dp else 1.5.dp,
                        color = if (isSelected) Color(0xFFFFD54F) else Color.Black,
                        shape = CircleShape
                    )
                    .clickable {
                        HapticUtils.performButtonHaptic(currentView)
                        onColorSelected(hex)
                    }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TextColorRowPreview() {
    DoodleFrontendTheme {
        TextColorRow(
            selectedColorHex = "#000000",
            onColorSelected = {}
        )
    }
}
