package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.model.EditorStateReducer
import com.example.doodlefrontend.model.StickerFrame
import com.example.doodlefrontend.model.StickerPayload
import com.example.doodlefrontend.model.StickerTrayItem
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.utils.HapticUtils
import com.example.doodlefrontend.views.updatetext.controls.StickerBorderColorRow
import com.example.doodlefrontend.views.updatetext.controls.StickerFrameRow
import com.example.doodlefrontend.views.updatetext.frames.FramedStickerBox
import kotlinx.coroutines.CancellationException

@Composable
fun StickersSection(
    stickers: List<StickerTrayItem>,
    selectedTrayStickerId: String?,
    activeFrame: StickerFrame,
    activeBorderColorHex: String?,
    isImporting: Boolean,
    onAddClick: () -> Unit,
    onSelectTraySticker: (String) -> Unit,
    onStickerPreviewClick: (StickerTrayItem) -> Unit,
    onRemoveClick: (String) -> Unit,
    onFrameSelected: (StickerFrame) -> Unit,
    onBorderColorSelected: (String) -> Unit,
    onStartStickerDrag: (StickerTrayItem, Offset) -> Unit,
    onUpdateStickerDrag: (Offset) -> Unit,
    onEndStickerDrag: (Offset) -> Unit,
    onCancelStickerDrag: () -> Unit,
    getCachedStickerBitmap: (String) -> ImageBitmap?,
    loadStickerBitmap: suspend (String) -> ImageBitmap?
) {
    val currentView = LocalView.current

    val latestOnSelectTraySticker by rememberUpdatedState(onSelectTraySticker)
    val latestOnPreviewClick by rememberUpdatedState(onStickerPreviewClick)
    val latestOnStartDrag by rememberUpdatedState(onStartStickerDrag)
    val latestOnUpdateDrag by rememberUpdatedState(onUpdateStickerDrag)
    val latestOnEndDrag by rememberUpdatedState(onEndStickerDrag)
    val latestOnCancelDrag by rememberUpdatedState(onCancelStickerDrag)

    val resolvedSelectedId = selectedTrayStickerId
        ?.takeIf { id -> stickers.any { it.id == id } }
        ?: stickers.lastOrNull()?.id
    val selectedItem = stickers.firstOrNull { it.id == resolvedSelectedId }
    val displayFrame = selectedItem?.resolvedFrame() ?: activeFrame
    val displayBorderColorHex = if (selectedItem != null) selectedItem.resolvedBorderColorHex() else activeBorderColorHex

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            Text(
                "${stickers.size}/${EditorStateReducer.MAX_STICKERS}",
                style = TextStyle(
                    fontFamily = notcursiveFont,
                    fontSize = 13.sp,
                    color = Color.DarkGray
                )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            stickers.forEachIndexed { index, item ->
                val latestItem by rememberUpdatedState(item)
                val bitmap by produceState<ImageBitmap?>(
                    initialValue = getCachedStickerBitmap(item.assetId),
                    key1 = item.assetId
                ) {
                    if (value == null) {
                        value = loadStickerBitmap(item.assetId)
                    }
                }
                val isSelected = item.id == resolvedSelectedId && stickers.size > 1
                var tileCoords by remember(item.id) { mutableStateOf<LayoutCoordinates?>(null) }

                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = 2.dp,
                                    color = Color(0xFFFFD54F),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .padding(3.dp)
                ) {
                    FramedStickerBox(
                        bitmap = bitmap,
                        contentDescription = "Sticker ${index + 1}",
                        frame = item.resolvedFrame(),
                        borderColorHex = item.resolvedBorderColorHex(),
                        aspectRatio = item.aspectRatio,
                        imageOffsetX = item.imageOffsetX,
                        imageOffsetY = item.imageOffsetY,
                        imageScale = item.resolvedImageScale(),
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { tileCoords = it }
                            .pointerInput(item.id) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = true)
                                    val downPos = down.position
                                    val touchSlop = viewConfiguration.touchSlop
                                    var dragStarted = false

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                                ?: break

                                            if (!change.pressed) {
                                                if (dragStarted) {
                                                    val dropPos = tileCoords?.localToRoot(change.position)
                                                    if (dropPos != null) {
                                                        latestOnEndDrag(dropPos)
                                                    } else {
                                                        latestOnCancelDrag()
                                                    }
                                                } else {
                                                    HapticUtils.performPreviewTapHaptic(currentView)
                                                    val current = latestItem
                                                    latestOnSelectTraySticker(current.id)
                                                    latestOnPreviewClick(current)
                                                }
                                                break
                                            }

                                            if (!dragStarted && (change.position - downPos).getDistance() > touchSlop) {
                                                dragStarted = true
                                                HapticUtils.performPreviewTapHaptic(currentView)
                                                val current = latestItem
                                                latestOnSelectTraySticker(current.id)
                                                tileCoords?.localToRoot(change.position)?.let { rootPos ->
                                                    latestOnStartDrag(current, rootPos)
                                                }
                                            }

                                            if (dragStarted) {
                                                change.consume()
                                                tileCoords?.localToRoot(change.position)?.let { rootPos ->
                                                    latestOnUpdateDrag(rootPos)
                                                }
                                            }
                                        }
                                    } catch (e: CancellationException) {
                                        if (dragStarted) latestOnCancelDrag()
                                        throw e
                                    }
                                }
                            }
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(1.5.dp, Color.White, CircleShape)
                            .clickable {
                                HapticUtils.performButtonHaptic(currentView)
                                onRemoveClick(item.id)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Delete sticker",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            if (stickers.size < EditorStateReducer.MAX_STICKERS) {
                Column(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                        .clickable(enabled = !isImporting) { onAddClick() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp
                        )
                    } else {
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
        }

        if (stickers.isNotEmpty()) {
            Text(
                text = "Tap sticker to frame photo • Drag to canvas",
                fontFamily = notcursiveFont,
                fontSize = 11.sp,
                color = Color.Black.copy(alpha = 0.5f)
            )
        }

        StickerFrameRow(
            selectedFrame = displayFrame,
            borderColorHex = displayBorderColorHex,
            onFrameSelected = onFrameSelected
        )

        StickerBorderColorRow(
            selectedColorHex = displayBorderColorHex,
            onColorSelected = onBorderColorSelected
        )
    }
}

@Preview(showBackground = true)
@Composable
fun StickersSectionPreview() {
    DoodleFrontendTheme {
        val sampleBitmap = ImageBitmap(64, 64)
        Box(modifier = Modifier.background(Color(0xfffffbec)).padding(8.dp)) {
            StickersSection(
                stickers = listOf(
                    StickerTrayItem(id = "s1", assetId = "a1", aspectRatio = 1f, frame = StickerFrame.STAR)
                ),
                selectedTrayStickerId = "s1",
                activeFrame = StickerFrame.STAR,
                activeBorderColorHex = StickerPayload.DEFAULT_BORDER_COLOR,
                isImporting = false,
                onAddClick = {},
                onSelectTraySticker = {},
                onStickerPreviewClick = {},
                onRemoveClick = {},
                onFrameSelected = {},
                onBorderColorSelected = {},
                onStartStickerDrag = { _, _ -> },
                onUpdateStickerDrag = {},
                onEndStickerDrag = {},
                onCancelStickerDrag = {},
                getCachedStickerBitmap = { sampleBitmap },
                loadStickerBitmap = { sampleBitmap }
            )
        }
    }
}
