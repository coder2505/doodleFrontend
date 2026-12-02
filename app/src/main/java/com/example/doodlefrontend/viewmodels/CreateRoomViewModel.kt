package com.example.doodlefrontend.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.repository.CreateRoomRepo
import com.example.doodlefrontend.repository.RoomRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateRoomViewModel @Inject constructor(
    var createRoomRepo: CreateRoomRepo,
    private val roomRepository: RoomRepository
) : ViewModel() {

    var sharedFlow = MutableSharedFlow<UIEventsCreateRoom>(extraBufferCapacity = 1)
    private var roomCode = MutableStateFlow("")
    val uiState: StateFlow<String> = roomCode
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private var createdRoomCode: Long? = null

    fun createRoom(roomName: String) {
        if (_isLoading.value) return

        val trimmedName = roomName.trim()
        if (trimmedName.isEmpty()) {
            viewModelScope.launch {
                sharedFlow.emit(UIEventsCreateRoom.ShowSnackBar("Room name cannot be empty"))
            }
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            sharedFlow.emit(UIEventsCreateRoom.Sending("Creating room..."))
            try {
                val resp = createRoomRepo.createRoom(trimmedName)
                if (resp.isSuccessful) {
                    val roomId = resp.body()?.roomId
                    if (roomId != null) {
                        createdRoomCode = roomId
                        roomRepository.insertInactiveRoom(roomCode = roomId, roomName = trimmedName)
                    }
                    roomCode.value = roomId?.toString() ?: ""
                    sharedFlow.emit(
                        UIEventsCreateRoom.roomCreated(roomCode.value)
                    )
                } else {
                    val errorBody = resp.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    sharedFlow.emit(
                        UIEventsCreateRoom.ShowSnackBar(
                            errorBody ?: "Error creating room (${resp.code()})"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sharedFlow.emit(
                    UIEventsCreateRoom.ShowSnackBar(e.localizedMessage ?: "Network error occurred")
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun activateCreatedRoom(onActivated: () -> Unit) {
        if (_isLoading.value) return
        val code = createdRoomCode ?: roomCode.value.toLongOrNull()
        if (code == null) {
            onActivated()
            return
        }
        _isLoading.value = true
        viewModelScope.launch {
            try {
                roomRepository.switchActiveRoom(code)
                onActivated()
            } finally {
                _isLoading.value = false
            }
        }
    }
}

sealed class UIEventsCreateRoom {
    class Sending(val message: String) : UIEventsCreateRoom()
    class ShowSnackBar(val message: String) : UIEventsCreateRoom()
    class roomCreated(val roomId: String) : UIEventsCreateRoom()
}
