package com.example.forwarder.data.repository

import com.example.forwarder.data.local.AppDatabase
import com.example.forwarder.data.local.DeliveryStatus
import com.example.forwarder.data.local.EventDao
import com.example.forwarder.data.local.EventEntity
import com.example.forwarder.data.model.ForwardEvent
import com.example.forwarder.util.toEntity
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ForwardRepository @Inject constructor(
    db: AppDatabase
) {
    private val dao: EventDao = db.eventDao()

    suspend fun enqueueEvent(event: ForwardEvent) {
        dao.insertEvent(event.toEntity(DeliveryStatus.PENDING))
    }

    suspend fun getById(id: String): EventEntity? = dao.getById(id)

    suspend fun getPendingEvents(): List<EventEntity> = dao.getPendingEvents()

    fun getRecentEvents(): Flow<List<EventEntity>> = dao.getRecentEvents(500)

    fun getPendingCount(): Flow<Int> = dao.getPendingCount()

    suspend fun markDelivered(id: String) =
        dao.updateStatus(id, DeliveryStatus.DELIVERED, null)

    suspend fun markFailed(id: String, reason: String) =
        dao.updateStatus(id, DeliveryStatus.FAILED, reason)

    suspend fun markRetrying(id: String) {
        dao.updateStatus(id, DeliveryStatus.RETRYING, null)
        dao.incrementRetryCount(id)
    }

    /** Prune delivered/failed events older than 7 days to keep the DB small. */
    suspend fun pruneOldEvents() {
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
        dao.deleteOldEvents(cutoff)
    }
}
