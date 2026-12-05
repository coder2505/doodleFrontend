package com.example.doodlefrontend.views.updatetext.controls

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.model.EditorStateReducer
import com.example.doodlefrontend.model.StickerFrame
import com.example.doodlefrontend.model.StickerPayload
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.ui.theme.yellow
import com.example.doodlefrontend.utils.DoodleColorUtils
import com.example.doodlefrontend.utils.HapticUtils
import com.example.doodlefrontend.views.updatetext.frames.StickerFrameOverlay
import com.example.doodlefrontend.views.updatetext.frames.createFrameClipShape
import com.example.doodlefrontend.views.updatetext.listOfColor

private val stickerBorderPaletteHex: List<String> by lazy {
    val extras = listOfColor
        .map { EditorStateReducer.colorToHex(it.colorOption) }
        .filterNot { it == "#FFFFFF" || it == "#000000" }
    listOf("#000000", "#FFFFFF") + extras
}

@Composable
fun StickerFrameRow(
    selectedFrame: StickerFrame,
    borderColorHex: String?,
    onFrameSelected: (StickerFrame) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentView = LocalView.current
    val previewBorderColor = remember(borderColorHex) {
        if (borderColorHex == null || DoodleColorUtils.parseColor(borderColorHex, Color.Black).luminance() > 0.85f) {
            "#000000"
        } else {
            borderColorHex
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Shape",
            fontFamily = notcursiveFont,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = Color.Black
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StickerFrame.entries.forEach { frame ->
                val isSelected = frame == selectedFrame
                val clipShape = remember(frame, previewBorderColor) {
                    createFrameClipShape(frame, previewBorderColor, 0.06f, 0.10f)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) yellow else Color.White)
                        .border(
                            width = if (isSelected) 2.dp else 1.5.dp,
                            color = if (isSelected) Color.Black else Color(0x66000000),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            HapticUtils.performButtonHaptic(currentView)
                            onFrameSelected(frame)
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.size(30.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(clipShape)
                                .background(Color(0xFFF3E2AE))
                        )
                        StickerFrameOverlay(
                            frame = frame,
                            borderColorHex = previewBorderColor,
                            borderWidthFraction = 0.06f,
                            cornerRadiusFraction = 0.10f,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = frame.displayName,
                        fontFamily = notcursiveFont,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 11.sp,
                        color = Color.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun StickerBorderColorRow(
    selectedColorHex: String?,
    onColorSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentView = LocalView.current
    val isNoBorder = selectedColorHex == null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Border",
            fontFamily = notcursiveFont,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = Color.Black
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .padding(vertical = 2.dp)
                    .size(if (isNoBorder) 34.dp else 30.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(
                        width = if (isNoBorder) 3.dp else 1.5.dp,
                        color = if (isNoBorder) Color(0xFFFFD54F) else Color.Black,
                        shape = CircleShape
                    )
                    .clickable {
                        HapticUtils.performButtonHaptic(currentView)
                        onColorSelected(StickerPayload.NO_BORDER)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Block,
                    contentDescription = "No border",
                    tint = Color.Black,
                    modifier = Modifier.size(16.dp)
                )
            }

            stickerBorderPaletteHex.forEach { hex ->
                val swatchColor = DoodleColorUtils.parseColor(hex, Color.Black)
                val isSelected = selectedColorHex != null && selectedColorHex.equals(hex, ignoreCase = true)

                Box(
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .size(if (isSelected) 34.dp else 30.dp)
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
}
