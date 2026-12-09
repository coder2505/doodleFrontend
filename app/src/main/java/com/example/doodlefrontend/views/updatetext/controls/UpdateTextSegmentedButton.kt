package com.example.doodlefrontend.views.updatetext.controls

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.doodlefrontend.R
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.yellow

enum class UpdateTextTab(val label: String) {
    DOODLE("Doodle"),
    TEXT("Text"),
    STICKERS("Stickers"),
    BACKGROUND("Background")
}

@Composable
fun UpdateTextSegmentedButton(
    selectedTab: UpdateTextTab,
    onTabSelected: (UpdateTextTab) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier.fillMaxWidth()
    ) {
        UpdateTextTab.entries.forEachIndexed { index, tab ->
            SegmentedButton(
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = UpdateTextTab.entries.size
                ),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = yellow,
                    activeContentColor = Color.Black,
                    activeBorderColor = Color.Black,
                    inactiveContainerColor = Color.White,
                    inactiveContentColor = Color.Black,
                    inactiveBorderColor = Color.Black
                ),
                icon = {},
                label = {
                    when (tab) {
                        UpdateTextTab.DOODLE -> Image(
                            painter = painterResource(R.drawable.edittext),
                            contentDescription = tab.label,
                            modifier = Modifier.size(22.dp)
                        )

                        UpdateTextTab.TEXT -> Image(
                            painter = painterResource(R.drawable.doodletext),
                            contentDescription = tab.label,
                            modifier = Modifier.size(22.dp)
                        )

                        UpdateTextTab.STICKERS -> Image(
                            painter = painterResource(R.drawable.editpic),
                            contentDescription = tab.label,
                            modifier = Modifier.size(22.dp)
                        )

                        UpdateTextTab.BACKGROUND -> Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = tab.label,
                            tint = Color.Black,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun UpdateTextSegmentedButtonPreview() {
    DoodleFrontendTheme {
        var selectedTab by remember { mutableStateOf(UpdateTextTab.STICKERS) }
        UpdateTextSegmentedButton(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            modifier = Modifier.padding(8.dp)
        )
    }
}
