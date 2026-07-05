package com.example.forwarder.network

import com.example.forwarder.BuildConfig
import com.example.forwarder.data.model.WebhookPayload
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

sealed class DeliveryResult {
    object Success : DeliveryResult()
    data class ClientError(val code: Int, val message: String) : DeliveryResult()
    data class ServerError(val code: Int) : DeliveryResult()
    data class NetworkError(val cause: Throwable) : DeliveryResult()
}

@Singleton
class WebhookClient @Inject constructor() {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(RetryInterceptor(maxRetries = 2))
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BODY
                    }
                )
            }
        }
        .build()

    // Retrofit requires a base URL even when using @Url — use a placeholder
    private val api: WebhookApi = Retrofit.Builder()
        .baseUrl("https://placeholder.invalid/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(WebhookApi::class.java)

    suspend fun post(url: String, payload: WebhookPayload): DeliveryResult {
        return try {
            val response = api.postEvent(
                url = url,
                payload = payload,
                version = BuildConfig.VERSION_NAME,
                eventId = payload.eventId
            )
            when {
                response.isSuccessful -> DeliveryResult.Success
                response.code in 400..499 -> DeliveryResult.ClientError(
                    code = response.code,
                    message = response.errorBody()?.string() ?: "Client error ${response.code}"
                )
                else -> DeliveryResult.ServerError(response.code)
            }
        } catch (e: IOException) {
            DeliveryResult.NetworkError(e)
        } catch (e: Exception) {
            DeliveryResult.NetworkError(e)
        }
    }
}
