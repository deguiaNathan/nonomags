package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.lpginventory.data.entity.InventoryMovementEntity
import com.lpginventory.data.model.MovementType
import com.lpginventory.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow

/**
 * Append-only DAO. No @Update or @Delete — movements are immutable records.
 */
@Dao
interface InventoryMovementDao {

    @Insert
    suspend fun insert(movement: InventoryMovementEntity)

    @Insert
    suspend fun insertAll(movements: List<InventoryMovementEntity>)

    @Query("SELECT * FROM inventory_movements WHERE id = :id")
    suspend fun getById(id: String): InventoryMovementEntity?

    @Query("""
        SELECT * FROM inventory_movements
        WHERE tank_type_id = :tankTypeId
        ORDER BY created_at DESC
    """)
    fun observeByTankType(tankTypeId: String): Flow<List<InventoryMovementEntity>>

    @Query("""
        SELECT * FROM inventory_movements
        WHERE reference_type = :refType AND reference_id = :refId
        ORDER BY created_at ASC
    """)
    suspend fun getByReference(refType: String, refId: String): List<InventoryMovementEntity>

    @Query("""
        SELECT * FROM inventory_movements
        WHERE movement_type = :type
        ORDER BY created_at DESC
        LIMIT :limit OFFSET :offset
    """)
    suspend fun getByType(type: MovementType, limit: Int, offset: Int): List<InventoryMovementEntity>

    @Query("""
        SELECT * FROM inventory_movements
        ORDER BY created_at DESC
        LIMIT :limit OFFSET :offset
    """)
    fun observeRecent(limit: Int, offset: Int = 0): Flow<List<InventoryMovementEntity>>

    @Query("SELECT * FROM inventory_movements WHERE sync_status = :status ORDER BY created_at ASC")
    suspend fun getBySyncStatus(status: SyncStatus): List<InventoryMovementEntity>

    @Query("UPDATE inventory_movements SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)
}
