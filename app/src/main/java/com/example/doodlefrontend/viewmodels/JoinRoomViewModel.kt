package com.example.doodlefrontend.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.repository.JoinRoomRepo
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
class JoinRoomViewModel @Inject constructor(
    val joinRoomRepo: JoinRoomRepo,
    private val roomRepository: RoomRepository
) : ViewModel() {

    val sharedFlow = MutableSharedFlow<JoinRoomUIEvents>(extraBufferCapacity = 1)
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun joinRoom(roomId: String) {
        if (_isLoading.value) return

        val trimmedId = roomId.trim()
        if (trimmedId.isEmpty()) {
            viewModelScope.launch {
                sharedFlow.emit(JoinRoomUIEvents.ShowSnackBar("Please enter a room code"))
            }
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            sharedFlow.emit(JoinRoomUIEvents.Sending("Joining room..."))
            try {
                val resp = joinRoomRepo.join(trimmedId)
                if (resp.isSuccessful) {
                    val code = resp.body()?.roomId?.toLongOrNull() ?: trimmedId.toLongOrNull()
                    if (code != null) {
                        roomRepository.insertInactiveRoom(roomCode = code, roomName = "Room $code")
                    }
                    sharedFlow.emit(JoinRoomUIEvents.Success(code))
                } else {
                    val errorMsg = resp.errorBody()?.string()?.takeIf { it.isNotBlank() }
                        ?: "Failed to join room (${resp.code()})"
                    sharedFlow.emit(JoinRoomUIEvents.ShowSnackBar(errorMsg))
                    _isLoading.value = false
                }
            } catch (e: CancellationException) {
                _isLoading.value = false
                throw e
            } catch (e: Exception) {
                sharedFlow.emit(
                    JoinRoomUIEvents.ShowSnackBar(e.localizedMessage ?: "Network error occurred")
                )
                _isLoading.value = false
            }
        }
    }

    fun activateJoinedRoom(roomCode: Long?, onActivated: () -> Unit) {
        viewModelScope.launch {
            try {
                if (roomCode != null) {
                    roomRepository.switchActiveRoom(roomCode)
                }
                roomRepository.syncOnAppOpen()
                onActivated()
            } finally {
                _isLoading.value = false
            }
        }
    }
}

sealed class JoinRoomUIEvents {
    class Sending(val message: String) : JoinRoomUIEvents()
    class ShowSnackBar(val message: String) : JoinRoomUIEvents()
    class Success(val roomCode: Long?) : JoinRoomUIEvents()
}
