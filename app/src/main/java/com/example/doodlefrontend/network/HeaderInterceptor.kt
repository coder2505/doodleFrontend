package com.example.doodlefrontend.network

import android.util.Log
import com.example.doodlefrontend.security.TokenManager
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class HeaderInterceptor @Inject constructor(
    val tokenManager: TokenManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {

        val request = chain.request()
        val currentRequest = request.newBuilder()
        val token = tokenManager.getAccessToken()
        if (!token.isNullOrBlank() && !request.url.encodedPath.startsWith("/login/")) {
            currentRequest.addHeader("Authorization", "Bearer $token")
        }

        val newRequest = currentRequest.build()
        val endpoint = "${newRequest.method} ${newRequest.url.encodedPath}"
        Log.d("BackendCall", "request sent: $endpoint")

        return try {
            val response = chain.proceed(newRequest)
            val status = if (response.isSuccessful) "accepted" else "failed"
            Log.d("BackendCall", "request $status: $endpoint (${response.code})")
            response
        } catch (e: Exception) {
            Log.d("BackendCall", "request failed: $endpoint (${e.javaClass.simpleName}: ${e.message})")
            throw e
        }

    }

}