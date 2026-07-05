package com.example.forwarder.network

import com.example.forwarder.data.model.WebhookPayload
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Url

interface WebhookApi {

    @POST
    suspend fun postEvent(
        @Url url: String,
        @Body payload: WebhookPayload,
        @Header("X-Forwarder-Version") version: String,
        @Header("X-Event-Id") eventId: String
    ): Response<Unit>
}
