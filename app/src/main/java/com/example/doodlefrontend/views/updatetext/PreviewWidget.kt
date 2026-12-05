package com.example.doodlefrontend.views.updatetext

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.EditorStateReducer
import com.example.doodlefrontend.model.EditorUiState
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.model.StickerPayload
import com.example.doodlefrontend.model.TextPayload
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.utils.DoodleColorUtils
import com.example.doodlefrontend.utils.HapticUtils

@Composable
fun PreviewWidget(
    uiState: EditorUiState,
    onElementPointerDown: (String) -> Unit,
    onTransformActive: (dxNorm: Float, dyNorm: Float, zoom: Float, rotationDegDelta: Float) -> Unit,
    onGestureEnd: (isCleanTap: Boolean, dropInTrash: Boolean) -> Unit,
    getCachedStickerBitmap: (String) -> ImageBitmap?,
    loadStickerBitmap: suspend (String) -> ImageBitmap?,
    isDropTargetHovered: Boolean = false,
    onCanvasBoundsChanged: (Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentView = LocalView.current
    var canvasSizePx by remember { mutableIntStateOf(0) }
    var isHoveringTrash by remember { mutableStateOf(false) }

    val latestCanvasSizePx by rememberUpdatedState(canvasSizePx)
    val latestElements by rememberUpdatedState(uiState.elements)
    val latestActiveId by rememberUpdatedState(uiState.activeElementId)
    val latestOnElementDown by rememberUpdatedState(onElementPointerDown)
    val latestOnTransformActive by rememberUpdatedState(onTransformActive)
    val latestOnGestureEnd by rememberUpdatedState(onGestureEnd)

    val canvasShape = RoundedCornerShape(16.dp)
    val backgroundColor = DoodleColorUtils.parseColor(uiState.backgroundColor, Color.White)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(canvasShape)
            .background(backgroundColor, canvasShape)
            .border(
                width = if (isDropTargetHovered) 3.dp else 2.dp,
                color = if (isDropTargetHovered) Color(0xFF4F6815) else Color.Black,
                shape = canvasShape
            )
            .onGloballyPositioned { coords -> onCanvasBoundsChanged(coords.boundsInRoot()) }
            .onSizeChanged { size -> canvasSizePx = size.width }
            // Pass 2 (Main): parent tracks pan/zoom/rotation in unrotated canvas coordinates.
            .pointerInput(Unit) {
                detectTransformGestures(panZoomLock = false) { _, pan, zoom, rotation ->
                    val side = latestCanvasSizePx
                    if (side > 0 && latestActiveId != null) {
                        latestOnTransformActive(
                            pan.x / side.toFloat(),
                            pan.y / side.toFloat(),
                            zoom,
                            rotation
                        )
                    }
                }
            }
            // Pass 3 (Final): stationary parent determines clean tap vs drag/trash-drop and clears active element.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    val downPosition = down.position
                    val downPointerId = down.id
                    val touchSlop = viewConfiguration.touchSlop
                    var hadMultiTouch = false
                    var exceededSlop = false
                    var wasHoveringTrash = false

                    do {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        if (event.changes.size > 1 || event.changes.any { it.id != downPointerId }) {
                            hadMultiTouch = true
                        }
                        val trackedPointer = event.changes.firstOrNull { it.id == downPointerId }
                            ?: event.changes.firstOrNull { it.pressed }
                            ?: event.changes.lastOrNull()
                        if (trackedPointer != null &&
                            (trackedPointer.position - downPosition).getDistance() > touchSlop
                        ) {
                            exceededSlop = true
                        }

                        val side = latestCanvasSizePx
                        val activeId = latestActiveId
                        val hovering = if (side > 0 && activeId != null && !hadMultiTouch) {
                            val activeElement = latestElements.firstOrNull { it.id == activeId }
                            val elementInTrash =
                                (activeElement?.transform?.y ?: 0f) > EditorStateReducer.TRASH_Y_THRESHOLD
                            val pointerNormX = trackedPointer?.let { it.position.x / side } ?: 0.5f
                            val pointerNormY = trackedPointer?.let { it.position.y / side } ?: 0f
                            val pointerInTrashPill =
                                exceededSlop && pointerNormY > 0.84f && pointerNormX in 0.34f..0.66f
                            elementInTrash || pointerInTrashPill
                        } else {
                            false
                        }

                        if (hovering && !wasHoveringTrash) {
                            HapticUtils.performButtonHaptic(currentView)
                        }
                        wasHoveringTrash = hovering
                        isHoveringTrash = hovering
                    } while (event.changes.any { it.pressed })

                    isHoveringTrash = false
                    latestOnGestureEnd(!hadMultiTouch && !exceededSlop, wasHoveringTrash)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (canvasSizePx > 0) {
            uiState.elements.forEach { element ->
                key(element.id) {
                    if (element.id != uiState.editingTextId) {
                        CanvasElementView(
                            element = element,
                            canvasSizePx = canvasSizePx,
                            onPointerDown = { latestOnElementDown(element.id) },
                            getCachedStickerBitmap = getCachedStickerBitmap,
                            loadStickerBitmap = loadStickerBitmap
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.activeElementId != null,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isHoveringTrash) 52.dp else 44.dp)
                    .clip(CircleShape)
                    .background(
                        if (isHoveringTrash) Color(0xFFD32F2F) else Color.Black.copy(alpha = 0.68f)
                    )
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Drop here to delete",
                    tint = Color.White,
                    modifier = Modifier.size(if (isHoveringTrash) 26.dp else 22.dp)
                )
            }
        }
    }
}

@Composable
private fun CanvasElementView(
    element: CanvasElement,
    canvasSizePx: Int,
    onPointerDown: () -> Unit,
    getCachedStickerBitmap: (String) -> ImageBitmap?,
    loadStickerBitmap: suspend (String) -> ImageBitmap?
) {
    val latestOnPointerDown by rememberUpdatedState(onPointerDown)

    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            // Apply GPU transforms before pointerInput so hitboxes stay aligned with visuals.
            .graphicsLayer {
                translationX = (element.transform.x - 0.5f) * canvasSizePx
                translationY = (element.transform.y - 0.5f) * canvasSizePx
                scaleX = element.transform.scale
                scaleY = element.transform.scale
                rotationZ = element.transform.rotationDeg
            }
            // Pass 1 (Initial): claim touched element without consuming so parent receives transform stream.
            .pointerInput(element.id) {
                awaitEachGesture {
                    awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    latestOnPointerDown()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        when (element.type) {
            ElementType.TEXT -> element.text?.let { textPayload ->
                CanvasTextElement(text = textPayload, canvasSizePx = canvasSizePx)
            }
            ElementType.STICKER -> element.sticker?.let { stickerPayload ->
                CanvasStickerElement(
                    sticker = stickerPayload,
                    canvasSizePx = canvasSizePx,
                    getCachedStickerBitmap = getCachedStickerBitmap,
                    loadStickerBitmap = loadStickerBitmap
                )
            }
            ElementType.UNKNOWN -> Unit
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun CanvasTextElement(
    text: TextPayload,
    canvasSizePx: Int
) {
    if (text.content.isBlank()) return
    val density = LocalDensity.current
    val textAlign = when (text.alignment.uppercase()) {
        "LEFT", "START" -> TextAlign.Start
        "RIGHT", "END" -> TextAlign.End
        else -> TextAlign.Center
    }

    Text(
        text = text.content,
        style = TextStyle(
            fontFamily = text.font.fontFamily,
            color = DoodleColorUtils.parseColor(text.colorHex, Color.Black),
            fontSize = with(density) { (text.sizeFraction * canvasSizePx).toSp() },
            textAlign = textAlign,
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        ),
        modifier = Modifier.widthIn(
            max = with(density) { (text.maxWidthFraction * canvasSizePx).toDp() }
        )
    )
}

@Composable
private fun CanvasStickerElement(
    sticker: StickerPayload,
    canvasSizePx: Int,
    getCachedStickerBitmap: (String) -> ImageBitmap?,
    loadStickerBitmap: suspend (String) -> ImageBitmap?
) {
    val density = LocalDensity.current
    val widthPx = sticker.baseWidthFraction * canvasSizePx
    val safeAspect = sticker.aspectRatio.takeIf { it.isFinite() && it > 0.05f } ?: 1f
    val heightPx = widthPx / safeAspect
    val cornerPx = sticker.cornerRadiusFraction * widthPx

    val bitmap by produceState<ImageBitmap?>(
        initialValue = getCachedStickerBitmap(sticker.assetId),
        key1 = sticker.assetId
    ) {
        if (value == null) {
            value = loadStickerBitmap(sticker.assetId)
        }
    }

    Box(
        modifier = Modifier
            .size(
                width = with(density) { widthPx.toDp() },
                height = with(density) { heightPx.toDp() }
            )
            .clip(RoundedCornerShape(with(density) { cornerPx.toDp() }))
    ) {
        bitmap?.let { loaded ->
            Image(
                bitmap = loaded,
                contentDescription = "Canvas sticker",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Read-only square preview of a [CanvasElement] scene, shared with `HomeScreen`.
 */
@Composable
fun DoodleScenePreview(
    backgroundColorHex: String,
    elements: List<CanvasElement>,
    getCachedStickerBitmap: (String) -> ImageBitmap?,
    loadStickerBitmap: suspend (String) -> ImageBitmap?,
    modifier: Modifier = Modifier
) {
    var canvasSizePx by remember { mutableIntStateOf(0) }
    val canvasShape = RoundedCornerShape(16.dp)
    val backgroundColor = DoodleColorUtils.parseColor(backgroundColorHex, Color.White)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(canvasShape)
            .background(backgroundColor, canvasShape)
            .border(width = 2.dp, color = Color.Black, shape = canvasShape)
            .onSizeChanged { size -> canvasSizePx = size.width },
        contentAlignment = Alignment.Center
    ) {
        if (canvasSizePx > 0) {
            elements.forEach { element ->
                key(element.id) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            translationX = (element.transform.x - 0.5f) * canvasSizePx
                            translationY = (element.transform.y - 0.5f) * canvasSizePx
                            scaleX = element.transform.scale
                            scaleY = element.transform.scale
                            rotationZ = element.transform.rotationDeg
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        when (element.type) {
                            ElementType.TEXT -> element.text?.let { textPayload ->
                                CanvasTextElement(text = textPayload, canvasSizePx = canvasSizePx)
                            }
                            ElementType.STICKER -> element.sticker?.let { stickerPayload ->
                                CanvasStickerElement(
                                    sticker = stickerPayload,
                                    canvasSizePx = canvasSizePx,
                                    getCachedStickerBitmap = getCachedStickerBitmap,
                                    loadStickerBitmap = loadStickerBitmap
                                )
                            }
                            ElementType.UNKNOWN -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewWidgetPreview() {
    DoodleFrontendTheme {
        PreviewWidget(
            uiState = EditorUiState(
                backgroundColor = "#F2E199",
                elements = listOf(
                    CanvasElement(
                        type = ElementType.TEXT,
                        text = TextPayload(
                            content = "Freeform\nDoodle!",
                            font = DoodleFont.HAND_WRITTEN,
                            sizeFraction = 0.15f
                        )
                    )
                )
            ),
            onElementPointerDown = {},
            onTransformActive = { _, _, _, _ -> },
            onGestureEnd = { _, _ -> },
            getCachedStickerBitmap = { null },
            loadStickerBitmap = { null },
            modifier = Modifier.padding(8.dp)
        )
    }
}
