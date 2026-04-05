package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.lpginventory.data.entity.TruckEntity
import com.lpginventory.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TruckDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(truck: TruckEntity)

    @Update
    suspend fun update(truck: TruckEntity)

    @Query("SELECT * FROM trucks WHERE id = :id")
    suspend fun getById(id: String): TruckEntity?

    @Query("SELECT * FROM trucks WHERE customer_id = :customerId AND is_active = 1 ORDER BY plate_number ASC")
    fun observeByCustomer(customerId: String): Flow<List<TruckEntity>>

    @Query("SELECT * FROM trucks WHERE customer_id = :customerId AND is_active = 1 ORDER BY plate_number ASC")
    suspend fun getByCustomer(customerId: String): List<TruckEntity>

    @Query("SELECT * FROM trucks WHERE is_active = 1 ORDER BY plate_number ASC")
    fun observeAll(): Flow<List<TruckEntity>>

    @Query("""
        SELECT * FROM trucks
        WHERE is_active = 1
          AND (plate_number LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%')
        ORDER BY plate_number ASC
    """)
    suspend fun search(query: String): List<TruckEntity>

    @Query("UPDATE trucks SET is_active = 0, updated_at = :now, sync_status = 'PENDING' WHERE id = :id")
    suspend fun deactivate(id: String, now: String)

    @Query("UPDATE trucks SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)
}
