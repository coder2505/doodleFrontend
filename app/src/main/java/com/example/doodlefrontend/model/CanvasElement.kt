package com.example.doodlefrontend.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class CanvasElement(
    val id: String = UUID.randomUUID().toString(),
    val type: ElementType,
    val transform: Transform = Transform(),
    val text: TextPayload? = null,
    val sticker: StickerPayload? = null
)

enum class ElementType { TEXT, STICKER, UNKNOWN }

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

data class StickerPayload(
    val assetId: String,          // Hash/UUID matching filesDir/doodle_assets/{assetId}.webp
    val remoteUrl: String? = null,// Reserved for future sync
    val aspectRatio: Float,       // width / height
    val baseWidthFraction: Float = 0.45f,
    val cornerRadiusFraction: Float = 0.08f
)

data class StickerTrayItem(
    val id: String = UUID.randomUUID().toString(),
    val assetId: String,
    val aspectRatio: Float
)

enum class TextSizePreset(val key: String, val sizeFraction: Float) {
    S("S", 0.06f),
    M("M", 0.10f),
    L("L", 0.15f),
    XL("XL", 0.22f);

    companion object {
        fun fromKey(key: String?): TextSizePreset =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: M

        fun nearestKey(sizeFraction: Float): String =
            entries.minByOrNull { abs(it.sizeFraction - sizeFraction) }?.key ?: M.key
    }
}

data class EditorUiState(
    val backgroundColor: String = "#FFFFFF",
    val elements: List<CanvasElement> = emptyList(),
    val stickerTray: List<StickerTrayItem> = emptyList(),
    val activeElementId: String? = null,
    val editingTextId: String? = null
)


object EditorStateReducer {
    const val MAX_STICKERS = 3
    const val MIN_SCALE = 0.25f
    const val MAX_SCALE = 5.0f
    const val TRASH_Y_THRESHOLD = 0.88f

    fun seedFromRoom(room: UserRoomEntity?): EditorUiState {
        if (room == null) return EditorUiState()
        val backgroundHex = normalizeColorToHex(room.color, fallback = "#FFFFFF")
        val initialElements = if (room.text.isNotBlank()) {
            listOf(
                CanvasElement(
                    type = ElementType.TEXT,
                    transform = Transform(x = 0.5f, y = 0.5f, scale = 1.0f, rotationDeg = 0f),
                    text = TextPayload(
                        content = room.text,
                        font = room.font,
                        colorHex = "#000000",
                        sizeFraction = TextSizePreset.fromKey(room.size).sizeFraction
                    )
                )
            )
        } else {
            emptyList()
        }
        return EditorUiState(
            backgroundColor = backgroundHex,
            elements = initialElements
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
        return state.copy(elements = updated)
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
            return if (active.type == ElementType.TEXT) {
                state.copy(activeElementId = null, editingTextId = activeId)
            } else {
                state.copy(activeElementId = null)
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

    fun addTextElement(state: EditorUiState): EditorUiState {
        val element = CanvasElement(
            type = ElementType.TEXT,
            transform = Transform(x = 0.5f, y = 0.5f),
            text = TextPayload(content = "")
        )
        return state.copy(
            elements = state.elements + element,
            activeElementId = null,
            editingTextId = element.id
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
        val item = StickerTrayItem(assetId = assetId, aspectRatio = aspectRatio)
        return state.copy(stickerTray = state.stickerTray + item)
    }

    fun removeStickerFromTray(state: EditorUiState, trayItemId: String): EditorUiState =
        state.copy(stickerTray = state.stickerTray.filterNot { it.id == trayItemId })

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
            editingTextId = state.editingTextId?.takeUnless { it == id }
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
