package com.example.doodlefrontend.views.updatetext.preview

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.model.StickerFrame
import com.example.doodlefrontend.model.StickerPayload
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.ui.theme.yellow
import com.example.doodlefrontend.utils.HapticUtils
import com.example.doodlefrontend.views.updatetext.controls.StickerBorderColorRow
import com.example.doodlefrontend.views.updatetext.controls.StickerFrameRow
import com.example.doodlefrontend.views.updatetext.frames.FramedStickerBox
import com.example.doodlefrontend.views.updatetext.frames.clampStickerImageTransform

@Composable
fun StickerPreviewOverlay(
    sticker: ImageBitmap?,
    aspectRatio: Float = 1f,
    frame: StickerFrame = StickerFrame.SQUARE,
    borderColorHex: String? = StickerPayload.DEFAULT_BORDER_COLOR,
    borderWidthFraction: Float = StickerPayload.DEFAULT_BORDER_WIDTH_FRACTION,
    cornerRadiusFraction: Float = 0.08f,
    imageOffsetX: Float = 0f,
    imageOffsetY: Float = 0f,
    imageScale: Float = 1f,
    onFrameSelected: (StickerFrame) -> Unit = {},
    onBorderColorSelected: (String) -> Unit = {},
    onImageCropChanged: (offsetX: Float, offsetY: Float, scale: Float) -> Unit = { _, _, _ -> },
    onDeleteClick: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    val currentView = LocalView.current
    val animScale = remember { Animatable(0.88f) }
    LaunchedEffect(Unit) {
        animScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    var boxSizePx by remember { mutableIntStateOf(0) }
    val latestBoxSizePx by rememberUpdatedState(boxSizePx)
    val latestAspect by rememberUpdatedState(aspectRatio)
    val latestOffsetX by rememberUpdatedState(imageOffsetX)
    val latestOffsetY by rememberUpdatedState(imageOffsetY)
    val latestImageScale by rememberUpdatedState(imageScale)
    val latestOnImageCropChanged by rememberUpdatedState(onImageCropChanged)

    val clamped = clampStickerImageTransform(aspectRatio, imageOffsetX, imageOffsetY, imageScale)
    val hasCropEdits = clamped.scale > 1.01f || clamped.offsetX != 0f || clamped.offsetY != 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.60f))
            .systemBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onDeleteClick != null) {
                Button(
                    onClick = {
                        HapticUtils.performButtonHaptic(currentView)
                        onDeleteClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD32F2F),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Delete",
                        fontFamily = notcursiveFont,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(1.dp))
            }

            Button(
                onClick = {
                    HapticUtils.performButtonHaptic(currentView)
                    onDismiss()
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

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            FramedStickerBox(
                bitmap = sticker,
                contentDescription = "Sticker preview",
                frame = frame,
                borderColorHex = borderColorHex,
                aspectRatio = aspectRatio,
                imageOffsetX = clamped.offsetX,
                imageOffsetY = clamped.offsetY,
                imageScale = clamped.scale,
                borderWidthFraction = borderWidthFraction,
                cornerRadiusFraction = cornerRadiusFraction,
                modifier = Modifier
                    .sizeIn(maxWidth = 280.dp, maxHeight = 280.dp)
                    .fillMaxWidth(0.75f)
                    .aspectRatio(1f)
                    .onSizeChanged { boxSizePx = it.width }
                    .graphicsLayer {
                        scaleX = animScale.value
                        scaleY = animScale.value
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val size = latestBoxSizePx
                            val dx = if (size > 0) pan.x / size.toFloat() else 0f
                            val dy = if (size > 0) pan.y / size.toFloat() else 0f
                            val next = clampStickerImageTransform(
                                aspectRatio = latestAspect,
                                offsetX = latestOffsetX + dx,
                                offsetY = latestOffsetY + dy,
                                scale = latestImageScale * zoom
                            )
                            latestOnImageCropChanged(next.offsetX, next.offsetY, next.scale)
                        }
                    }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {},
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Drag photo to frame • Zoom",
                    fontFamily = notcursiveFont,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                if (hasCropEdits) {
                    Text(
                        text = "Reset",
                        fontFamily = notcursiveFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = yellow,
                        modifier = Modifier.clickable {
                            HapticUtils.performButtonHaptic(currentView)
                            onImageCropChanged(0f, 0f, 1f)
                        }
                    )
                }
            }

            Slider(
                value = clamped.scale,
                onValueChange = { newScale ->
                    val next = clampStickerImageTransform(
                        aspectRatio = aspectRatio,
                        offsetX = clamped.offsetX,
                        offsetY = clamped.offsetY,
                        scale = newScale
                    )
                    onImageCropChanged(next.offsetX, next.offsetY, next.scale)
                },
                valueRange = 1f..3f,
                colors = SliderDefaults.colors(
                    thumbColor = yellow,
                    activeTrackColor = yellow,
                    inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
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
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StickerFrameRow(
                selectedFrame = frame,
                borderColorHex = borderColorHex,
                onFrameSelected = onFrameSelected
            )
            StickerBorderColorRow(
                selectedColorHex = borderColorHex,
                onColorSelected = onBorderColorSelected
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StickerPreviewOverlayPreview() {
    DoodleFrontendTheme {
        StickerPreviewOverlay(
            sticker = ImageBitmap(120, 120),
            frame = StickerFrame.STAR,
            onDismiss = {}
        )
    }
}
