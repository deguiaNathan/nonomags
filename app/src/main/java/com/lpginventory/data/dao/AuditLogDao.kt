package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.lpginventory.data.entity.AuditLogEntity
import com.lpginventory.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow

/**
 * Append-only DAO. No @Update or @Delete.
 */
@Dao
interface AuditLogDao {

    @Insert
    suspend fun insert(log: AuditLogEntity)

    @Query("""
        SELECT * FROM audit_logs
        ORDER BY created_at DESC
        LIMIT :limit OFFSET :offset
    """)
    fun observeRecent(limit: Int, offset: Int = 0): Flow<List<AuditLogEntity>>

    @Query("""
        SELECT * FROM audit_logs
        WHERE user_id = :userId
        ORDER BY created_at DESC
        LIMIT :limit OFFSET :offset
    """)
    fun observeByUser(userId: String, limit: Int, offset: Int = 0): Flow<List<AuditLogEntity>>

    @Query("""
        SELECT * FROM audit_logs
        WHERE entity_type = :entityType AND entity_id = :entityId
        ORDER BY created_at ASC
    """)
    fun observeByEntity(entityType: String, entityId: String): Flow<List<AuditLogEntity>>

    @Query("UPDATE audit_logs SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)

    @Query("SELECT * FROM audit_logs WHERE sync_status = :status ORDER BY created_at ASC")
    suspend fun getBySyncStatus(status: SyncStatus): List<AuditLogEntity>
}
