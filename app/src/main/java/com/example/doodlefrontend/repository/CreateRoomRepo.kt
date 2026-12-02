package com.example.doodlefrontend.repository

import com.example.doodlefrontend.configurations.RetrofitInstance
import com.example.doodlefrontend.model.backendResponse.CreateRoomResponse
import retrofit2.Response
import javax.inject.Inject

class CreateRoomRepo @Inject constructor(
    val retrofitInstance: RetrofitInstance
) {

    suspend fun createRoom(roomName: String): Response<CreateRoomResponse> {
        return retrofitInstance.getInstance().createRoom(roomName = roomName)
    }

}