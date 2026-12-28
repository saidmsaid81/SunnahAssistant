package com.thesunnahrevival.sunnahassistant.data.remote

import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackBatch
import com.thesunnahrevival.sunnahassistant.data.model.dto.FeedbackIdeas
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface FeedbackApi {
    @POST("feedback")
    suspend fun send(@Body batch: FeedbackBatch): Response<Unit>

    @GET("feedback/ideas")
    suspend fun getIdeas(): Response<FeedbackIdeas>
}
