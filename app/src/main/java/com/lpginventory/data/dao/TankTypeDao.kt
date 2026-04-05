package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.lpginventory.data.entity.TankTypeEntity
import com.lpginventory.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TankTypeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tankType: TankTypeEntity)

    @Update
    suspend fun update(tankType: TankTypeEntity)

    @Query("SELECT * FROM tank_types WHERE id = :id")
    suspend fun getById(id: String): TankTypeEntity?

    @Query("SELECT * FROM tank_types WHERE is_active = 1 ORDER BY weight_kg ASC, name ASC")
    fun observeActive(): Flow<List<TankTypeEntity>>

    @Query("SELECT * FROM tank_types WHERE is_active = 1 ORDER BY weight_kg ASC, name ASC")
    suspend fun getActive(): List<TankTypeEntity>

    @Query("UPDATE tank_types SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)
}
