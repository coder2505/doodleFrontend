package com.example.doodlefrontend.repository

import com.example.doodlefrontend.configurations.RetrofitInstance
import com.example.doodlefrontend.model.RequestBodies.UpdateText
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import javax.inject.Inject

class UpdateNameRepo @Inject constructor(
    var retrofitInstance: RetrofitInstance
) {

    suspend fun uploadScene(
        backgroundColor: String,
        elementsJson: String,
        roomCode: Long? = null
    ): Response<Unit> {
        return retrofitInstance.getInstance().updateText(
            UpdateText(
                backgroundColor = backgroundColor,
                elementsJson = elementsJson,
                roomCode = roomCode
            )
        )
    }

    suspend fun uploadDoodle(
        backgroundColor: String,
        pngBytes: ByteArray,
        roomCode: Long? = null
    ): Response<Map<String, String>> {
        val textPlain = "text/plain".toMediaType()
        val roomCodeBody = roomCode?.toString()?.toRequestBody(textPlain)
        val bgBody = backgroundColor.toRequestBody(textPlain)
        val imageBody = pngBytes.toRequestBody("image/png".toMediaType())
        val imagePart = MultipartBody.Part.createFormData("image", "doodle.png", imageBody)
        return retrofitInstance.getInstance().updateDoodle(
            roomCode = roomCodeBody,
            backgroundColor = bgBody,
            image = imagePart
        )
    }
}
