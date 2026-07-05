package com.example.forwarder.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.example.forwarder.data.prefs.PrefsManager
import com.example.forwarder.data.repository.ForwardRepository
import com.example.forwarder.network.DeliveryResult
import com.example.forwarder.network.WebhookClient
import com.example.forwarder.util.toWebhookPayload
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class RetryWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: ForwardRepository,
    private val webhookClient: WebhookClient,
    private val prefsManager: PrefsManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val eventId = inputData.getString(KEY_EVENT_ID)
            ?: return Result.failure()

        val entity = repository.getById(eventId)
            ?: return Result.failure()   // event was deleted; nothing to do

        if (entity.retryCount >= prefsManager.maxRetries) {
            repository.markFailed(eventId, "Max retries (${prefsManager.maxRetries}) exceeded")
            return Result.failure()
        }

        val url = prefsManager.webhookUrl.value
        if (url.isBlank()) {
            repository.markFailed(eventId, "No webhook URL configured")
            return Result.failure()
        }

        return when (val result = webhookClient.post(url, entity.toWebhookPayload())) {
            is DeliveryResult.Success -> {
                repository.markDelivered(eventId)
                Result.success()
            }
            is DeliveryResult.ClientError -> {
                repository.markFailed(eventId, "Client error ${result.code}: ${result.message}")
                Result.failure()   // 4xx — never retry
            }
            is DeliveryResult.ServerError,
            is DeliveryResult.NetworkError -> {
                repository.markRetrying(eventId)
                Result.retry()     // WorkManager applies exponential backoff
            }
        }
    }

    companion object {
        const val KEY_EVENT_ID = "event_id"

        fun schedule(context: Context, eventId: String) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<RetryWorker>()
                .setInputData(workDataOf(KEY_EVENT_ID to eventId))
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    30, TimeUnit.SECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "retry_$eventId",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
