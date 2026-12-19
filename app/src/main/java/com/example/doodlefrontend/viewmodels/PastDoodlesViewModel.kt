package com.example.doodlefrontend.viewmodels

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.model.PastDoodleEntity
import com.example.doodlefrontend.renderer.DoodleImageCache
import com.example.doodlefrontend.renderer.DoodleSceneRenderer
import com.example.doodlefrontend.repository.PastDoodleRepository
import com.example.doodlefrontend.repository.RoomRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PastDoodlesUiState(
    val roomName: String = "",
    val doodles: List<PastDoodleEntity> = emptyList()
)

enum class PastDoodlesSync { LOADING, DONE, FAILED }

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PastDoodlesViewModel @Inject constructor(
    private val roomRepository: RoomRepository,
    private val pastDoodleRepository: PastDoodleRepository,
    private val doodleImageCache: DoodleImageCache
) : ViewModel() {

    val uiState: StateFlow<PastDoodlesUiState> = roomRepository.observeActiveRoom()
        .distinctUntilChangedBy { it?.roomCode to it?.roomName }
        .flatMapLatest { room ->
            if (room == null) {
                flowOf(PastDoodlesUiState())
            } else {
                pastDoodleRepository.observePastDoodles(room.roomCode)
                    .map { PastDoodlesUiState(room.roomName, it) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PastDoodlesUiState())

    private val _syncState = MutableStateFlow(PastDoodlesSync.LOADING)
    val syncState: StateFlow<PastDoodlesSync> = _syncState.asStateFlow()

    private val refreshRequests = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(
                roomRepository.observeActiveRoom()
                    .distinctUntilChangedBy { it?.roomCode to it?.bitmapHash },
                refreshRequests
            ) { room, _ -> room }.collectLatest { room ->
                if (room == null) return@collectLatest
                _syncState.value = PastDoodlesSync.LOADING
                val synced = pastDoodleRepository.sync(room.roomCode, room.roomName)
                _syncState.value = if (synced) PastDoodlesSync.DONE else PastDoodlesSync.FAILED
            }
        }
    }

    fun refresh() {
        refreshRequests.value++
    }

    suspend fun loadImage(roomName: String, bitmapHash: String): ImageBitmap? =
        doodleImageCache.loadBitmap(
            roomName,
            bitmapHash,
            maxSidePx = DoodleSceneRenderer.MAX_SIDE_PX
        )?.asImageBitmap()
}
