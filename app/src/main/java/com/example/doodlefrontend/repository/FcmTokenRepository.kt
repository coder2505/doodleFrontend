package com.example.doodlefrontend.repository

import android.util.Log
import com.example.doodlefrontend.configurations.RetrofitInstance
import com.example.doodlefrontend.security.TokenManager
import com.google.firebase.Firebase
import com.google.firebase.installations.installations
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class FcmTokenRepository @Inject constructor(
    private val tokenManager: TokenManager,
    private val retrofitInstance: RetrofitInstance
) {
    suspend fun fetchDeviceToken(): String? {
        val registered = suspendCancellableCoroutine { continuation ->
            FirebaseMessaging.getInstance().register().addOnCompleteListener { task ->
                if (!continuation.isActive) return@addOnCompleteListener
                if (!task.isSuccessful) {
                    Log.w("FcmTokenRepository", "FCM register() failed", task.exception)
                }
                continuation.resume(task.isSuccessful)
            }
        }
        if (!registered) return null

        return suspendCancellableCoroutine { continuation ->
            Firebase.installations.id.addOnCompleteListener { task ->
                if (!continuation.isActive) return@addOnCompleteListener
                if (task.isSuccessful) {
                    continuation.resume(task.result?.takeIf { it.isNotBlank() })
                } else {
                    Log.w("FcmTokenRepository", "Failed to fetch Firebase installation ID", task.exception)
                    continuation.resume(null)
                }
            }
        }
    }

    suspend fun syncIfNeeded(newToken: String? = null) {
        try {
            if (tokenManager.getAccessToken().isNullOrBlank()) return
            val currentToken = (newToken?.takeIf { it.isNotBlank() } ?: fetchDeviceToken()) ?: return
            if (currentToken == tokenManager.getFcmToken()) return

            val response = retrofitInstance.getInstance()
                .updateFcmToken(mapOf("fcmToken" to currentToken))
            if (response.isSuccessful) {
                tokenManager.saveFcmToken(currentToken)
                Log.d("FcmTokenRepository", "Synced new FCM token to backend")
            } else {
                Log.w("FcmTokenRepository", "Failed to sync FCM token (${response.code()})")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("FcmTokenRepository", "Error syncing FCM token", e)
        }
    }

    fun syncIfNeededBlocking(newToken: String) {
        runBlocking(Dispatchers.IO) {
            syncIfNeeded(newToken)
        }
    }
}
