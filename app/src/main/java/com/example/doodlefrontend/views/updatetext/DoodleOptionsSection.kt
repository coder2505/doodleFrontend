package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.DoodlePayload
import com.example.doodlefrontend.model.DoodlePoint
import com.example.doodlefrontend.model.DoodleStroke
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.utils.DoodleColorUtils

@Composable
fun DoodleOptionsSection(
    doodleElements: List<CanvasElement>,
    backgroundColorHex: String,
    onEditDoodleClick: (String) -> Unit
) {
    val bgColor = DoodleColorUtils.parseColor(backgroundColorHex, Color.White)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Doodle",
            style = TextStyle(
                fontFamily = notcursiveFont,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = Color.Black
            )
        )
        Text(
            text = "click anywhere on the canvas to start doodling",
            style = TextStyle(
                fontFamily = notcursiveFont,
                fontSize = 14.sp,
                color = Color.DarkGray
            )
        )

        if (doodleElements.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                doodleElements.forEach { element ->
                    val payload = element.doodle ?: return@forEach
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .border(1.5.dp, Color.Black, RoundedCornerShape(10.dp))
                            .clickable { onEditDoodleClick(element.id) }
                            .padding(4.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawDoodleStrokes(payload.strokes)
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DoodleOptionsSectionPreview() {
    DoodleFrontendTheme {
        Box(modifier = Modifier.background(Color(0xfffffbec)).padding(8.dp)) {
            DoodleOptionsSection(
                doodleElements = listOf(
                    CanvasElement(
                        type = ElementType.DOODLE,
                        doodle = DoodlePayload(
                            strokes = listOf(
                                DoodleStroke(
                                    points = listOf(
                                        DoodlePoint(0.2f, 0.2f),
                                        DoodlePoint(0.8f, 0.8f)
                                    )
                                )
                            )
                        )
                    )
                ),
                backgroundColorHex = "#F2E199",
                onEditDoodleClick = {}
            )
        }
    }
}
