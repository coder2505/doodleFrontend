package com.example.doodlefrontend.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.repository.JoinRoomRepo
import com.example.doodlefrontend.repository.RoomRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class JoinRoomViewModel @Inject constructor(
    val joinRoomRepo: JoinRoomRepo,
    private val roomRepository: RoomRepository
) : ViewModel() {

    val sharedFlow = MutableSharedFlow<JoinRoomUIEvents>()

    fun joinRoom(roomId: String) {
        viewModelScope.launch {
            try {
                val resp = joinRoomRepo.join(roomId)
                if (resp.isSuccessful) {
                    val code = resp.body()?.roomId?.toLongOrNull() ?: roomId.toLongOrNull()
                    if (code != null) {
                        roomRepository.insertInactiveRoom(roomCode = code, roomName = "Room $code")
                    }
                    sharedFlow.emit(JoinRoomUIEvents.Success(code))
                } else {
                    val errorMsg = resp.errorBody()?.string() ?: "Failed to join room"
                    sharedFlow.emit(JoinRoomUIEvents.ShowSnackBar(errorMsg))
                }
            } catch (e: Exception) {
                sharedFlow.emit(
                    JoinRoomUIEvents.ShowSnackBar(e.localizedMessage ?: "Network error occurred")
                )
            }
        }
    }

    fun activateJoinedRoom(roomCode: Long?, onActivated: () -> Unit) {
        viewModelScope.launch {
            if (roomCode != null) {
                roomRepository.switchActiveRoom(roomCode)
            }
            roomRepository.syncOnAppOpen()
            onActivated()
        }
    }
}

sealed class JoinRoomUIEvents {
    class ShowSnackBar(val message: String) : JoinRoomUIEvents()
    class Success(val roomCode: Long?) : JoinRoomUIEvents()
}
