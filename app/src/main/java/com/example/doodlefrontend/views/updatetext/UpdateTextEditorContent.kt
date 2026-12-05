package com.example.doodlefrontend.views.updatetext

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.EditorUiState
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.model.StickerTrayItem
import com.example.doodlefrontend.model.TextPayload
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.views.updatetext.controls.UpdateTextOptionsCard
import com.example.doodlefrontend.views.updatetext.controls.UpdateTextSegmentedButton
import com.example.doodlefrontend.views.updatetext.controls.UpdateTextTab
import com.example.doodlefrontend.views.updatetext.preview.StickerPreviewOverlay

@Immutable
data class UpdateTextEditorActions(
    val onDoneClick: () -> Unit = {},
    val onElementPointerDown: (String) -> Unit = {},
    val onTransformActive: (dxNorm: Float, dyNorm: Float, zoom: Float, rotationDegDelta: Float) -> Unit = { _, _, _, _ -> },
    val onGestureEnd: (isCleanTap: Boolean, dropInTrash: Boolean) -> Unit = { _, _ -> },
    val onAddTextClick: () -> Unit = {},
    val onEditTextClick: (String) -> Unit = {},
    val onEditingContentChange: (String) -> Unit = {},
    val onEditingFontSelected: (DoodleFont) -> Unit = {},
    val onEditingSizeSelected: (String) -> Unit = {},
    val onEditingColorSelected: (String) -> Unit = {},
    val onFinishEditingText: () -> Unit = {},
    val onAddStickerClick: () -> Unit = {},
    val onRemoveTraySticker: (String) -> Unit = {},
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
    var selectedTab by remember { mutableStateOf(UpdateTextTab.TEXT) }
    var rootBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var canvasBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var draggingSticker by remember { mutableStateOf<DraggingStickerState?>(null) }
    var previewSticker by remember { mutableStateOf<ImageBitmap?>(null) }

    val textElements = remember(uiState.elements) {
        uiState.elements.filter { it.type == ElementType.TEXT }
    }
    val editingElement = uiState.editingTextId?.let { id ->
        uiState.elements.firstOrNull { it.id == id && it.type == ElementType.TEXT }
    }
    val isHoveringDropTarget = draggingSticker?.let { drag ->
        canvasBoundsInRoot?.contains(drag.rootPosition) == true
    } ?: false

    DoodleFrontendTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { rootBoundsInRoot = it.boundsInRoot() }
        ) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(if (previewSticker != null) 20.dp else 0.dp),
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 8.dp)
                        .verticalScroll(
                            state = scrollState,
                            enabled = uiState.activeElementId == null && draggingSticker == null
                        )
                ) {
                    Header(
                        isLoading = isUpdating,
                        onDoneClick = actions.onDoneClick
                    )
                    Spacer(Modifier.height(16.dp))
                    PreviewWidget(
                        uiState = uiState,
                        onElementPointerDown = actions.onElementPointerDown,
                        onTransformActive = actions.onTransformActive,
                        onGestureEnd = actions.onGestureEnd,
                        getCachedStickerBitmap = actions.getCachedStickerBitmap,
                        loadStickerBitmap = actions.loadStickerBitmap,
                        isDropTargetHovered = isHoveringDropTarget,
                        onCanvasBoundsChanged = { canvasBoundsInRoot = it }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    UpdateTextSegmentedButton(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    UpdateTextOptionsCard(
                        selectedTab = selectedTab,
                        textElements = textElements,
                        stickerTray = uiState.stickerTray,
                        backgroundColorHex = uiState.backgroundColor,
                        isImportingSticker = isImportingSticker,
                        onAddTextClick = actions.onAddTextClick,
                        onEditTextClick = actions.onEditTextClick,
                        onAddStickerClick = actions.onAddStickerClick,
                        onStickerPreviewClick = { previewSticker = it },
                        onRemoveTraySticker = actions.onRemoveTraySticker,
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
            }

            previewSticker?.let { sticker ->
                StickerPreviewOverlay(
                    sticker = sticker,
                    onDismiss = { previewSticker = null }
                )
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
        Image(
            bitmap = loaded,
            contentDescription = null,
            contentScale = ContentScale.Crop,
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
                .clip(RoundedCornerShape(10.dp))
                .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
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
