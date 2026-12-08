package com.example.doodlefrontend.repository

import android.util.Log
import com.example.doodlefrontend.configurations.RetrofitInstance
import com.example.doodlefrontend.security.TokenManager
import kotlinx.coroutines.CancellationException
import javax.inject.Inject


class UploadNamePost @Inject constructor(
    private val tokenManager: TokenManager,
    private val retrofitInstance: RetrofitInstance
) {

    suspend fun uploadName(name: String, fcmToken: String): NameUpload {
        return try {
            val retService = retrofitInstance.getInstance()
            val response = retService.createUser(name, fcmToken = fcmToken)
            if (response.isSuccessful) {
                Log.d("RESPONSE SUCCESS", "uploadName: ${response.body()}")
                response.body()?.let {
                    tokenManager.saveTokens(it.accessToken, it.refreshToken, it.userId)
                    tokenManager.saveFcmToken(fcmToken)
                }
                NameUpload.Success()
            } else {
                val errorBody = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                Log.e("error api", "uploadName: $errorBody")
                NameUpload.Error(errorBody ?: "Failed to create profile (${response.code()})")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("error api", "uploadName exception", e)
            NameUpload.Error(e.localizedMessage ?: "Network error while creating profile")
        }
    }

}

sealed class NameUpload{
    class Success : NameUpload()
    class Error(val error: String) : NameUpload()
}

