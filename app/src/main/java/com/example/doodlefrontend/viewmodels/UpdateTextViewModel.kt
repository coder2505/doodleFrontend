package com.example.doodlefrontend.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.UserRoomEntity
import com.example.doodlefrontend.repository.RoomRepository
import com.example.doodlefrontend.repository.UpdateNameRepo
import com.example.doodlefrontend.views.HomeScreen.HomeScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UpdateTextViewModel @Inject constructor(
    private val roomRepository: RoomRepository,
    val updateNameRepo: UpdateNameRepo
) : ViewModel() {

    val sharedFlowUpdateName = MutableSharedFlow<HomeScreen>(extraBufferCapacity = 1)
    private val _isUpdating = MutableStateFlow(false)
    val isUpdating: StateFlow<Boolean> = _isUpdating.asStateFlow()

    val activeRoom: StateFlow<UserRoomEntity?> = roomRepository.observeActiveRoom()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun update(payload: String, color: String, font: String, size: String) {
        if (_isUpdating.value) return

        viewModelScope.launch {
            val roomCode = activeRoom.value?.roomCode ?: roomRepository.getActiveRoom()?.roomCode
            if (roomCode == null) {
                sharedFlowUpdateName.emit(HomeScreen.ShowSnackBar("No active room selected"))
                return@launch
            }

            _isUpdating.value = true
            sharedFlowUpdateName.emit(HomeScreen.Sending)
            try {
                val resp = updateNameRepo.uploadName(
                    payload = payload,
                    background = color,
                    font = font,
                    size = size,
                    roomCode = roomCode
                )

                if (resp.isSuccessful) {
                    roomRepository.updateActiveRoomContent(
                        text = payload,
                        color = color,
                        font = DoodleFont.fromKey(font),
                        size = size
                    )
                    sharedFlowUpdateName.emit(HomeScreen.Success)
                } else {
                    val errorBody = resp.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    Log.e("POST failed", "update: $errorBody")
                    sharedFlowUpdateName.emit(
                        HomeScreen.ShowSnackBar(
                            errorBody ?: "Failed to update doodle (${resp.code()})"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("POST failed", "update exception", e)
                sharedFlowUpdateName.emit(
                    HomeScreen.ShowSnackBar(e.localizedMessage ?: "Network error while updating")
                )
            } finally {
                _isUpdating.value = false
            }
        }
    }
}
