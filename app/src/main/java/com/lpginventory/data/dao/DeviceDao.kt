package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.lpginventory.data.entity.DeviceEntity
import com.lpginventory.data.model.DeviceStatus
import com.lpginventory.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: DeviceEntity)

    @Query("SELECT * FROM devices WHERE android_id = :androidId AND is_active = 1 LIMIT 1")
    suspend fun getByAndroidId(androidId: String): DeviceEntity?

    @Query("SELECT * FROM devices WHERE id = :id")
    suspend fun getById(id: String): DeviceEntity?

    @Query("UPDATE devices SET last_seen_at = :now, app_version = :version, updated_at = :now WHERE id = :id")
    suspend fun updateLastSeen(id: String, now: String, version: String)

    @Query("UPDATE devices SET last_sync_at = :now, updated_at = :now WHERE id = :id")
    suspend fun updateLastSync(id: String, now: String)

    @Query("UPDATE devices SET status = :status, updated_at = :now, sync_status = 'PENDING' WHERE id = :id")
    suspend fun updateStatus(id: String, status: DeviceStatus, now: String)

    @Query("SELECT * FROM devices WHERE is_active = 1 ORDER BY last_seen_at DESC")
    fun observeAll(): Flow<List<DeviceEntity>>

    @Query("UPDATE devices SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)
}
