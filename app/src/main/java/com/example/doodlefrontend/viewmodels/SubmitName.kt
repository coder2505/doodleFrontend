package com.example.doodlefrontend.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.repository.FcmTokenRepository
import com.example.doodlefrontend.repository.NameUpload
import com.example.doodlefrontend.repository.UploadNamePost
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch


@HiltViewModel
class SubmitName @Inject constructor(
    private var uploadNamePost: UploadNamePost,
    private val fcmTokenRepository: FcmTokenRepository
) : ViewModel() {

    val events = MutableSharedFlow<UIevents>(extraBufferCapacity = 1)
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun uploadName(name: String) {
        if (_isLoading.value) return

        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            viewModelScope.launch {
                events.emit(UIevents.ShowSnackBar("Name cannot be empty"))
            }
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            events.emit(UIevents.Sending("Creating profile..."))
            try {
                val fcmToken = fcmTokenRepository.fetchDeviceToken()
                if (fcmToken == null) {
                    events.emit(UIevents.ShowSnackBar("Could not get notification token. Please try again."))
                    return@launch
                }
                Log.d("FCM", "FCM token fetched")
                when (val result = uploadNamePost.uploadName(trimmedName, fcmToken)) {
                    is NameUpload.Success -> events.emit(UIevents.navigateToJoinScreen)
                    is NameUpload.Error -> events.emit(UIevents.ShowSnackBar(result.error))
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

}

sealed class UIevents {
    class Sending(val message: String) : UIevents()
    class ShowSnackBar(val name: String) : UIevents()
    object navigateToJoinScreen : UIevents()
}