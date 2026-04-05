package com.lpginventory.data.repository

import com.lpginventory.data.dao.SyncQueueDao
import com.lpginventory.data.entity.SyncQueueEntity
import com.lpginventory.data.model.SyncStatus
import com.lpginventory.data.util.TimeProvider
import kotlinx.coroutines.flow.Flow

/**
 * Manages the offline sync queue.
 *
 * WorkManager calls processNextBatch() periodically.
 * Each batch:
 *   1. Pull N pending entries from sync_queue
 *   2. For each entry, POST to backend API
 *   3. On success: mark SYNCED + update entity's sync_status
 *   4. On failure: increment retry_count, set last_error
 *   5. After max retries (e.g., 5), leave as FAILED for manual review
 *
 * The actual HTTP calls will be in a SyncWorker (WorkManager).
 * This repository handles queue management only.
 */
class SyncRepository(
    private val syncQueueDao: SyncQueueDao,
    private val timeProvider: TimeProvider
) {
    suspend fun getNextBatch(batchSize: Int = 20): List<SyncQueueEntity> =
        syncQueueDao.getNextBatch(batchSize)

    suspend fun markSynced(id: String) {
        syncQueueDao.markSynced(id, timeProvider.now())
    }

    suspend fun markFailed(id: String, error: String) {
        syncQueueDao.markAttempted(id, SyncStatus.FAILED, timeProvider.now(), error)
    }

    suspend fun purgeSynced() {
        syncQueueDao.purgeSynced()
    }

    suspend fun getPendingCount(): Int =
        syncQueueDao.getPendingCount()

    suspend fun getFailedCount(): Int =
        syncQueueDao.getFailedCount()

    fun observePendingCount(): Flow<Int> =
        syncQueueDao.observePendingCount()
}
