package com.example.doodlefrontend.viewmodels

import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.configurations.RoomConverters
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.EditorStateReducer
import com.example.doodlefrontend.model.EditorUiState
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.model.StickerFrame
import com.example.doodlefrontend.model.StickerPayload
import com.example.doodlefrontend.model.StickerTrayItem
import com.example.doodlefrontend.model.TextSizePreset
import com.example.doodlefrontend.model.UserRoomEntity
import com.example.doodlefrontend.renderer.StickerAssetStore
import com.example.doodlefrontend.repository.RoomRepository
import com.example.doodlefrontend.repository.UpdateNameRepo
import com.example.doodlefrontend.views.HomeScreen.HomeScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class UpdateTextViewModel @Inject constructor(
    private val roomRepository: RoomRepository,
    private val updateNameRepo: UpdateNameRepo,
    private val stickerAssetStore: StickerAssetStore
) : ViewModel() {

    val sharedFlowUpdateName = MutableSharedFlow<HomeScreen>(extraBufferCapacity = 1)
    private val _isUpdating = MutableStateFlow(false)
    val isUpdating: StateFlow<Boolean> = _isUpdating.asStateFlow()

    val activeRoom: StateFlow<UserRoomEntity?> = roomRepository.observeActiveRoom()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _editorState = MutableStateFlow(EditorUiState())
    val editorState: StateFlow<EditorUiState> = _editorState.asStateFlow()

    private val _isImportingSticker = MutableStateFlow(false)
    val isImportingSticker: StateFlow<Boolean> = _isImportingSticker.asStateFlow()

    private var seededRoomCode: Long? = null
    private var hasLocalEdits: Boolean = false

    init {
        viewModelScope.launch {
            roomRepository.observeActiveRoom().collect { room ->
                if (room != null && (seededRoomCode != room.roomCode || !hasLocalEdits)) {
                    seededRoomCode = room.roomCode
                    hasLocalEdits = false
                    _editorState.value = EditorStateReducer.seedFromRoom(room)
                }
            }
        }
    }

    fun setActiveElement(id: String) {
        _editorState.update { EditorStateReducer.setActiveElement(it, id) }
    }

    fun transformActive(dxNorm: Float, dyNorm: Float, zoom: Float, rotationDegDelta: Float) {
        if (_editorState.value.activeElementId == null) return
        hasLocalEdits = true
        _editorState.update {
            EditorStateReducer.transformActive(it, dxNorm, dyNorm, zoom, rotationDegDelta)
        }
    }

    fun finishGesture(isCleanTap: Boolean, dropInTrash: Boolean = false) {
        if (_editorState.value.activeElementId == null) return
        if (!isCleanTap) {
            hasLocalEdits = true
        }
        _editorState.update { EditorStateReducer.finishGesture(it, isCleanTap, dropInTrash) }
    }

    fun addTextElement() {
        hasLocalEdits = true
        _editorState.update { EditorStateReducer.addTextElement(it) }
    }

    fun startEditingText(id: String) {
        _editorState.update { EditorStateReducer.startEditingText(it, id) }
    }

    fun updateEditingTextContent(content: String) {
        hasLocalEdits = true
        _editorState.update { state ->
            EditorStateReducer.updateEditingText(state) { it.copy(content = content) }
        }
    }

    fun updateEditingTextFont(font: DoodleFont) {
        hasLocalEdits = true
        _editorState.update { state ->
            EditorStateReducer.updateEditingText(state) { it.copy(font = font) }
        }
    }

    fun updateEditingTextSize(sizeKey: String) {
        hasLocalEdits = true
        val fraction = TextSizePreset.fromKey(sizeKey).sizeFraction
        _editorState.update { state ->
            EditorStateReducer.updateEditingText(state) { it.copy(sizeFraction = fraction) }
        }
    }

    fun updateEditingTextColor(colorHex: String) {
        hasLocalEdits = true
        val normalized = EditorStateReducer.normalizeColorToHex(colorHex, fallback = "#000000")
        _editorState.update { state ->
            EditorStateReducer.updateEditingText(state) { it.copy(colorHex = normalized) }
        }
    }

    fun finishEditingText() {
        _editorState.update { EditorStateReducer.finishEditingText(it) }
    }

    fun setBackgroundColor(colorHex: String) {
        hasLocalEdits = true
        _editorState.update { EditorStateReducer.setBackgroundColor(it, colorHex) }
    }

    fun importSticker(uri: Uri) {
        if (_isImportingSticker.value) return
        if (!EditorStateReducer.canAddStickerToTray(_editorState.value)) {
            sharedFlowUpdateName.tryEmit(
                HomeScreen.ShowSnackBar("Maximum ${EditorStateReducer.MAX_STICKERS} stickers in row")
            )
            return
        }
        viewModelScope.launch {
            _isImportingSticker.value = true
            try {
                val imported = withContext(Dispatchers.IO) {
                    stickerAssetStore.importFromUri(uri)
                }
                if (imported == null) {
                    sharedFlowUpdateName.emit(HomeScreen.ShowSnackBar("Could not import image"))
                    return@launch
                }
                hasLocalEdits = true
                _editorState.update { state ->
                    EditorStateReducer.addStickerToTray(
                        state = state,
                        assetId = imported.assetId,
                        aspectRatio = imported.aspectRatio
                    )
                }
            } finally {
                _isImportingSticker.value = false
            }
        }
    }

    fun removeTraySticker(trayItemId: String) {
        hasLocalEdits = true
        _editorState.update { EditorStateReducer.removeStickerFromTray(it, trayItemId) }
    }

    fun selectTraySticker(trayItemId: String) {
        _editorState.update { EditorStateReducer.selectTraySticker(it, trayItemId) }
    }

    fun updateTrayStickerFrame(frame: StickerFrame, trayItemId: String? = null) {
        hasLocalEdits = true
        _editorState.update { state ->
            if (trayItemId != null) {
                EditorStateReducer.updateTraySticker(state, trayItemId) { it.copy(frame = frame) }
            } else {
                EditorStateReducer.setActiveStickerStyle(state, frame = frame)
            }
        }
    }

    fun updateTrayStickerBorderColor(colorHex: String, trayItemId: String? = null) {
        hasLocalEdits = true
        val normalized = if (colorHex == StickerPayload.NO_BORDER) {
            StickerPayload.NO_BORDER
        } else {
            EditorStateReducer.normalizeColorToHex(colorHex, fallback = StickerPayload.DEFAULT_BORDER_COLOR)
        }
        _editorState.update { state ->
            if (trayItemId != null) {
                EditorStateReducer.updateTraySticker(state, trayItemId) { it.copy(borderColorHex = normalized) }
            } else {
                EditorStateReducer.setActiveStickerStyle(state, borderColorHex = normalized)
            }
        }
    }

    fun updateTrayStickerCrop(trayItemId: String, offsetX: Float, offsetY: Float, scale: Float) {
        hasLocalEdits = true
        _editorState.update { state ->
            EditorStateReducer.updateTraySticker(state, trayItemId) {
                it.copy(imageOffsetX = offsetX, imageOffsetY = offsetY, imageScale = scale)
            }
        }
    }

    fun updateEditingSticker(transform: (StickerPayload) -> StickerPayload) {
        hasLocalEdits = true
        _editorState.update { EditorStateReducer.updateEditingSticker(it, transform) }
    }

    fun finishEditingSticker() {
        _editorState.update { EditorStateReducer.finishEditingSticker(it) }
    }

    fun deleteEditingSticker() {
        val editingId = _editorState.value.editingStickerId ?: return
        hasLocalEdits = true
        _editorState.update { EditorStateReducer.removeElement(it, editingId) }
    }

    fun dropStickerOnCanvas(trayItem: StickerTrayItem, xNorm: Float, yNorm: Float) {
        if (!EditorStateReducer.canAddSticker(_editorState.value)) {
            sharedFlowUpdateName.tryEmit(
                HomeScreen.ShowSnackBar("Maximum ${EditorStateReducer.MAX_STICKERS} stickers on doodle")
            )
            return
        }
        hasLocalEdits = true
        _editorState.update { state ->
            EditorStateReducer.addStickerElement(
                state = state,
                sticker = StickerPayload(
                    assetId = trayItem.assetId,
                    aspectRatio = trayItem.aspectRatio,
                    frame = trayItem.resolvedFrame(),
                    borderColorHex = trayItem.borderColorHex,
                    imageOffsetX = trayItem.imageOffsetX,
                    imageOffsetY = trayItem.imageOffsetY,
                    imageScale = trayItem.resolvedImageScale()
                ),
                xNorm = xNorm,
                yNorm = yNorm
            )
        }
    }

    fun getCachedStickerBitmap(assetId: String): ImageBitmap? =
        stickerAssetStore.getCachedComposeBitmap(assetId)

    suspend fun loadStickerBitmap(assetId: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            stickerAssetStore.loadComposeBitmap(assetId)
        }

    fun discardUnsavedEdits() {
        if (!hasLocalEdits) return
        hasLocalEdits = false
        viewModelScope.launch {
            val room = roomRepository.getActiveRoom() ?: activeRoom.value ?: return@launch
            seededRoomCode = room.roomCode
            _editorState.value = EditorStateReducer.seedFromRoom(room)
        }
    }

    fun saveScene() {
        if (_isUpdating.value) return

        viewModelScope.launch {
            val cleanState = EditorStateReducer.finishEditingText(_editorState.value)
            _editorState.value = cleanState
            val roomCode = activeRoom.value?.roomCode ?: roomRepository.getActiveRoom()?.roomCode
            if (roomCode == null) {
                sharedFlowUpdateName.emit(HomeScreen.ShowSnackBar("No active room selected"))
                return@launch
            }

            val textElements = cleanState.elements.filter {
                it.type == ElementType.TEXT && it.text != null
            }
            val normalizedBg = EditorStateReducer.normalizeColorToHex(
                cleanState.backgroundColor,
                fallback = "#FFFFFF"
            )
            val elementsJson = RoomConverters.fromElements(textElements)

            _isUpdating.value = true
            sharedFlowUpdateName.emit(HomeScreen.Sending)
            try {
                val resp = updateNameRepo.uploadScene(
                    backgroundColor = normalizedBg,
                    elementsJson = elementsJson,
                    roomCode = roomCode
                )
                if (resp.isSuccessful) {
                    roomRepository.updateActiveRoomScene(
                        backgroundColor = normalizedBg,
                        elements = textElements
                    )
                    hasLocalEdits = false
                    sharedFlowUpdateName.emit(HomeScreen.Success)
                } else {
                    val errorBody = resp.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    Log.e("POST failed", "saveScene: $errorBody")
                    sharedFlowUpdateName.emit(
                        HomeScreen.ShowSnackBar(
                            errorBody ?: "Failed to update doodle (${resp.code()})"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("POST failed", "saveScene exception", e)
                sharedFlowUpdateName.emit(
                    HomeScreen.ShowSnackBar(e.localizedMessage ?: "Network error while updating")
                )
            } finally {
                _isUpdating.value = false
            }
        }
    }
}
