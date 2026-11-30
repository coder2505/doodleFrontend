package com.example.doodlefrontend.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.repository.CreateRoomRepo
import com.example.doodlefrontend.repository.RoomRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateRoomViewModel @Inject constructor(
    var createRoomRepo: CreateRoomRepo,
    private val roomRepository: RoomRepository
) : ViewModel() {

    var sharedFlow = MutableSharedFlow<UIEventsCreateRoom>()
    private var roomCode = MutableStateFlow("")
    val uiState: StateFlow<String> = roomCode
    private var createdRoomCode: Long? = null

    fun createRoom(roomName: String) {
        viewModelScope.launch {
            try {
                val resp = createRoomRepo.createRoom(roomName)
                if (resp.isSuccessful) {
                    val roomId = resp.body()?.roomId
                    if (roomId != null) {
                        createdRoomCode = roomId
                        roomRepository.insertInactiveRoom(roomCode = roomId, roomName = roomName)
                    }
                    roomCode.value = roomId?.toString() ?: ""
                    sharedFlow.emit(
                        UIEventsCreateRoom.roomCreated(roomCode.value)
                    )
                } else {
                    sharedFlow.emit(
                        UIEventsCreateRoom.ShowSnackBar("Error in room creation ${resp.errorBody()}")
                    )
                }
            } catch (e: Exception) {
                sharedFlow.emit(
                    UIEventsCreateRoom.ShowSnackBar(e.localizedMessage ?: "Network error occurred")
                )
            }
        }
    }

    fun activateCreatedRoom(onActivated: () -> Unit) {
        val code = createdRoomCode ?: roomCode.value.toLongOrNull()
        if (code == null) {
            onActivated()
            return
        }
        viewModelScope.launch {
            roomRepository.switchActiveRoom(code)
            onActivated()
        }
    }
}

sealed class UIEventsCreateRoom {
    class ShowSnackBar(val message: String) : UIEventsCreateRoom()
    class roomCreated(val roomId: String) : UIEventsCreateRoom()
}
