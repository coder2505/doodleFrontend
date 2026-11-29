package com.example.doodlefrontend.viewmodels

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.doodlefrontend.repository.GetWidgetTextRepo
import com.example.doodlefrontend.repository.UpdateNameRepo
import com.example.doodlefrontend.services.WidgetUpdater
import com.example.doodlefrontend.utils.SharedPrefManager
import com.example.doodlefrontend.views.HomeScreen.HomeScreen
import com.example.doodlefrontend.views.widget.Widget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class UpdateTextViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val widget: Widget,
    val updateNameRepo: UpdateNameRepo,
    val getWidgetTextRepo: GetWidgetTextRepo
) : ViewModel() {

    val sharedFlowUpdateName = MutableSharedFlow<HomeScreen>(extraBufferCapacity = 1)
    private val _doodleText = MutableStateFlow<String>("")
    val doodleText = _doodleText.asStateFlow()

    init {
        viewModelScope.launch {

            _doodleText.value = SharedPrefManager.getText()

            val db_text = getWidgetTextRepo.getText().body().toString()

            if(db_text != _doodleText.value){
                SharedPrefManager.setText(_doodleText.value)
                _doodleText.value = db_text
            }

        }
    }

    fun update(payload: String, color : String, font : String, size : String) {

        viewModelScope.launch {

            val resp =
                updateNameRepo.uploadName(payload = payload, background = color, font = font, size = size)

            if (resp.isSuccessful) {
                Log.d("update view model","success babe wtf")
                _doodleText.value = payload

                SharedPrefManager.setFont(font)
                SharedPrefManager.setColor(color)
                SharedPrefManager.setSize(size)
                withContext(Dispatchers.IO) {
                    WidgetUpdater.update(context, widget, payload, color, font, size)
                }

                sharedFlowUpdateName.emit(HomeScreen.Success)

            } else {

                Log.e("POST failed", "update: ${resp.errorBody().toString()}", )

                sharedFlowUpdateName.emit(HomeScreen.ShowSnackBar("Failed to update payload"))

            }

        }

    }

}
