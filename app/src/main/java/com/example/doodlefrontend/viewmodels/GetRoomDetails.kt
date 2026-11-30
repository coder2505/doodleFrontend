package com.example.doodlefrontend.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.repository.GetRoomDetails
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GetRoomDetailsViewModel @Inject constructor(
    val getRoomDetails: GetRoomDetails
)  : ViewModel() {

    private val _roomName = MutableStateFlow("")
    private val _roomCode = MutableStateFlow(0)
    private val _roomList = MutableStateFlow<List<Map<String, String>>>(emptyList())

    val roomName : StateFlow<String> = _roomName.asStateFlow()
    val roomCode : StateFlow<Int> = _roomCode.asStateFlow()
    val roomList : StateFlow<List<Map<String, String>>> = _roomList.asStateFlow()

    init {
        viewModelScope.launch {
            val details = getDetails()
            _roomList.value = details
            val firstRoom = details.firstOrNull()
            if (firstRoom != null) {
                _roomName.value = firstRoom["roomName"] ?: ""
                _roomCode.value = firstRoom["roomCode"]?.toIntOrNull() ?: 0
            }
        }
    }

    suspend fun getDetails() : List<Map<String, String>>{
        return getRoomDetails.getRoomDetails().body() ?: emptyList()
    }

}