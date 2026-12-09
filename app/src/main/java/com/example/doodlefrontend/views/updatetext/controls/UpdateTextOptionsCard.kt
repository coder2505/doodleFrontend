package com.example.doodlefrontend.views.updatetext.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.StickerFrame
import com.example.doodlefrontend.model.StickerTrayItem
import com.example.doodlefrontend.views.updatetext.BackgroundOptionsSection
import com.example.doodlefrontend.views.updatetext.DoodleOptionsSection
import com.example.doodlefrontend.views.updatetext.StickersSection
import com.example.doodlefrontend.views.updatetext.TextOptionsSection

@Composable
fun UpdateTextOptionsCard(
    selectedTab: UpdateTextTab,
    textElements: List<CanvasElement>,
    doodleElements: List<CanvasElement>,
    stickerTray: List<StickerTrayItem>,
    selectedTrayStickerId: String?,
    activeStickerFrame: StickerFrame,
    activeStickerBorderColorHex: String?,
    backgroundColorHex: String,
    isImportingSticker: Boolean,
    onEditTextClick: (String) -> Unit,
    onEditDoodleClick: (String) -> Unit,
    onAddStickerClick: () -> Unit,
    onSelectTraySticker: (String) -> Unit,
    onStickerPreviewClick: (StickerTrayItem) -> Unit,
    onRemoveTraySticker: (String) -> Unit,
    onTrayStickerFrameSelected: (StickerFrame) -> Unit,
    onTrayStickerBorderColorSelected: (String) -> Unit,
    onStartStickerDrag: (StickerTrayItem, Offset) -> Unit,
    onUpdateStickerDrag: (Offset) -> Unit,
    onEndStickerDrag: (Offset) -> Unit,
    onCancelStickerDrag: () -> Unit,
    onBackgroundColorSelected: (String) -> Unit,
    getCachedStickerBitmap: (String) -> ImageBitmap?,
    loadStickerBitmap: suspend (String) -> ImageBitmap?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color(0x66000000), RoundedCornerShape(4.dp))
            .background(Color(0xfffffbec))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (selectedTab) {
                UpdateTextTab.TEXT -> TextOptionsSection(
                    textElements = textElements,
                    onEditTextClick = onEditTextClick
                )

                UpdateTextTab.DOODLE -> DoodleOptionsSection(
                    doodleElements = doodleElements,
                    backgroundColorHex = backgroundColorHex,
                    onEditDoodleClick = onEditDoodleClick
                )

                UpdateTextTab.STICKERS -> StickersSection(
                    stickers = stickerTray,
                    selectedTrayStickerId = selectedTrayStickerId,
                    activeFrame = activeStickerFrame,
                    activeBorderColorHex = activeStickerBorderColorHex,
                    isImporting = isImportingSticker,
                    onAddClick = onAddStickerClick,
                    onSelectTraySticker = onSelectTraySticker,
                    onStickerPreviewClick = onStickerPreviewClick,
                    onRemoveClick = onRemoveTraySticker,
                    onFrameSelected = onTrayStickerFrameSelected,
                    onBorderColorSelected = onTrayStickerBorderColorSelected,
                    onStartStickerDrag = onStartStickerDrag,
                    onUpdateStickerDrag = onUpdateStickerDrag,
                    onEndStickerDrag = onEndStickerDrag,
                    onCancelStickerDrag = onCancelStickerDrag,
                    getCachedStickerBitmap = getCachedStickerBitmap,
                    loadStickerBitmap = loadStickerBitmap
                )

                UpdateTextTab.BACKGROUND -> BackgroundOptionsSection(
                    selectedColorHex = backgroundColorHex,
                    onColorSelected = onBackgroundColorSelected
                )
            }
        }
    }
}
