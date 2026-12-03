package com.example.doodlefrontend.views.updatetext

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.utils.HapticUtils

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StickersSection(
    stickers: List<ImageBitmap>,
    onAddClick: () -> Unit,
    onStickerClick: (ImageBitmap) -> Unit,
    onRemoveClick: (Int) -> Unit,
    initialDeleteMode: Boolean = false
) {
    val currentView = LocalView.current
    var isDeleteMode by remember { mutableStateOf(initialDeleteMode) }

    LaunchedEffect(stickers.isEmpty()) {
        if (stickers.isEmpty()) isDeleteMode = false
    }

    BackHandler(enabled = isDeleteMode) {
        isDeleteMode = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Stickers",
                style = TextStyle(
                    fontFamily = notcursiveFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = Color.Black
                )
            )
            if (isDeleteMode) {
                Text(
                    text = "Done",
                    style = TextStyle(
                        fontFamily = notcursiveFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.Black
                    ),
                    modifier = Modifier.clickable { isDeleteMode = false }
                )
            } else {
                Text(
                    "${stickers.size}/3",
                    style = TextStyle(
                        fontFamily = notcursiveFont,
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stickers.forEachIndexed { index, bitmap ->
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                        .combinedClickable(
                            onClick = {
                                if (isDeleteMode) {
                                    isDeleteMode = false
                                } else {
                                    HapticUtils.performPreviewTapHaptic(currentView)
                                    onStickerClick(bitmap)
                                }
                            },
                            onLongClick = {
                                HapticUtils.performButtonHaptic(currentView)
                                isDeleteMode = true
                            }
                        )
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Sticker ${index + 1}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isDeleteMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                                .clickable {
                                    HapticUtils.performButtonHaptic(currentView)
                                    onRemoveClick(index)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Delete sticker",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            if (stickers.size < 3) {
                Column(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                        .clickable {
                            isDeleteMode = false
                            onAddClick()
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add sticker",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Add",
                        fontFamily = notcursiveFont,
                        fontSize = 12.sp,
                        color = Color.Black
                    )
                }
            }
        }

        Text(
            text = if (isDeleteMode) "tap × to delete" else "long tap to delete",
            fontFamily = notcursiveFont,
            fontSize = 12.sp,
            color = Color.Black.copy(alpha = 0.45f)
        )
    }
}

@Composable
fun StickerPreviewOverlay(
    sticker: ImageBitmap,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    val scale = remember(sticker) { Animatable(0.88f) }
    LaunchedEffect(sticker) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    val aspectRatio = (sticker.width.toFloat() / sticker.height.toFloat()).coerceIn(0.4f, 2.5f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(28.dp)
                .sizeIn(maxWidth = 340.dp, maxHeight = 460.dp)
                .aspectRatio(aspectRatio, matchHeightConstraintsFirst = aspectRatio < 1f)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .shadow(20.dp, RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .border(2.dp, Color.Black, RoundedCornerShape(20.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            Image(
                bitmap = sticker,
                contentDescription = "Sticker preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StickersSectionPreview() {
    DoodleFrontendTheme {
        Box(modifier = Modifier.background(Color(0xfffffbec)).padding(8.dp)) {
            StickersSection(
                stickers = listOf(ImageBitmap(64, 64), ImageBitmap(64, 64)),
                onAddClick = {},
                onStickerClick = {},
                onRemoveClick = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StickersSectionDeleteModePreview() {
    DoodleFrontendTheme {
        Box(modifier = Modifier.background(Color(0xfffffbec)).padding(8.dp)) {
            StickersSection(
                stickers = listOf(ImageBitmap(64, 64), ImageBitmap(64, 64)),
                onAddClick = {},
                onStickerClick = {},
                onRemoveClick = {},
                initialDeleteMode = true
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StickerPreviewOverlayPreview() {
    DoodleFrontendTheme {
        Box(modifier = Modifier.size(360.dp, 640.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(20.dp)
                    .background(Color(0xfffffbec))
                    .padding(16.dp)
            ) {
                Text("Background content", color = Color.Black)
            }
            StickerPreviewOverlay(
                sticker = ImageBitmap(120, 120),
                onDismiss = {}
            )
        }
    }
}
