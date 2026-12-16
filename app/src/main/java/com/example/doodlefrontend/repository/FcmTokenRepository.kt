package com.example.doodlefrontend.repository

import android.util.Log
import com.example.doodlefrontend.configurations.RetrofitInstance
import com.example.doodlefrontend.security.TokenManager
import com.google.firebase.Firebase
import com.google.firebase.installations.installations
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class FcmTokenRepository internal constructor(
    private val getAccessToken: () -> String?,
    private val getSavedFcmToken: suspend () -> String?,
    private val saveFcmToken: suspend (String) -> Unit,
    private val updateRemoteFcmToken: suspend (String) -> Response<Unit>,
    private val registerAndFetchToken: (suspend () -> String?)? = null
) {

    @Inject
    constructor(
        tokenManager: TokenManager,
        retrofitInstance: RetrofitInstance
    ) : this(
        getAccessToken = { tokenManager.getAccessToken() },
        getSavedFcmToken = { tokenManager.getFcmToken() },
        saveFcmToken = { tokenManager.saveFcmToken(it) },
        updateRemoteFcmToken = { token ->
            retrofitInstance.getInstance().updateFcmToken(mapOf("fcmToken" to token))
        }
    )
    private val tokenLock = Any()
    private val syncMutex = Mutex()

    @Volatile
    private var latestRegisteredToken: String? = null
    private val pendingRegistrations = mutableListOf<CompletableDeferred<String>>()

    /**
     * Records the token delivered to [com.example.doodlefrontend.MyFirebaseMessagingService]
     * so callers awaiting [fetchDeviceToken] or [syncIfNeeded] use the actual registered FCM token.
     */
    fun onTokenRegistered(token: String) {
        val trimmed = token.trim()
        if (trimmed.isBlank()) return
        synchronized(tokenLock) {
            latestRegisteredToken = trimmed
            pendingRegistrations.forEach { it.complete(trimmed) }
            pendingRegistrations.clear()
        }
    }

    suspend fun fetchDeviceToken(): String? =
        registerAndFetchToken?.invoke() ?: fetchViaFirebase()

    private suspend fun fetchViaFirebase(): String? =
        awaitPendingRegistration(
            triggerRegister = {
                suspendCancellableCoroutine { continuation ->
                    FirebaseMessaging.getInstance().register().addOnCompleteListener { task ->
                        if (!continuation.isActive) return@addOnCompleteListener
                        if (!task.isSuccessful) {
                            runCatching { Log.w("FcmTokenRepository", "FCM register() failed", task.exception) }
                        }
                        continuation.resume(task.isSuccessful)
                    }
                }
            },
            fallback = { fetchInstallationIdFallback() }
        )

    suspend fun awaitPendingRegistration(triggerRegister: suspend () -> Boolean, fallback: suspend () -> String?): String? {
        val deferred = CompletableDeferred<String>()
        synchronized(tokenLock) {
            pendingRegistrations.add(deferred)
        }

        val registered = triggerRegister()
        if (!registered) {
            removePendingRegistration(deferred)
            return null
        }

        val registeredToken = withTimeoutOrNull(REGISTRATION_CALLBACK_TIMEOUT_MS) {
            deferred.await()
        }
        removePendingRegistration(deferred)
        if (!registeredToken.isNullOrBlank()) {
            return registeredToken
        }

        synchronized(tokenLock) {
            latestRegisteredToken?.let { return it }
        }
        return fallback()
    }

    private fun removePendingRegistration(deferred: CompletableDeferred<String>) {
        synchronized(tokenLock) {
            pendingRegistrations.remove(deferred)
        }
    }

    private suspend fun fetchInstallationIdFallback(): String? {
        return suspendCancellableCoroutine { continuation ->
            Firebase.installations.id.addOnCompleteListener { task ->
                if (!continuation.isActive) return@addOnCompleteListener
                if (task.isSuccessful) {
                    continuation.resume(task.result?.takeIf { it.isNotBlank() })
                } else {
                    runCatching { Log.w("FcmTokenRepository", "Failed to fetch Firebase installation ID", task.exception) }
                    continuation.resume(null)
                }
            }
        }
    }

    suspend fun syncIfNeeded(newToken: String? = null) {
        syncMutex.withLock {
            try {
                if (getAccessToken().isNullOrBlank()) return
                val currentToken = (
                    newToken?.takeIf { it.isNotBlank() }
                        ?: synchronized(tokenLock) { latestRegisteredToken }
                        ?: fetchDeviceToken()
                    ) ?: return
                if (currentToken == getSavedFcmToken()) return

                val response = updateRemoteFcmToken(currentToken)
                if (response.isSuccessful) {
                    saveFcmToken(currentToken)
                    runCatching { Log.d("FcmTokenRepository", "Synced new FCM token to backend") }
                } else {
                    runCatching { Log.w("FcmTokenRepository", "Failed to sync FCM token (${response.code()})") }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                runCatching { Log.e("FcmTokenRepository", "Error syncing FCM token", e) }
            }
        }
    }

    fun syncIfNeededBlocking(newToken: String) {
        runBlocking(Dispatchers.IO) {
            syncIfNeeded(newToken)
        }
    }

    companion object {
        private const val REGISTRATION_CALLBACK_TIMEOUT_MS = 5_000L
    }
}
