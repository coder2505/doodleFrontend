package com.example.doodlefrontend.repository

import android.util.Log
import com.example.doodlefrontend.configurations.RetrofitInstance
import com.example.doodlefrontend.model.HTTPBody.RefreshEndpoint
import com.example.doodlefrontend.network.BackendApiService
import com.example.doodlefrontend.security.TokenManager
import dagger.Lazy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RefreshTokenRepository internal constructor(
    private val getAccessToken: () -> String?,
    private val getRefreshToken: () -> String?,
    private val saveAccessToken: suspend (String) -> Unit,
    private val refreshApiProvider: () -> BackendApiService
) {

    @Inject
    constructor(
        tokenManager: TokenManager,
        retrofitInstance: Lazy<RetrofitInstance>
    ) : this(
        getAccessToken = { tokenManager.getAccessToken() },
        getRefreshToken = { tokenManager.getRefreshToken() },
        saveAccessToken = { tokenManager.saveAccessToken(it) },
        refreshApiProvider = { retrofitInstance.get().getRefreshApi() }
    )

    private val refreshLock = Any()

    /**
     * Single-flight blocking refresh for OkHttp interceptors; reuses the already-refreshed
     * access token if another thread completed a refresh while waiting on [refreshLock].
     */
    fun refreshBlocking(failedAccessToken: String?): String {
        synchronized(refreshLock) {
            val currentToken = getAccessToken()
            if (!failedAccessToken.isNullOrBlank() &&
                !currentToken.isNullOrBlank() &&
                currentToken != failedAccessToken
            ) {
                return currentToken
            }
            return runBlocking { refresh() }
        }
    }

    suspend fun refresh(): String {
        return try {
            val refreshToken = getRefreshToken() ?: return "ERROR"
            val response = refreshApiProvider().refresh(
                RefreshEndpoint(
                    refreshToken = refreshToken
                )
            )

            logDebug("/refresh", "status=${response.code()}")
            if (!response.isSuccessful) {
                return "ERROR"
            }
            val newAccessToken = response.body()?.accessToken?.takeIf { it.isNotBlank() }
            if (newAccessToken != null) {
                saveAccessToken(newAccessToken)
                newAccessToken
            } else {
                "ERROR"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logError("/refresh", "Refresh failed", e)
            "ERROR"
        }
    }

    private fun logDebug(tag: String, msg: String) {
        runCatching { Log.d(tag, msg) }
    }

    private fun logError(tag: String, msg: String, tr: Throwable) {
        runCatching { Log.e(tag, msg, tr) }
    }

}