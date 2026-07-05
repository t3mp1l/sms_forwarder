package com.example.forwarder.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(entity: EventEntity)

    @Query("SELECT * FROM events WHERE status IN ('PENDING', 'RETRYING') ORDER BY timestampMs ASC")
    suspend fun getPendingEvents(): List<EventEntity>

    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EventEntity?

    @Query("SELECT * FROM events ORDER BY timestampMs DESC LIMIT :limit")
    fun getRecentEvents(limit: Int = 500): Flow<List<EventEntity>>

    @Query("""
        UPDATE events
        SET status = :status, errorMessage = :errorMessage, lastAttemptMs = :lastAttemptMs
        WHERE id = :id
    """)
    suspend fun updateStatus(
        id: String,
        status: DeliveryStatus,
        errorMessage: String?,
        lastAttemptMs: Long = System.currentTimeMillis()
    )

    @Query("""
        UPDATE events
        SET retryCount = retryCount + 1
        WHERE id = :id
    """)
    suspend fun incrementRetryCount(id: String)

    @Query("DELETE FROM events WHERE timestampMs < :cutoffMs AND status IN ('DELIVERED', 'FAILED')")
    suspend fun deleteOldEvents(cutoffMs: Long)

    @Query("SELECT COUNT(*) FROM events WHERE status = 'PENDING' OR status = 'RETRYING'")
    fun getPendingCount(): Flow<Int>
}
