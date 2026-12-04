package com.example.doodlefrontend.views.updatetext

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.model.EditorStateReducer
import com.example.doodlefrontend.model.StickerTrayItem
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.utils.HapticUtils
import kotlinx.coroutines.CancellationException

@Composable
fun StickersSection(
    stickers: List<StickerTrayItem>,
    isImporting: Boolean,
    onAddClick: () -> Unit,
    onStickerPreviewClick: (ImageBitmap) -> Unit,
    onRemoveClick: (String) -> Unit,
    onStartStickerDrag: (StickerTrayItem, Offset) -> Unit,
    onUpdateStickerDrag: (Offset) -> Unit,
    onEndStickerDrag: (Offset) -> Unit,
    onCancelStickerDrag: () -> Unit,
    getCachedStickerBitmap: (String) -> ImageBitmap?,
    loadStickerBitmap: suspend (String) -> ImageBitmap?,
    initialDeleteMode: Boolean = false
) {
    val currentView = LocalView.current
    var isDeleteMode by remember { mutableStateOf(initialDeleteMode) }

    val latestIsDeleteMode by rememberUpdatedState(isDeleteMode)
    val latestOnPreviewClick by rememberUpdatedState(onStickerPreviewClick)
    val latestOnStartDrag by rememberUpdatedState(onStartStickerDrag)
    val latestOnUpdateDrag by rememberUpdatedState(onUpdateStickerDrag)
    val latestOnEndDrag by rememberUpdatedState(onEndStickerDrag)
    val latestOnCancelDrag by rememberUpdatedState(onCancelStickerDrag)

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
                    "${stickers.size}/${EditorStateReducer.MAX_STICKERS}",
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
            stickers.forEachIndexed { index, item ->
                val bitmap by produceState<ImageBitmap?>(
                    initialValue = getCachedStickerBitmap(item.assetId),
                    key1 = item.assetId
                ) {
                    if (value == null) {
                        value = loadStickerBitmap(item.assetId)
                    }
                }
                val latestBitmap by rememberUpdatedState(bitmap)
                var tileCoords by remember(item.id) { mutableStateOf<LayoutCoordinates?>(null) }

                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                        .onGloballyPositioned { tileCoords = it }
                        .pointerInput(item.id) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                val downPos = down.position
                                val touchSlop = viewConfiguration.touchSlop
                                var dragStarted = false
                                var finishedBeforeTimeout = false

                                val result = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            if (latestIsDeleteMode) {
                                                isDeleteMode = false
                                            } else {
                                                latestBitmap?.let { loaded ->
                                                    HapticUtils.performPreviewTapHaptic(currentView)
                                                    latestOnPreviewClick(loaded)
                                                }
                                            }
                                            finishedBeforeTimeout = true
                                            break
                                        }
                                        if ((change.position - downPos).getDistance() > touchSlop) {
                                            dragStarted = true
                                            change.consume()
                                            tileCoords?.localToRoot(change.position)?.let { rootPos ->
                                                latestOnStartDrag(item, rootPos)
                                            }
                                            break
                                        }
                                    }
                                }

                                if (result == null && !finishedBeforeTimeout) {
                                    HapticUtils.performButtonHaptic(currentView)
                                    isDeleteMode = true
                                    do {
                                        val event = awaitPointerEvent()
                                    } while (event.changes.any { it.pressed })
                                } else if (dragStarted) {
                                    HapticUtils.performPreviewTapHaptic(currentView)
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: event.changes.firstOrNull()
                                                ?: break
                                            if (!change.pressed) {
                                                val dropPos = tileCoords?.localToRoot(change.position)
                                                if (dropPos != null) {
                                                    latestOnEndDrag(dropPos)
                                                } else {
                                                    latestOnCancelDrag()
                                                }
                                                break
                                            }
                                            change.consume()
                                            tileCoords?.localToRoot(change.position)?.let { rootPos ->
                                                latestOnUpdateDrag(rootPos)
                                            }
                                        }
                                    } catch (e: CancellationException) {
                                        latestOnCancelDrag()
                                        throw e
                                    }
                                }
                            }
                        }
                ) {
                    bitmap?.let { loaded ->
                        Image(
                            bitmap = loaded,
                            contentDescription = "Sticker ${index + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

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
                                    onRemoveClick(item.id)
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

            if (stickers.size < EditorStateReducer.MAX_STICKERS) {
                Column(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                        .clickable(enabled = !isImporting) {
                            isDeleteMode = false
                            onAddClick()
                        },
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
                    StickerTrayItem(id = "s1", assetId = "a1", aspectRatio = 1f)
                ),
                isImporting = false,
                onAddClick = {},
                onStickerPreviewClick = {},
                onRemoveClick = {},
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
