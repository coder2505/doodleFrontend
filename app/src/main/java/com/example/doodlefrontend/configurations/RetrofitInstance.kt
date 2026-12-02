package com.example.doodlefrontend.configurations

import com.example.doodlefrontend.network.BackendApiService
import com.example.doodlefrontend.network.HeaderInterceptor
import com.example.doodlefrontend.network.RefreshInterceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RetrofitInstance @Inject constructor(
    var headerInterceptor: HeaderInterceptor,
    var refreshInterceptor: RefreshInterceptor
){

    private val BASE_URL =
        "https://harmony-hulkier-caridad.ngrok-free.dev"

    private val apiService: BackendApiService by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(headerInterceptor)
            .addInterceptor(refreshInterceptor)
            .build()

        Retrofit.Builder()
            .addConverterFactory(ScalarsConverterFactory.create())
            .addConverterFactory(GsonConverterFactory.create())
            .baseUrl(BASE_URL)
            .client(client)
            .build()
            .create(BackendApiService::class.java)
    }

    fun getInstance(): BackendApiService = apiService


}