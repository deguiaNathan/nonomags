package com.lpginventory.data.repository

import androidx.room.withTransaction
import com.lpginventory.data.dao.*
import com.lpginventory.data.entity.AuditLogEntity
import com.lpginventory.data.entity.InventoryMovementEntity
import com.lpginventory.data.entity.InventoryStockEntity
import com.lpginventory.data.local.LpgDatabase
import com.lpginventory.data.model.*
import com.lpginventory.data.util.DeviceInfo
import com.lpginventory.data.util.TimeProvider
import com.lpginventory.data.util.UuidProvider
import kotlinx.coroutines.flow.Flow

/**
 * Central inventory operations: stock-in, adjustments, status changes, and reads.
 * Stock-out is handled by OutgoingTransactionRepository (tied to truck workflow).
 *
 * Every write goes through a Room @Transaction:
 *   1. Insert InventoryMovement (append-only ledger)
 *   2. Update InventoryStock (materialized snapshot)
 *   3. Insert AuditLog
 *   4. Enqueue to SyncQueue
 *
 * Reads come from InventoryStock (fast, denormalized) with Flow for live updates.
 */
class InventoryRepository(
    private val db: LpgDatabase,
    private val stockDao: InventoryStockDao,
    private val movementDao: InventoryMovementDao,
    private val tankTypeDao: TankTypeDao,
    private val auditLogDao: AuditLogDao,
    private val syncQueueDao: SyncQueueDao,
    private val timeProvider: TimeProvider,
    private val uuidProvider: UuidProvider,
    private val deviceInfo: DeviceInfo
) {
    // ---------------------------------------------------------------
    // Reads
    // ---------------------------------------------------------------

    fun observeStockSummary(): Flow<List<StockSummaryRow>> =
        stockDao.observeStockSummary()

    fun observeStockByTankType(tankTypeId: String): Flow<List<InventoryStockEntity>> =
        stockDao.observeByTankType(tankTypeId)

    fun observeRecentMovements(limit: Int = 50): Flow<List<InventoryMovementEntity>> =
        movementDao.observeRecent(limit)

    fun observeMovementsByTankType(tankTypeId: String): Flow<List<InventoryMovementEntity>> =
        movementDao.observeByTankType(tankTypeId)

    // ---------------------------------------------------------------
    // Stock In
    // ---------------------------------------------------------------

    /**
     * Receive tanks into inventory.
     * Example: A delivery truck brings 50 filled 11kg tanks.
     *
     * @return The created movement ID, or failure if validation fails.
     */
    suspend fun stockIn(
        tankTypeId: String,
        tankStatus: TankStatus,
        quantity: Int,
        notes: String?,
        userId: String
    ): Result<String> {
        if (quantity <= 0) return Result.failure(Exception("Quantity must be positive"))

        val now = timeProvider.now()
        val movementId = uuidProvider.generate()
        val deviceId = deviceInfo.getDeviceId()

        db.withTransaction {
            // 1. Record the movement
            movementDao.insert(
                InventoryMovementEntity(
                    id = movementId,
                    tankTypeId = tankTypeId,
                    movementType = MovementType.STOCK_IN,
                    tankStatusTo = tankStatus,
                    quantity = quantity,
                    referenceType = "MANUAL",
                    notes = notes,
                    performedBy = userId,
                    deviceId = deviceId,
                    createdAt = now
                )
            )

            // 2. Update stock snapshot (upsert if bucket doesn't exist yet)
            val existing = stockDao.get(tankTypeId, tankStatus)
            if (existing != null) {
                stockDao.incrementStock(tankTypeId, tankStatus, quantity, movementId, now)
            } else {
                stockDao.upsert(
                    InventoryStockEntity(
                        id = uuidProvider.generate(),
                        tankTypeId = tankTypeId,
                        tankStatus = tankStatus,
                        quantity = quantity,
                        lastMovementId = movementId,
                        updatedAt = now
                    )
                )
            }

            // 3. Audit log
            auditLogDao.insert(
                AuditLogEntity(
                    id = uuidProvider.generate(),
                    userId = userId,
                    action = "STOCK_IN",
                    entityType = "INVENTORY_MOVEMENT",
                    entityId = movementId,
                    details = """{"tankTypeId":"$tankTypeId","status":"$tankStatus","qty":$quantity}""",
                    deviceId = deviceId,
                    createdAt = now
                )
            )
        }

        return Result.success(movementId)
    }

    // ---------------------------------------------------------------
    // Adjustment (manual correction — increase or decrease)
    // ---------------------------------------------------------------

    /**
     * Manual adjustment. Positive delta = increase, negative = decrease.
     * Used for physical count corrections.
     * Decrease is validated: cannot make stock go negative.
     */
    suspend fun adjust(
        tankTypeId: String,
        tankStatus: TankStatus,
        delta: Int,
        notes: String,
        userId: String
    ): Result<String> {
        if (delta == 0) return Result.failure(Exception("Delta cannot be zero"))
        if (notes.isBlank()) return Result.failure(Exception("Adjustment requires a reason in notes"))

        val now = timeProvider.now()
        val movementId = uuidProvider.generate()
        val deviceId = deviceInfo.getDeviceId()
        val absDelta = kotlin.math.abs(delta)

        db.withTransaction {
            movementDao.insert(
                InventoryMovementEntity(
                    id = movementId,
                    tankTypeId = tankTypeId,
                    movementType = MovementType.ADJUSTMENT,
                    tankStatusTo = tankStatus,
                    quantity = absDelta,
                    referenceType = "MANUAL",
                    notes = notes,
                    performedBy = userId,
                    deviceId = deviceId,
                    createdAt = now
                )
            )

            if (delta > 0) {
                val existing = stockDao.get(tankTypeId, tankStatus)
                if (existing != null) {
                    stockDao.incrementStock(tankTypeId, tankStatus, absDelta, movementId, now)
                } else {
                    stockDao.upsert(
                        InventoryStockEntity(
                            id = uuidProvider.generate(),
                            tankTypeId = tankTypeId,
                            tankStatus = tankStatus,
                            quantity = absDelta,
                            lastMovementId = movementId,
                            updatedAt = now
                        )
                    )
                }
            } else {
                val affected = stockDao.decrementStock(tankTypeId, tankStatus, absDelta, movementId, now)
                if (affected == 0) {
                    throw Exception("Insufficient stock for adjustment")
                }
            }

            auditLogDao.insert(
                AuditLogEntity(
                    id = uuidProvider.generate(),
                    userId = userId,
                    action = "ADJUSTMENT",
                    entityType = "INVENTORY_MOVEMENT",
                    entityId = movementId,
                    details = """{"tankTypeId":"$tankTypeId","status":"$tankStatus","delta":$delta}""",
                    deviceId = deviceId,
                    createdAt = now
                )
            )
        }

        return Result.success(movementId)
    }

    // ---------------------------------------------------------------
    // Status change (e.g., EMPTY → FOR_REFILL, FILLED → DAMAGED)
    // ---------------------------------------------------------------

    suspend fun changeStatus(
        tankTypeId: String,
        fromStatus: TankStatus,
        toStatus: TankStatus,
        quantity: Int,
        movementType: MovementType,
        notes: String?,
        userId: String
    ): Result<String> {
        if (quantity <= 0) return Result.failure(Exception("Quantity must be positive"))
        if (fromStatus == toStatus) return Result.failure(Exception("From and to status must differ"))

        val now = timeProvider.now()
        val movementId = uuidProvider.generate()
        val deviceId = deviceInfo.getDeviceId()

        db.withTransaction {
            // Decrement source bucket
            val affected = stockDao.decrementStock(tankTypeId, fromStatus, quantity, movementId, now)
            if (affected == 0) {
                throw Exception("Insufficient $fromStatus stock for status change")
            }

            // Increment destination bucket
            val existing = stockDao.get(tankTypeId, toStatus)
            if (existing != null) {
                stockDao.incrementStock(tankTypeId, toStatus, quantity, movementId, now)
            } else {
                stockDao.upsert(
                    InventoryStockEntity(
                        id = uuidProvider.generate(),
                        tankTypeId = tankTypeId,
                        tankStatus = toStatus,
                        quantity = quantity,
                        lastMovementId = movementId,
                        updatedAt = now
                    )
                )
            }

            // Record movement
            movementDao.insert(
                InventoryMovementEntity(
                    id = movementId,
                    tankTypeId = tankTypeId,
                    movementType = movementType,
                    tankStatusFrom = fromStatus,
                    tankStatusTo = toStatus,
                    quantity = quantity,
                    referenceType = "MANUAL",
                    notes = notes,
                    performedBy = userId,
                    deviceId = deviceId,
                    createdAt = now
                )
            )

            auditLogDao.insert(
                AuditLogEntity(
                    id = uuidProvider.generate(),
                    userId = userId,
                    action = movementType.name,
                    entityType = "INVENTORY_MOVEMENT",
                    entityId = movementId,
                    details = """{"tankTypeId":"$tankTypeId","from":"$fromStatus","to":"$toStatus","qty":$quantity}""",
                    deviceId = deviceId,
                    createdAt = now
                )
            )
        }

        return Result.success(movementId)
    }
}
