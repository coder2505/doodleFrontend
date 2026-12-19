package com.example.doodlefrontend.network

import com.example.doodlefrontend.model.HTTPBody.RefreshEndpoint
import com.example.doodlefrontend.model.RequestBodies.UpdateText
import com.example.doodlefrontend.model.backendResponse.CreateRoomResponse
import com.example.doodlefrontend.model.backendResponse.CreateUserResponse
import com.example.doodlefrontend.model.backendResponse.JoinRoomResponse
import com.example.doodlefrontend.model.backendResponse.PastDoodleResponse
import com.example.doodlefrontend.model.backendResponse.RefreshTokenResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.UUID

interface BackendApiService {

    @POST("/login/user/{username}/{fcmToken}")
    suspend fun createUser(
        @Path("username") username: String,
        @Path("fcmToken") fcmToken : String
    ): Response<CreateUserResponse>


    @POST("/create-room/{roomName}")
    suspend fun createRoom(
        @Path("roomName") roomName : String
    ): Response<CreateRoomResponse>


    @POST("/join-room/{roomId}")
    suspend fun joinRoom(
        @Path("roomId") roomId : String
    ) : Response<JoinRoomResponse>


    @POST("/login/refresh")
    suspend fun refresh(
        @Body refreshEndpoint: RefreshEndpoint
    ): Response<RefreshTokenResponse>


    @POST("/widget/text")
    suspend fun updateText(
        @Body updateText: UpdateText
    ) : Response<Unit>

    @Multipart
    @POST("/widget/doodle")
    suspend fun updateDoodle(
        @Part("roomCode") roomCode: RequestBody?,
        @Part("backgroundColor") backgroundColor: RequestBody,
        @Part image: MultipartBody.Part
    ): Response<Map<String, String>>

    @GET("/widget/getText")
    suspend fun getWidgetText(
        @Query("roomCode") roomCode: Long? = null
    ): Response<Map<String, String>>

    @GET("/get/roomMembers")
    suspend fun getRoomMembers(
        @Query("roomCode") roomCode: Long? = null
    ) : Response<List<String>>

    @GET("/get/pastDoodles")
    suspend fun getPastDoodles(
        @Query("roomCode") roomCode: Long
    ): Response<List<PastDoodleResponse>>

    @PUT("/user/fcm-token")
    suspend fun updateFcmToken(
        @Body body: Map<String, String>
    ): Response<Unit>

    @GET("/get/roomDetails")
    suspend fun getRoomDetails() : Response<List<Map<String, String>>>

}