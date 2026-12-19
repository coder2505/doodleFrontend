package com.example.doodlefrontend.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class CanvasElement(
    val id: String = UUID.randomUUID().toString(),
    val type: ElementType,
    val transform: Transform = Transform(),
    val text: TextPayload? = null,
    val sticker: StickerPayload? = null,
    val doodle: DoodlePayload? = null
)

enum class ElementType { TEXT, STICKER, DOODLE, UNKNOWN }

data class Transform(
    val x: Float = 0.5f,          // Center X from canvas top-left, normalized [0f..1f]
    val y: Float = 0.5f,          // Center Y from canvas top-left, normalized [0f..1f]
    val scale: Float = 1.0f,      // Scale multiplier around (x, y)
    val rotationDeg: Float = 0f   // Clockwise degrees around (x, y)
)

data class TextPayload(
    val content: String,
    val font: DoodleFont = DoodleFont.DEFAULT,
    val colorHex: String = "#000000",
    val sizeFraction: Float = TextSizePreset.M.sizeFraction,
    val maxWidthFraction: Float = 0.85f,
    val alignment: String = "CENTER"
)

enum class StickerFrame(val displayName: String) {
    SQUARE("Square"),
    CIRCLE("Circle"),
    STAR("Star"),
    WAVY_CIRCLE("Wavy")
}

data class StickerPayload(
    val assetId: String,          // Hash/UUID matching filesDir/doodle_assets/{assetId}.webp
    val remoteUrl: String? = null,// Reserved for future sync
    val aspectRatio: Float,       // width / height
    val baseWidthFraction: Float = 0.45f,
    val cornerRadiusFraction: Float = 0.08f,
    val frame: StickerFrame = StickerFrame.SQUARE,
    val borderColorHex: String = DEFAULT_BORDER_COLOR,
    val borderWidthFraction: Float = DEFAULT_BORDER_WIDTH_FRACTION,
    val imageOffsetX: Float = 0f,
    val imageOffsetY: Float = 0f,
    val imageScale: Float = 1f
) {
    @Suppress("USELESS_ELVIS")
    fun resolvedFrame(): StickerFrame = frame ?: StickerFrame.SQUARE

    @Suppress("USELESS_ELVIS")
    fun resolvedBorderColorHex(): String? = resolveStickerBorderColor(borderColorHex)

    fun resolvedBorderWidthFraction(): Float =
        borderWidthFraction.takeIf { it.isFinite() && it > 0f } ?: DEFAULT_BORDER_WIDTH_FRACTION

    fun resolvedImageScale(): Float =
        imageScale.takeIf { it.isFinite() && it >= 1f } ?: 1f

    companion object {
        const val NO_BORDER = "NONE"
        const val DEFAULT_BORDER_COLOR = "#000000"
        const val DEFAULT_BORDER_WIDTH_FRACTION = 0.035f
    }
}

data class StickerTrayItem(
    val id: String = UUID.randomUUID().toString(),
    val assetId: String,
    val aspectRatio: Float,
    val frame: StickerFrame = StickerFrame.SQUARE,
    val borderColorHex: String = StickerPayload.DEFAULT_BORDER_COLOR,
    val imageOffsetX: Float = 0f,
    val imageOffsetY: Float = 0f,
    val imageScale: Float = 1f
) {
    @Suppress("USELESS_ELVIS")
    fun resolvedFrame(): StickerFrame = frame ?: StickerFrame.SQUARE

    @Suppress("USELESS_ELVIS")
    fun resolvedBorderColorHex(): String? = resolveStickerBorderColor(borderColorHex)

    fun resolvedImageScale(): Float =
        imageScale.takeIf { it.isFinite() && it >= 1f } ?: 1f
}

private fun resolveStickerBorderColor(raw: String?): String? {
    if (raw == null) return StickerPayload.DEFAULT_BORDER_COLOR
    if (raw.equals(StickerPayload.NO_BORDER, ignoreCase = true) || raw.isBlank()) return null
    return EditorStateReducer.normalizeColorToHex(raw, fallback = StickerPayload.DEFAULT_BORDER_COLOR)
}

enum class TextSizePreset(val key: String, val sizeFraction: Float) {
    S("S", 0.08f),
    M("M", 0.13f),
    L("L", 0.18f),
    XL("XL", 0.26f);

    companion object {
        fun fromKey(key: String?): TextSizePreset =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: M

        fun nearestKey(sizeFraction: Float): String =
            entries.minByOrNull { abs(it.sizeFraction - sizeFraction) }?.key ?: M.key
    }
}

data class DoodlePoint(
    val x: Float,
    val y: Float
)

enum class DoodleBrushSize(val key: String, val widthFraction: Float) {
    S("S", 0.014f),
    M("M", 0.028f),
    L("L", 0.048f),
    XL("XL", 0.075f)
}

data class DoodleStroke(
    val points: List<DoodlePoint>,
    val colorHex: String = "#000000",
    val strokeWidthFraction: Float = DoodleBrushSize.M.widthFraction
)

data class DoodlePayload(
    val strokes: List<DoodleStroke> = emptyList(),
    val baseWidthFraction: Float = DEFAULT_BASE_WIDTH_FRACTION
) {
    companion object {
        const val DEFAULT_BASE_WIDTH_FRACTION = 0.55f
    }
}

data class EditorUiState(
    val backgroundColor: String = "#FFFFFF",
    val elements: List<CanvasElement> = emptyList(),
    val stickerTray: List<StickerTrayItem> = emptyList(),
    val selectedTrayStickerId: String? = null,
    val activeStickerFrame: StickerFrame = StickerFrame.SQUARE,
    val activeStickerBorderColorHex: String = StickerPayload.DEFAULT_BORDER_COLOR,
    val activeElementId: String? = null,
    val editingTextId: String? = null,
    val editingStickerId: String? = null,
    val editingDoodleId: String? = null,
    val doodleUndoStack: List<List<DoodleStroke>> = emptyList()
)


object EditorStateReducer {
    const val MAX_STICKERS = 3
    const val MIN_SCALE = 0.25f
    const val MAX_SCALE = 5.0f
    const val TRASH_Y_THRESHOLD = 0.88f
    const val MIN_DOODLE_FRAME_FRACTION = 0.10f
    private const val MAX_DOODLE_UNDO_STEPS = 50

    fun seedFromRoom(room: UserRoomEntity?): EditorUiState {
        if (room == null) return EditorUiState()
        return EditorUiState(
            backgroundColor = normalizeColorToHex(room.backgroundColor, fallback = "#FFFFFF"),
            elements = emptyList()
        )
    }

    fun setActiveElement(state: EditorUiState, id: String): EditorUiState {
        // Prevent a second finger touching another element mid-pinch from hijacking focus.
        if (state.activeElementId != null) return state
        val target = state.elements.firstOrNull { it.id == id } ?: return state
        val reordered = state.elements.filterNot { it.id == id } + target
        return state.copy(
            elements = reordered,
            activeElementId = id
        )
    }

    fun transformActive(
        state: EditorUiState,
        dxNorm: Float,
        dyNorm: Float,
        zoom: Float,
        rotationDegDelta: Float
    ): EditorUiState {
        val activeId = state.activeElementId ?: return state
        val safeDx = dxNorm.takeIf { it.isFinite() } ?: 0f
        val safeDy = dyNorm.takeIf { it.isFinite() } ?: 0f
        val safeZoom = zoom.takeIf { it.isFinite() && it > 0f } ?: 1f
        val safeRot = rotationDegDelta.takeIf { it.isFinite() } ?: 0f

        val updated = state.elements.map { element ->
            if (element.id != activeId) {
                element
            } else {
                val t = element.transform
                element.copy(
                    transform = t.copy(
                        x = (t.x + safeDx).coerceIn(0f, 1f),
                        y = (t.y + safeDy).coerceIn(0f, 1f),
                        scale = (t.scale * safeZoom).coerceIn(MIN_SCALE, MAX_SCALE),
                        rotationDeg = normalizeDegrees(t.rotationDeg + safeRot)
                    )
                )
            }
        }
        val movesDoodle = state.elements.any { it.id == activeId && it.type == ElementType.DOODLE }
        return state.copy(
            elements = updated,
            doodleUndoStack = if (movesDoodle) emptyList() else state.doodleUndoStack
        )
    }

    fun finishGesture(
        state: EditorUiState,
        isCleanTap: Boolean,
        dropInTrash: Boolean = false
    ): EditorUiState {
        val activeId = state.activeElementId ?: return state
        val active = state.elements.firstOrNull { it.id == activeId }
            ?: return state.copy(activeElementId = null)

        if (isCleanTap) {
            return when (active.type) {
                ElementType.TEXT -> state.copy(activeElementId = null, editingTextId = activeId)
                ElementType.STICKER -> state.copy(activeElementId = null, editingStickerId = activeId)
                ElementType.DOODLE -> state.copy(activeElementId = null, editingDoodleId = activeId)
                ElementType.UNKNOWN -> state.copy(activeElementId = null)
            }
        }

        if (dropInTrash || active.transform.y > TRASH_Y_THRESHOLD) {
            return state.copy(
                elements = state.elements.filterNot { it.id == activeId },
                activeElementId = null
            )
        }

        return state.copy(activeElementId = null)
    }

    fun addTextElement(
        state: EditorUiState,
        xNorm: Float = 0.5f,
        yNorm: Float = 0.5f
    ): EditorUiState {
        val element = CanvasElement(
            type = ElementType.TEXT,
            transform = Transform(
                x = xNorm.coerceIn(0f, 1f),
                y = yNorm.coerceIn(0f, 1f)
            ),
            text = TextPayload(content = "")
        )
        return state.copy(
            elements = state.elements + element,
            activeElementId = null,
            editingTextId = element.id
        )
    }

    fun openDoodle(
        state: EditorUiState,
        xNorm: Float = 0.5f,
        yNorm: Float = 0.5f
    ): EditorUiState {
        state.elements.lastOrNull { it.type == ElementType.DOODLE }?.let { existing ->
            return startEditingDoodle(state, existing.id)
        }
        val element = CanvasElement(
            type = ElementType.DOODLE,
            transform = Transform(
                x = xNorm.coerceIn(0f, 1f),
                y = yNorm.coerceIn(0f, 1f)
            ),
            doodle = DoodlePayload()
        )
        return state.copy(
            elements = state.elements + element,
            activeElementId = null,
            editingDoodleId = element.id,
            doodleUndoStack = emptyList()
        )
    }

    fun startEditingDoodle(state: EditorUiState, id: String): EditorUiState {
        val target = state.elements.firstOrNull { it.id == id && it.type == ElementType.DOODLE }
            ?: return state
        val reordered = state.elements.filterNot { it.id == id } + target
        return state.copy(
            elements = reordered,
            activeElementId = null,
            editingDoodleId = id
        )
    }

    /**
     * Maps a [ElementType.DOODLE] element's strokes from element-local `[0..1]` space into
     * normalized `[0..1]` canvas coordinates using its transform and [DoodlePayload.baseWidthFraction].
     */
    fun toCanvasSpaceStrokes(element: CanvasElement): List<DoodleStroke> {
        val doodle = element.doodle ?: return emptyList()
        if (doodle.strokes.isEmpty()) return emptyList()
        val frameScale = doodle.baseWidthFraction * element.transform.scale
        if (!frameScale.isFinite() || frameScale <= 0f) return emptyList()

        val rad = Math.toRadians(element.transform.rotationDeg.toDouble())
        val cosRot = cos(rad).toFloat()
        val sinRot = sin(rad).toFloat()
        val tx = element.transform.x
        val ty = element.transform.y

        return doodle.strokes.map { stroke ->
            val mappedPoints = stroke.points.map { point ->
                val dx = (point.x - 0.5f) * frameScale
                val dy = (point.y - 0.5f) * frameScale
                DoodlePoint(
                    x = tx + (dx * cosRot - dy * sinRot),
                    y = ty + (dx * sinRot + dy * cosRot)
                )
            }
            stroke.copy(
                points = mappedPoints,
                strokeWidthFraction = (stroke.strokeWidthFraction * frameScale).coerceAtLeast(0.001f)
            )
        }
    }

    /**
     * Fits normalized canvas-space strokes into a tight axis-aligned square [DoodlePayload]
     * and matching centered [Transform] so strokes render at the exact drawn location and width.
     */
    fun fitDoodleToCanvasStrokes(canvasStrokes: List<DoodleStroke>): Pair<Transform, DoodlePayload> {
        if (canvasStrokes.isEmpty()) {
            return Transform(x = 0.5f, y = 0.5f, scale = 1f, rotationDeg = 0f) to DoodlePayload()
        }

        var minX = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        canvasStrokes.forEach { stroke ->
            val halfStroke = stroke.strokeWidthFraction / 2f
            stroke.points.forEach { point ->
                minX = min(minX, point.x - halfStroke)
                maxX = max(maxX, point.x + halfStroke)
                minY = min(minY, point.y - halfStroke)
                maxY = max(maxY, point.y + halfStroke)
            }
        }

        if (!minX.isFinite() || !maxX.isFinite() || !minY.isFinite() || !maxY.isFinite()) {
            return Transform(x = 0.5f, y = 0.5f, scale = 1f, rotationDeg = 0f) to DoodlePayload()
        }

        val centerX = (minX + maxX) / 2f
        val centerY = (minY + maxY) / 2f
        val frameSide = max(maxX - minX, maxY - minY).coerceAtLeast(MIN_DOODLE_FRAME_FRACTION)

        val fittedStrokes = canvasStrokes.map { stroke ->
            stroke.copy(
                points = stroke.points.map { point ->
                    DoodlePoint(
                        x = (point.x - centerX) / frameSide + 0.5f,
                        y = (point.y - centerY) / frameSide + 0.5f
                    )
                },
                strokeWidthFraction = (stroke.strokeWidthFraction / frameSide).coerceAtLeast(0.001f)
            )
        }

        return Transform(
            x = centerX,
            y = centerY,
            scale = 1f,
            rotationDeg = 0f
        ) to DoodlePayload(
            strokes = fittedStrokes,
            baseWidthFraction = frameSide
        )
    }

    private fun editingDoodleCanvasStrokes(state: EditorUiState): List<DoodleStroke> =
        state.elements.firstOrNull { it.id == state.editingDoodleId }
            ?.let { toCanvasSpaceStrokes(it) }
            .orEmpty()

    private fun setEditingDoodleCanvasStrokes(
        state: EditorUiState,
        canvasStrokes: List<DoodleStroke>,
        undoStack: List<List<DoodleStroke>>
    ): EditorUiState {
        val editingId = state.editingDoodleId ?: return state
        val updated = state.elements.map { element ->
            if (element.id == editingId && element.doodle != null) {
                val (fittedTransform, fittedPayload) = fitDoodleToCanvasStrokes(canvasStrokes)
                element.copy(
                    transform = fittedTransform,
                    doodle = fittedPayload
                )
            } else {
                element
            }
        }
        return state.copy(elements = updated, doodleUndoStack = undoStack)
    }

    fun replaceDoodleStrokes(state: EditorUiState, canvasStrokes: List<DoodleStroke>): EditorUiState {
        val current = editingDoodleCanvasStrokes(state)
        if (current == canvasStrokes) return state
        return setEditingDoodleCanvasStrokes(
            state = state,
            canvasStrokes = canvasStrokes,
            undoStack = (state.doodleUndoStack + listOf(current)).takeLast(MAX_DOODLE_UNDO_STEPS)
        )
    }

    fun addDoodleStroke(state: EditorUiState, stroke: DoodleStroke): EditorUiState {
        if (stroke.points.isEmpty()) return state
        return replaceDoodleStrokes(state, editingDoodleCanvasStrokes(state) + stroke)
    }

    fun undoDoodleStroke(state: EditorUiState): EditorUiState {
        val previous = state.doodleUndoStack.lastOrNull() ?: return state
        return setEditingDoodleCanvasStrokes(
            state = state,
            canvasStrokes = previous,
            undoStack = state.doodleUndoStack.dropLast(1)
        )
    }

    fun clearDoodleStrokes(state: EditorUiState): EditorUiState =
        replaceDoodleStrokes(state, emptyList())

    fun finishEditingDoodle(state: EditorUiState): EditorUiState {
        val editingId = state.editingDoodleId ?: return state
        val filtered = state.elements.filterNot { element ->
            element.id == editingId && (element.doodle?.strokes?.isEmpty() != false)
        }
        return state.copy(
            elements = filtered,
            editingDoodleId = null
        )
    }

    fun startEditingText(state: EditorUiState, id: String): EditorUiState {
        val target = state.elements.firstOrNull { it.id == id && it.type == ElementType.TEXT }
            ?: return state
        val reordered = state.elements.filterNot { it.id == id } + target
        return state.copy(
            elements = reordered,
            activeElementId = null,
            editingTextId = id
        )
    }

    fun updateEditingText(
        state: EditorUiState,
        transform: (TextPayload) -> TextPayload
    ): EditorUiState {
        val editingId = state.editingTextId ?: return state
        val updated = state.elements.map { element ->
            if (element.id == editingId && element.text != null) {
                element.copy(text = transform(element.text))
            } else {
                element
            }
        }
        return state.copy(elements = updated)
    }

    fun finishEditingText(state: EditorUiState): EditorUiState {
        val editingId = state.editingTextId ?: return state
        val filtered = state.elements.filterNot { element ->
            element.id == editingId && (element.text?.content?.isBlank() != false)
        }
        return state.copy(
            elements = filtered,
            editingTextId = null
        )
    }

    fun canAddStickerToTray(state: EditorUiState): Boolean =
        state.stickerTray.size < MAX_STICKERS

    fun addStickerToTray(
        state: EditorUiState,
        assetId: String,
        aspectRatio: Float
    ): EditorUiState {
        if (!canAddStickerToTray(state)) return state
        val item = StickerTrayItem(
            assetId = assetId,
            aspectRatio = aspectRatio,
            frame = state.activeStickerFrame,
            borderColorHex = state.activeStickerBorderColorHex
        )
        return state.copy(
            stickerTray = state.stickerTray + item,
            selectedTrayStickerId = item.id
        )
    }

    fun selectTraySticker(state: EditorUiState, trayItemId: String): EditorUiState {
        val target = state.stickerTray.firstOrNull { it.id == trayItemId } ?: return state
        return state.copy(
            selectedTrayStickerId = target.id,
            activeStickerFrame = target.resolvedFrame(),
            activeStickerBorderColorHex = target.borderColorHex
        )
    }

    fun updateTraySticker(
        state: EditorUiState,
        targetTrayItemId: String? = null,
        transform: (StickerTrayItem) -> StickerTrayItem
    ): EditorUiState {
        val resolvedTargetId = targetTrayItemId?.takeIf { id -> state.stickerTray.any { it.id == id } }
            ?: state.selectedTrayStickerId?.takeIf { id -> state.stickerTray.any { it.id == id } }
            ?: state.stickerTray.lastOrNull()?.id
            ?: return state

        var nextFrame = state.activeStickerFrame
        var nextBorder = state.activeStickerBorderColorHex
        val updatedTray = state.stickerTray.map { item ->
            if (item.id != resolvedTargetId) {
                item
            } else {
                transform(item).also { updated ->
                    nextFrame = updated.resolvedFrame()
                    nextBorder = updated.borderColorHex
                }
            }
        }
        return state.copy(
            stickerTray = updatedTray,
            selectedTrayStickerId = resolvedTargetId,
            activeStickerFrame = nextFrame,
            activeStickerBorderColorHex = nextBorder
        )
    }

    fun setActiveStickerStyle(
        state: EditorUiState,
        frame: StickerFrame? = null,
        borderColorHex: String? = null
    ): EditorUiState {
        val nextFrame = frame ?: state.activeStickerFrame
        val nextBorder = borderColorHex ?: state.activeStickerBorderColorHex
        val updated = state.copy(
            activeStickerFrame = nextFrame,
            activeStickerBorderColorHex = nextBorder
        )
        return updateTraySticker(updated) { item ->
            item.copy(frame = nextFrame, borderColorHex = nextBorder)
        }
    }

    fun removeStickerFromTray(state: EditorUiState, trayItemId: String): EditorUiState {
        val remaining = state.stickerTray.filterNot { it.id == trayItemId }
        val nextSelectedId = if (state.selectedTrayStickerId == trayItemId ||
            remaining.none { it.id == state.selectedTrayStickerId }
        ) {
            remaining.lastOrNull()?.id
        } else {
            state.selectedTrayStickerId
        }
        val selectedItem = remaining.firstOrNull { it.id == nextSelectedId }
        return state.copy(
            stickerTray = remaining,
            selectedTrayStickerId = nextSelectedId,
            activeStickerFrame = selectedItem?.resolvedFrame() ?: state.activeStickerFrame,
            activeStickerBorderColorHex = selectedItem?.borderColorHex ?: state.activeStickerBorderColorHex
        )
    }

    fun updateEditingSticker(
        state: EditorUiState,
        transform: (StickerPayload) -> StickerPayload
    ): EditorUiState {
        val editingId = state.editingStickerId ?: return state
        val updated = state.elements.map { element ->
            if (element.id == editingId && element.sticker != null) {
                element.copy(sticker = transform(element.sticker))
            } else {
                element
            }
        }
        return state.copy(elements = updated)
    }

    fun finishEditingSticker(state: EditorUiState): EditorUiState =
        state.copy(editingStickerId = null)

    fun canAddSticker(state: EditorUiState): Boolean =
        state.elements.count { it.type == ElementType.STICKER } < MAX_STICKERS

    fun addStickerElement(
        state: EditorUiState,
        sticker: StickerPayload,
        xNorm: Float = 0.5f,
        yNorm: Float = 0.5f
    ): EditorUiState {
        if (!canAddSticker(state)) return state
        val element = CanvasElement(
            type = ElementType.STICKER,
            transform = Transform(
                x = xNorm.coerceIn(0f, 1f),
                y = yNorm.coerceIn(0f, 1f)
            ),
            sticker = sticker
        )
        return state.copy(
            elements = state.elements + element,
            activeElementId = null
        )
    }

    fun removeElement(state: EditorUiState, id: String): EditorUiState =
        state.copy(
            elements = state.elements.filterNot { it.id == id },
            activeElementId = state.activeElementId?.takeUnless { it == id },
            editingTextId = state.editingTextId?.takeUnless { it == id },
            editingStickerId = state.editingStickerId?.takeUnless { it == id },
            editingDoodleId = state.editingDoodleId?.takeUnless { it == id }
        )

    fun bringToFront(state: EditorUiState, id: String): EditorUiState {
        val target = state.elements.firstOrNull { it.id == id } ?: return state
        return state.copy(elements = state.elements.filterNot { it.id == id } + target)
    }

    fun setBackgroundColor(state: EditorUiState, rawColor: String): EditorUiState =
        state.copy(backgroundColor = normalizeColorToHex(rawColor, fallback = state.backgroundColor))

    fun colorToHex(color: Color): String = argbIntToHex(color.toArgb())

    fun normalizeColorToHex(rawColor: String?, fallback: String = "#FFFFFF"): String {
        val trimmed = rawColor?.trim()?.takeIf { it.isNotEmpty() } ?: return fallback
        trimmed.toIntOrNull()?.let { return argbIntToHex(it) }

        if (!trimmed.startsWith("#")) return fallback
        val hexBody = trimmed.substring(1)
        return when (hexBody.length) {
            6 -> if (hexBody.all { it.isHexDigit() }) "#${hexBody.uppercase()}" else fallback
            8 -> {
                if (!hexBody.all { it.isHexDigit() }) {
                    fallback
                } else if (hexBody.substring(0, 2).equals("FF", ignoreCase = true)) {
                    "#${hexBody.substring(2).uppercase()}"
                } else {
                    "#${hexBody.uppercase()}"
                }
            }
            else -> fallback
        }
    }

    private fun argbIntToHex(argb: Int): String {
        val alpha = (argb ushr 24) and 0xFF
        return if (alpha == 0xFF) {
            String.format(Locale.US, "#%06X", argb and 0xFFFFFF)
        } else {
            String.format(Locale.US, "#%08X", argb)
        }
    }

    private fun normalizeDegrees(deg: Float): Float {
        val mod = deg % 360f
        return if (mod < 0f) mod + 360f else mod
    }

    private fun Char.isHexDigit(): Boolean =
        this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
}
