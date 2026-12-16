package com.example.doodlefrontend.network

import android.util.Log
import com.example.doodlefrontend.repository.RefreshTokenRepository
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject


class RefreshInterceptor @Inject constructor(
    var refreshTokenRepository: RefreshTokenRepository
)
    : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {

        val originalRequest = chain.request()

        if (originalRequest.url.encodedPath.contains("/login/refresh")) {
            return chain.proceed(originalRequest)
        }

        val response = chain.proceed(originalRequest)

        if (response.code == 401) {
            val failedToken = originalRequest.header("Authorization")
                ?.removePrefix("Bearer ")
                ?.trim()

            val newAccessToken = refreshTokenRepository.refreshBlocking(failedToken)

            if (newAccessToken != "ERROR") {
                response.close()

                val newRequest = originalRequest.newBuilder()
                    .header("Authorization", "Bearer $newAccessToken")
                    .build()

                runCatching { Log.d("Refresh Interceptor", "intercepted, refreshed access token") }

                return chain.proceed(newRequest)
            }
        }

        return response


    }
}