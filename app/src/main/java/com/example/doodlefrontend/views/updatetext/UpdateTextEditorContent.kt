package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.DoodleStroke
import com.example.doodlefrontend.model.EditorStateReducer
import com.example.doodlefrontend.model.EditorUiState
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.model.StickerFrame
import com.example.doodlefrontend.model.StickerPayload
import com.example.doodlefrontend.model.StickerTrayItem
import com.example.doodlefrontend.model.TextPayload
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.views.updatetext.controls.UpdateTextOptionsCard
import com.example.doodlefrontend.views.updatetext.controls.UpdateTextSegmentedButton
import com.example.doodlefrontend.views.updatetext.controls.UpdateTextTab
import com.example.doodlefrontend.views.updatetext.frames.FramedStickerBox
import com.example.doodlefrontend.views.updatetext.preview.StickerPreviewOverlay

@Immutable
data class UpdateTextEditorActions(
    val onDoneClick: () -> Unit = {},
    val onElementPointerDown: (String) -> Unit = {},
    val onTransformActive: (dxNorm: Float, dyNorm: Float, zoom: Float, rotationDegDelta: Float) -> Unit = { _, _, _, _ -> },
    val onGestureEnd: (isCleanTap: Boolean, dropInTrash: Boolean) -> Unit = { _, _ -> },
    val onAddTextAt: (xNorm: Float, yNorm: Float) -> Unit = { _, _ -> },
    val onEditTextClick: (String) -> Unit = {},
    val onEditingContentChange: (String) -> Unit = {},
    val onEditingFontSelected: (DoodleFont) -> Unit = {},
    val onEditingSizeSelected: (String) -> Unit = {},
    val onEditingColorSelected: (String) -> Unit = {},
    val onFinishEditingText: () -> Unit = {},
    val onOpenDoodleAt: (xNorm: Float, yNorm: Float) -> Unit = { _, _ -> },
    val onEditDoodleClick: (String) -> Unit = {},
    val onAddDoodleStroke: (DoodleStroke) -> Unit = {},
    val onEraseDoodle: (List<DoodleStroke>) -> Unit = {},
    val onUndoDoodleStroke: () -> Unit = {},
    val onClearDoodleStrokes: () -> Unit = {},
    val onFinishEditingDoodle: () -> Unit = {},
    val onAddStickerClick: () -> Unit = {},
    val onRemoveTraySticker: (String) -> Unit = {},
    val onSelectTraySticker: (String) -> Unit = {},
    val onTrayStickerFrameSelected: (StickerFrame, String?) -> Unit = { _, _ -> },
    val onTrayStickerBorderColorSelected: (String, String?) -> Unit = { _, _ -> },
    val onTrayStickerCropChanged: (String, Float, Float, Float) -> Unit = { _, _, _, _ -> },
    val onUpdateEditingSticker: ((StickerPayload) -> StickerPayload) -> Unit = {},
    val onFinishEditingSticker: () -> Unit = {},
    val onDeleteEditingSticker: () -> Unit = {},
    val onDropStickerOnCanvas: (StickerTrayItem, Float, Float) -> Unit = { _, _, _ -> },
    val onBackgroundColorSelected: (String) -> Unit = {},
    val getCachedStickerBitmap: (String) -> ImageBitmap? = { null },
    val loadStickerBitmap: suspend (String) -> ImageBitmap? = { null }
)

private data class DraggingStickerState(
    val item: StickerTrayItem,
    val rootPosition: Offset
)

@Composable
fun UpdateTextEditorContent(
    uiState: EditorUiState,
    isImportingSticker: Boolean,
    isUpdating: Boolean,
    snackbarHostState: SnackbarHostState,
    actions: UpdateTextEditorActions
) {
    val scrollState = rememberScrollState()
    var selectedTab by remember { mutableStateOf(UpdateTextTab.DOODLE) }
    var rootBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var canvasBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var draggingSticker by remember { mutableStateOf<DraggingStickerState?>(null) }
    var previewTrayStickerId by remember { mutableStateOf<String?>(null) }

    val textElements = remember(uiState.elements) {
        uiState.elements.filter { it.type == ElementType.TEXT }
    }
    val doodleElements = remember(uiState.elements) {
        uiState.elements.filter { it.doodle?.strokes?.isNotEmpty() == true }
    }
    val editingElement = uiState.editingTextId?.let { id ->
        uiState.elements.firstOrNull { it.id == id && it.type == ElementType.TEXT }
    }
    val editingDoodleElement = uiState.editingDoodleId?.let { id ->
        uiState.elements.firstOrNull { it.id == id && it.type == ElementType.DOODLE }
    }
    val editingStickerElement = uiState.editingStickerId?.let { id ->
        uiState.elements.firstOrNull { it.id == id && it.type == ElementType.STICKER }
    }
    val previewTrayItem = previewTrayStickerId?.let { id ->
        uiState.stickerTray.firstOrNull { it.id == id }
    }
    val isHoveringDropTarget = draggingSticker?.let { drag ->
        canvasBoundsInRoot?.contains(drag.rootPosition) == true
    } ?: false
    val previewBoundsInOverlay = remember(canvasBoundsInRoot, rootBoundsInRoot) {
        val canvas = canvasBoundsInRoot ?: return@remember null
        val rootTopLeft = rootBoundsInRoot?.topLeft ?: Offset.Zero
        canvas.translate(-rootTopLeft.x, -rootTopLeft.y)
    }

    var hasAutoOpenedDoodle by rememberSaveable { mutableStateOf(false) }
    var hasSeenDrawHint by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!hasAutoOpenedDoodle) {
            hasAutoOpenedDoodle = true
            actions.onOpenDoodleAt(0.5f, 0.5f)
        }
    }

    LaunchedEffect(editingDoodleElement?.id) {
        if (editingDoodleElement != null && scrollState.value != 0) {
            scrollState.animateScrollTo(0)
        }
    }

    DoodleFrontendTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootBoundsInRoot = it.boundsInRoot() }
        ) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(if (previewTrayItem != null || editingStickerElement != null) 20.dp else 0.dp),
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 8.dp)
                        .verticalScroll(
                            state = scrollState,
                            enabled = uiState.activeElementId == null &&
                                draggingSticker == null &&
                                uiState.editingDoodleId == null
                        )
                ) {
                    Box(
                        modifier = if (editingDoodleElement != null) {
                            Modifier.alpha(0f).clearAndSetSemantics {}
                        } else {
                            Modifier
                        }
                    ) {
                        Header(
                            isLoading = isUpdating,
                            onDoneClick = actions.onDoneClick
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    PreviewWidget(
                        uiState = uiState,
                        onElementPointerDown = actions.onElementPointerDown,
                        onTransformActive = actions.onTransformActive,
                        onGestureEnd = actions.onGestureEnd,
                        onCanvasTap = { xNorm, yNorm ->
                            when (selectedTab) {
                                UpdateTextTab.TEXT -> actions.onAddTextAt(xNorm, yNorm)
                                UpdateTextTab.DOODLE -> actions.onOpenDoodleAt(xNorm, yNorm)
                                UpdateTextTab.STICKERS, UpdateTextTab.BACKGROUND -> Unit
                            }
                        },
                        getCachedStickerBitmap = actions.getCachedStickerBitmap,
                        loadStickerBitmap = actions.loadStickerBitmap,
                        isDropTargetHovered = isHoveringDropTarget,
                        onCanvasBoundsChanged = { canvasBoundsInRoot = it }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    UpdateTextSegmentedButton(
                        selectedTab = selectedTab,
                        onTabSelected = { tab ->
                            selectedTab = tab
                            if (tab == UpdateTextTab.DOODLE) actions.onOpenDoodleAt(0.5f, 0.5f)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    UpdateTextOptionsCard(
                        selectedTab = selectedTab,
                        textElements = textElements,
                        doodleElements = doodleElements,
                        stickerTray = uiState.stickerTray,
                        selectedTrayStickerId = uiState.selectedTrayStickerId,
                        activeStickerFrame = uiState.activeStickerFrame,
                        activeStickerBorderColorHex = uiState.activeStickerBorderColorHex
                            .takeUnless { it == StickerPayload.NO_BORDER },
                        backgroundColorHex = uiState.backgroundColor,
                        isImportingSticker = isImportingSticker,
                        onEditTextClick = actions.onEditTextClick,
                        onEditDoodleClick = actions.onEditDoodleClick,
                        onAddStickerClick = actions.onAddStickerClick,
                        onSelectTraySticker = actions.onSelectTraySticker,
                        onStickerPreviewClick = { item -> previewTrayStickerId = item.id },
                        onRemoveTraySticker = { removedId ->
                            if (previewTrayStickerId == removedId) {
                                previewTrayStickerId = null
                            }
                            actions.onRemoveTraySticker(removedId)
                        },
                        onTrayStickerFrameSelected = { frame ->
                            actions.onTrayStickerFrameSelected(frame, uiState.selectedTrayStickerId)
                        },
                        onTrayStickerBorderColorSelected = { colorHex ->
                            actions.onTrayStickerBorderColorSelected(colorHex, uiState.selectedTrayStickerId)
                        },
                        onStartStickerDrag = { item, rootPos ->
                            draggingSticker = DraggingStickerState(item, rootPos)
                        },
                        onUpdateStickerDrag = { rootPos ->
                            draggingSticker = draggingSticker?.copy(rootPosition = rootPos)
                        },
                        onEndStickerDrag = { dropRootPos ->
                            val dragged = draggingSticker
                            val bounds = canvasBoundsInRoot
                            if (dragged != null && bounds != null && bounds.contains(dropRootPos)) {
                                val normX = ((dropRootPos.x - bounds.left) / bounds.width)
                                    .coerceIn(0.05f, 0.95f)
                                val normY = ((dropRootPos.y - bounds.top) / bounds.height)
                                    .coerceIn(0.05f, 0.95f)
                                actions.onDropStickerOnCanvas(dragged.item, normX, normY)
                            }
                            draggingSticker = null
                        },
                        onCancelStickerDrag = { draggingSticker = null },
                        onBackgroundColorSelected = actions.onBackgroundColorSelected,
                        getCachedStickerBitmap = actions.getCachedStickerBitmap,
                        loadStickerBitmap = actions.loadStickerBitmap
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            draggingSticker?.let { drag ->
                FloatingStickerGhost(
                    item = drag.item,
                    rootPosition = drag.rootPosition,
                    rootTopLeft = rootBoundsInRoot?.topLeft ?: Offset.Zero,
                    isOverCanvas = isHoveringDropTarget,
                    getCachedStickerBitmap = actions.getCachedStickerBitmap,
                    loadStickerBitmap = actions.loadStickerBitmap
                )
            }

            if (editingElement?.text != null) {
                TextEditorOverlay(
                    elementId = editingElement.id,
                    textPayload = editingElement.text,
                    onContentChange = actions.onEditingContentChange,
                    onFontSelected = actions.onEditingFontSelected,
                    onSizeSelected = actions.onEditingSizeSelected,
                    onColorSelected = actions.onEditingColorSelected,
                    onFinishEditing = actions.onFinishEditingText
                )
            } else if (editingDoodleElement?.doodle != null) {
                val canvasStrokes = remember(editingDoodleElement) {
                    EditorStateReducer.toCanvasSpaceStrokes(editingDoodleElement)
                }
                DoodleEditorOverlay(
                    elementId = editingDoodleElement.id,
                    strokes = canvasStrokes,
                    canUndo = uiState.doodleUndoStack.isNotEmpty(),
                    backgroundColorHex = uiState.backgroundColor,
                    onAddStroke = actions.onAddDoodleStroke,
                    onErase = actions.onEraseDoodle,
                    onUndoStroke = actions.onUndoDoodleStroke,
                    onClearStrokes = actions.onClearDoodleStrokes,
                    onFinishEditing = {
                        hasSeenDrawHint = true
                        actions.onFinishEditingDoodle()
                    },
                    showDrawHint = !hasSeenDrawHint,
                    onDrawHintSeen = { hasSeenDrawHint = true },
                    previewBoundsInOverlay = previewBoundsInOverlay
                )
            } else {
                val editingSticker = editingStickerElement?.sticker
                val overlayAssetId = editingSticker?.assetId ?: previewTrayItem?.assetId
                if (overlayAssetId != null) {
                    val overlayBitmap by produceState<ImageBitmap?>(
                        initialValue = actions.getCachedStickerBitmap(overlayAssetId),
                        key1 = overlayAssetId
                    ) {
                        if (value == null) {
                            value = actions.loadStickerBitmap(overlayAssetId)
                        }
                    }

                    if (editingSticker != null) {
                        StickerPreviewOverlay(
                            sticker = overlayBitmap,
                            aspectRatio = editingSticker.aspectRatio,
                            frame = editingSticker.resolvedFrame(),
                            borderColorHex = editingSticker.resolvedBorderColorHex(),
                            borderWidthFraction = editingSticker.resolvedBorderWidthFraction(),
                            cornerRadiusFraction = editingSticker.cornerRadiusFraction,
                            imageOffsetX = editingSticker.imageOffsetX,
                            imageOffsetY = editingSticker.imageOffsetY,
                            imageScale = editingSticker.resolvedImageScale(),
                            onFrameSelected = { frame ->
                                actions.onUpdateEditingSticker { it.copy(frame = frame) }
                            },
                            onBorderColorSelected = { colorHex ->
                                actions.onUpdateEditingSticker { it.copy(borderColorHex = colorHex) }
                            },
                            onImageCropChanged = { ox, oy, scale ->
                                actions.onUpdateEditingSticker {
                                    it.copy(imageOffsetX = ox, imageOffsetY = oy, imageScale = scale)
                                }
                            },
                            onDeleteClick = actions.onDeleteEditingSticker,
                            onDismiss = actions.onFinishEditingSticker
                        )
                    } else if (previewTrayItem != null) {
                        StickerPreviewOverlay(
                            sticker = overlayBitmap,
                            aspectRatio = previewTrayItem.aspectRatio,
                            frame = previewTrayItem.resolvedFrame(),
                            borderColorHex = previewTrayItem.resolvedBorderColorHex(),
                            imageOffsetX = previewTrayItem.imageOffsetX,
                            imageOffsetY = previewTrayItem.imageOffsetY,
                            imageScale = previewTrayItem.resolvedImageScale(),
                            onFrameSelected = { frame ->
                                actions.onTrayStickerFrameSelected(frame, previewTrayItem.id)
                            },
                            onBorderColorSelected = { colorHex ->
                                actions.onTrayStickerBorderColorSelected(colorHex, previewTrayItem.id)
                            },
                            onImageCropChanged = { ox, oy, scale ->
                                actions.onTrayStickerCropChanged(previewTrayItem.id, ox, oy, scale)
                            },
                            onDismiss = { previewTrayStickerId = null }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingStickerGhost(
    item: StickerTrayItem,
    rootPosition: Offset,
    rootTopLeft: Offset,
    isOverCanvas: Boolean,
    getCachedStickerBitmap: (String) -> ImageBitmap?,
    loadStickerBitmap: suspend (String) -> ImageBitmap?
) {
    val density = LocalDensity.current
    val ghostSizeDp = 92.dp
    val halfSizePx = with(density) { (ghostSizeDp / 2).toPx() }
    val localOffset = rootPosition - rootTopLeft

    val bitmap by produceState<ImageBitmap?>(
        initialValue = getCachedStickerBitmap(item.assetId),
        key1 = item.assetId
    ) {
        if (value == null) {
            value = loadStickerBitmap(item.assetId)
        }
    }

    bitmap?.let { loaded ->
        FramedStickerBox(
            bitmap = loaded,
            contentDescription = null,
            frame = item.resolvedFrame(),
            borderColorHex = item.resolvedBorderColorHex(),
            aspectRatio = item.aspectRatio,
            imageOffsetX = item.imageOffsetX,
            imageOffsetY = item.imageOffsetY,
            imageScale = item.resolvedImageScale(),
            modifier = Modifier
                .size(ghostSizeDp)
                .graphicsLayer {
                    translationX = localOffset.x - halfSizePx
                    translationY = localOffset.y - halfSizePx
                    val scale = if (isOverCanvas) 1.12f else 1.0f
                    scaleX = scale
                    scaleY = scale
                    alpha = 0.9f
                }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun UpdateTextEditorContentPreview() {
    UpdateTextEditorContent(
        uiState = EditorUiState(
            backgroundColor = "#F2E199",
            elements = listOf(
                CanvasElement(
                    type = ElementType.TEXT,
                    text = TextPayload("Hello Doodle", DoodleFont.HAND_WRITTEN)
                )
            )
        ),
        isImportingSticker = false,
        isUpdating = false,
        snackbarHostState = remember { SnackbarHostState() },
        actions = UpdateTextEditorActions()
    )
}
