package com.example.doodlefrontend.repository

import com.example.doodlefrontend.configurations.RetrofitInstance
import retrofit2.Response
import javax.inject.Inject

class GetRoomDetails @Inject constructor(
    val retrofitInstance: RetrofitInstance
) {

    suspend fun getRoomMembers(roomCode: Long? = null): Response<List<String>> {
        return retrofitInstance.getInstance().getRoomMembers(roomCode)
    }

    suspend fun getRoomDetails(): Response<List<Map<String, String>>> {
        return retrofitInstance.getInstance().getRoomDetails()
    }
}
