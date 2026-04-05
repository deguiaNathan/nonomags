package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.lpginventory.data.entity.InventoryStockEntity
import com.lpginventory.data.model.SyncStatus
import com.lpginventory.data.model.TankStatus
import kotlinx.coroutines.flow.Flow

data class StockSummaryRow(
    val tankTypeId: String,
    val tankTypeName: String,
    val weightKg: Double,
    val brand: String?,
    val tankStatus: String,
    val quantity: Int
)

@Dao
interface InventoryStockDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stock: InventoryStockEntity)

    @Query("SELECT * FROM inventory_stock WHERE tank_type_id = :tankTypeId AND tank_status = :status")
    suspend fun get(tankTypeId: String, status: TankStatus): InventoryStockEntity?

    @Query("""
        SELECT * FROM inventory_stock
        WHERE tank_type_id = :tankTypeId AND tank_status = :status
    """)
    fun observe(tankTypeId: String, status: TankStatus): Flow<InventoryStockEntity?>

    @Query("SELECT * FROM inventory_stock WHERE tank_type_id = :tankTypeId ORDER BY tank_status")
    fun observeByTankType(tankTypeId: String): Flow<List<InventoryStockEntity>>

    @Query("""
        SELECT
            s.tank_type_id AS tankTypeId,
            t.name AS tankTypeName,
            t.weight_kg AS weightKg,
            t.brand AS brand,
            s.tank_status AS tankStatus,
            s.quantity AS quantity
        FROM inventory_stock s
        INNER JOIN tank_types t ON t.id = s.tank_type_id
        WHERE t.is_active = 1
        ORDER BY t.weight_kg ASC, t.name ASC, s.tank_status ASC
    """)
    fun observeStockSummary(): Flow<List<StockSummaryRow>>

    @Query("""
        SELECT COALESCE(quantity, 0) FROM inventory_stock
        WHERE tank_type_id = :tankTypeId AND tank_status = :status
    """)
    suspend fun getQuantity(tankTypeId: String, status: TankStatus): Int?

    @Query("""
        UPDATE inventory_stock
        SET quantity = quantity - :amount,
            last_movement_id = :movementId,
            updated_at = :now,
            sync_status = 'PENDING'
        WHERE tank_type_id = :tankTypeId
          AND tank_status = :status
          AND quantity >= :amount
    """)
    suspend fun decrementStock(
        tankTypeId: String,
        status: TankStatus,
        amount: Int,
        movementId: String,
        now: String
    ): Int // returns rows affected; 0 = insufficient stock

    @Query("""
        UPDATE inventory_stock
        SET quantity = quantity + :amount,
            last_movement_id = :movementId,
            updated_at = :now,
            sync_status = 'PENDING'
        WHERE tank_type_id = :tankTypeId AND tank_status = :status
    """)
    suspend fun incrementStock(
        tankTypeId: String,
        status: TankStatus,
        amount: Int,
        movementId: String,
        now: String
    ): Int // returns rows affected

    @Query("UPDATE inventory_stock SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)
}
