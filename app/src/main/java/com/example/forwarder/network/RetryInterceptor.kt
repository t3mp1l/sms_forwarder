package com.example.forwarder.network

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Transparently retries 5xx responses and IOExceptions with exponential backoff.
 * 4xx responses are never retried (client configuration errors).
 */
class RetryInterceptor(private val maxRetries: Int = 2) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        var attempt = 0
        var lastException: IOException? = null

        while (attempt <= maxRetries) {
            try {
                val response = chain.proceed(request)
                // Success or client error → don't retry
                if (response.isSuccessful || response.code in 400..499) {
                    return response
                }
                response.close()
            } catch (e: IOException) {
                lastException = e
            }

            attempt++
            if (attempt <= maxRetries) {
                // Exponential backoff: 1s, 2s, 4s …
                val delayMs = 1000L * (1L shl (attempt - 1))
                Thread.sleep(delayMs)
            }
        }

        throw lastException ?: IOException("Webhook delivery failed after $maxRetries retries")
    }
}
