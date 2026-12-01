package com.example.mtickets.data.remote

import com.example.mtickets.data.model.Post
import retrofit2.Response
import retrofit2.http.GET

interface ExternalApiService {
    @GET("posts")
    suspend fun getPosts(): Response<List<Post>>
}