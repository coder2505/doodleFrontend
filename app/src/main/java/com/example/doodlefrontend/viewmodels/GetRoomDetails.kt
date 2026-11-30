package com.example.doodlefrontend.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.model.UserRoomEntity
import com.example.doodlefrontend.repository.RoomRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GetRoomDetailsViewModel @Inject constructor(
    private val roomRepository: RoomRepository
) : ViewModel() {

    val allRooms: StateFlow<List<UserRoomEntity>> = roomRepository.observeAllRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeRoom: StateFlow<UserRoomEntity?> = roomRepository.observeActiveRoom()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val roomName: StateFlow<String> = activeRoom
        .map { it?.roomName ?: "" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val roomCode: StateFlow<Long> = activeRoom
        .map { it?.roomCode ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    init {
        viewModelScope.launch {
            roomRepository.syncOnAppOpen()
        }
    }

    fun selectRoom(roomCode: Long) {
        viewModelScope.launch {
            roomRepository.switchActiveRoom(roomCode)
        }
    }
}
