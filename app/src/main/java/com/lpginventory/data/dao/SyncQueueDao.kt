package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.lpginventory.data.entity.SyncQueueEntity
import com.lpginventory.data.model.SyncStatus

@Dao
interface SyncQueueDao {

    @Insert
    suspend fun enqueue(entry: SyncQueueEntity)

    @Query("""
        SELECT * FROM sync_queue
        WHERE status IN ('PENDING', 'FAILED')
        ORDER BY created_at ASC
        LIMIT :batchSize
    """)
    suspend fun getNextBatch(batchSize: Int = 20): List<SyncQueueEntity>

    @Query("""
        UPDATE sync_queue
        SET status = :status, attempted_at = :now, retry_count = retry_count + 1, last_error = :error
        WHERE id = :id
    """)
    suspend fun markAttempted(id: String, status: SyncStatus, now: String, error: String? = null)

    @Query("UPDATE sync_queue SET status = 'SYNCED', attempted_at = :now WHERE id = :id")
    suspend fun markSynced(id: String, now: String)

    @Query("DELETE FROM sync_queue WHERE status = 'SYNCED'")
    suspend fun purgeSynced()

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status IN ('PENDING', 'FAILED')")
    suspend fun getPendingCount(): Int

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status = 'FAILED'")
    suspend fun getFailedCount(): Int

    @Query("""
        SELECT COUNT(*) FROM sync_queue
        WHERE status IN ('PENDING', 'FAILED')
    """)
    fun observePendingCount(): kotlinx.coroutines.flow.Flow<Int>
}
