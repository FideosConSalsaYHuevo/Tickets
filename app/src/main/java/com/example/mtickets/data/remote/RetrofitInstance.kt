package com.example.mtickets.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {
    private const val USUARIOS_URL = "https://usuarios-llco.onrender.com/"
    private const val TICKETS_URL = "https://tickets-esuc.onrender.com/"
    private const val EXTERNAL_URL = "https://jsonplaceholder.typicode.com/"

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val token = TokenManager.token
        val requestBuilder = original.newBuilder()
        if (!token.isNullOrBlank()) {
            requestBuilder.header("Authorization", "Bearer $token")
        }
        chain.proceed(requestBuilder.build())
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .connectTimeout(180, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    val usuariosApi: UsuariosApiService by lazy {
        Retrofit.Builder()
            .baseUrl(USUARIOS_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(UsuariosApiService::class.java)
    }

    val ticketsApi: TicketsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(TICKETS_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TicketsApiService::class.java)
    }

    val externalApi: ExternalApiService by lazy {
        Retrofit.Builder()
            .baseUrl(EXTERNAL_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExternalApiService::class.java)
    }
}