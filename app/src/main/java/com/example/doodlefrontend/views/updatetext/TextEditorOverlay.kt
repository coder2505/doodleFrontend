package com.example.doodlefrontend.views.updatetext

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.TextPayload
import com.example.doodlefrontend.model.TextSizePreset
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.utils.DoodleColorUtils

@Composable
fun TextEditorOverlay(
    elementId: String,
    textPayload: TextPayload,
    onContentChange: (String) -> Unit,
    onFontSelected: (DoodleFont) -> Unit,
    onSizeSelected: (String) -> Unit,
    onColorSelected: (String) -> Unit,
    onFinishEditing: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onFinishEditing() }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var fieldValue by remember(elementId) {
        mutableStateOf(
            TextFieldValue(
                text = textPayload.content,
                selection = TextRange(textPayload.content.length)
            )
        )
    }

    LaunchedEffect(elementId) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    LaunchedEffect(textPayload.content) {
        if (textPayload.content != fieldValue.text) {
            fieldValue = fieldValue.copy(
                text = textPayload.content,
                selection = TextRange(textPayload.content.length)
            )
        }
    }

    val selectedSizeKey = TextSizePreset.nearestKey(textPayload.sizeFraction)
    val overlayFontSize = when (selectedSizeKey) {
        "S" -> 22.sp
        "L" -> 42.sp
        "XL" -> 52.sp
        else -> 32.sp
    }
    val textColor = DoodleColorUtils.parseColor(textPayload.colorHex, Color.Black)
    val isDarkText = textColor.luminance() < 0.35f
    val cardColor = if (isDarkText) Color(0xF5FFFBEC) else Color(0xCC1E1E1E)
    val cursorColor = if (isDarkText) Color.Black else Color.White
    val placeholderColor = if (isDarkText) Color.Black.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.55f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .systemBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    keyboardController?.hide()
                    onFinishEditing()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = "Done",
                    fontFamily = notcursiveFont,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    keyboardController?.hide()
                    onFinishEditing()
                }
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardColor)
                    .border(1.5.dp, Color.Black, RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicTextField(
                    value = fieldValue,
                    onValueChange = { updated ->
                        fieldValue = updated
                        if (updated.text != textPayload.content) {
                            onContentChange(updated.text)
                        }
                    },
                    textStyle = TextStyle(
                        fontFamily = textPayload.font.fontFamily,
                        color = textColor,
                        fontSize = overlayFontSize,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(cursorColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (fieldValue.text.isEmpty()) {
                                Text(
                                    text = "tap to type...",
                                    style = TextStyle(
                                        fontFamily = textPayload.font.fontFamily,
                                        color = placeholderColor,
                                        fontSize = overlayFontSize,
                                        textAlign = TextAlign.Center
                                    )
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(Color(0xFFFFFBEC))
                .border(
                    width = 1.dp,
                    color = Color(0x66000000),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextColorRow(
                selectedColorHex = textPayload.colorHex,
                onColorSelected = onColorSelected
            )
            TypographyRow(
                selectedFont = textPayload.font,
                onFontSelected = onFontSelected
            )
            SizeRow(
                selectedFont = textPayload.font,
                selectedSize = selectedSizeKey,
                onSizeSelected = onSizeSelected
            )
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TextEditorOverlayPreview() {
    DoodleFrontendTheme {
        TextEditorOverlay(
            elementId = "1",
            textPayload = TextPayload(
                content = "Doodle!",
                font = DoodleFont.HAND_WRITTEN,
                colorHex = "#000000"
            ),
            onContentChange = {},
            onFontSelected = {},
            onSizeSelected = {},
            onColorSelected = {},
            onFinishEditing = {}
        )
    }
}
