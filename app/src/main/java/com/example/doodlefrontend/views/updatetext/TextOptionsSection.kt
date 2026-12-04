package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.model.TextPayload
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.ui.theme.yellow
import com.example.doodlefrontend.utils.DoodleColorUtils

@Composable
fun TextOptionsSection(
    textElements: List<CanvasElement>,
    onAddTextClick: () -> Unit,
    onEditTextClick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Text Layers",
                style = TextStyle(
                    fontFamily = notcursiveFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = Color.Black
                )
            )
            Button(
                onClick = onAddTextClick,
                border = BorderStroke(1.5.dp, Color.Black),
                colors = ButtonDefaults.buttonColors(
                    containerColor = yellow,
                    contentColor = Color.Black
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Text",
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (textElements.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                textElements.forEach { element ->
                    val payload = element.text ?: return@forEach
                    val chipColor = DoodleColorUtils.parseColor(payload.colorHex, Color.Black)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.5.dp, Color.Black, RoundedCornerShape(12.dp))
                            .clickable { onEditTextClick(element.id) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(chipColor)
                                .border(1.dp, Color.Black, CircleShape)
                        )
                        Text(
                            text = payload.content.replace("\n", " ").ifBlank { "(empty)" },
                            fontFamily = payload.font.fontFamily,
                            fontSize = 14.sp,
                            color = Color.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(120.dp)
                        )
                    }
                }
            }
        }

    }
}

@Preview(showBackground = true)
@Composable
fun TextOptionsSectionPreview() {
    DoodleFrontendTheme {
        Box(modifier = Modifier.background(Color(0xfffffbec)).padding(8.dp)) {
            TextOptionsSection(
                textElements = listOf(
                    CanvasElement(
                        type = ElementType.TEXT,
                        text = TextPayload("Hello Doodle", DoodleFont.HAND_WRITTEN)
                    )
                ),
                onAddTextClick = {},
                onEditTextClick = {}
            )
        }
    }
}
