package com.example.doodlefrontend.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.repository.GetRoomDetails
import com.example.doodlefrontend.repository.RoomRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GetRoomMembers @Inject constructor(
    private val getRoomMembers: GetRoomDetails,
    private val roomRepository: RoomRepository
) : ViewModel() {

    private var _listMembers = MutableStateFlow<List<String>>(listOf())
    var listMembers = _listMembers.asStateFlow()

    init {
        viewModelScope.launch {
            roomRepository.observeActiveRoom()
                .distinctUntilChangedBy { it?.roomCode }
                .collect { activeRoom ->
                    val code = activeRoom?.roomCode ?: return@collect
                    try {
                        val resp = getRoomMembers.getRoomMembers(code)
                        if (resp.isSuccessful) {
                            _listMembers.value = resp.body() ?: emptyList()
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                }
        }
    }
}
