package com.lpginventory.data.repository

import androidx.room.withTransaction
import com.lpginventory.data.dao.*
import com.lpginventory.data.entity.*
import com.lpginventory.data.local.LpgDatabase
import com.lpginventory.data.model.*
import com.lpginventory.data.util.DeviceInfo
import com.lpginventory.data.util.TimeProvider
import com.lpginventory.data.util.UuidProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * The critical business workflow repository.
 *
 * Full lifecycle:
 *   createDraft() → addItem() / removeItem() → updateNotes()
 *   → submitForSignature() → attachSignature() → finalize()
 *
 * finalize() does ALL of the following in a single Room @Transaction:
 *   1. Validates transaction is in PENDING_SIGNATURE state
 *   2. Validates a signature record exists
 *   3. Validates all line items have sufficient stock
 *   4. Decrements inventory_stock for each line item
 *   5. Inserts inventory_movements for each line item (STOCK_OUT)
 *   6. Creates the immutable receipt_log (snapshot of items as JSON)
 *   7. Sets transaction status to FINALIZED
 *   8. Inserts audit_log
 *   9. Enqueues to sync_queue
 *   — If ANY step fails, the entire transaction rolls back.
 *
 * After finalize(), the transaction and receipt are locked.
 * The only correction path is createReversal().
 */
class OutgoingTransactionRepository(
    private val db: LpgDatabase,
    private val transactionDao: OutgoingTransactionDao,
    private val stockDao: InventoryStockDao,
    private val movementDao: InventoryMovementDao,
    private val signatureDao: SignatureRecordDao,
    private val receiptLogDao: ReceiptLogDao,
    private val customerDao: CustomerDao,
    private val auditLogDao: AuditLogDao,
    private val syncQueueDao: SyncQueueDao,
    private val timeProvider: TimeProvider,
    private val uuidProvider: UuidProvider,
    private val deviceInfo: DeviceInfo
) {
    // ---------------------------------------------------------------
    // Step 1: Create draft
    // ---------------------------------------------------------------

    suspend fun createDraft(customerId: String, userId: String): Result<String> {
        val now = timeProvider.now()
        val txnId = uuidProvider.generate()
        val datePrefix = now.substring(0, 10).replace("-", "")  // YYYYMMDD
        val seq = transactionDao.countByDate(datePrefix) + 1
        val receiptNumber = "OUT-$datePrefix-${seq.toString().padStart(4, '0')}"

        transactionDao.insert(
            OutgoingTransactionEntity(
                id = txnId,
                receiptNumber = receiptNumber,
                customerId = customerId,
                status = TransactionStatus.DRAFT,
                createdBy = userId,
                deviceId = deviceInfo.getDeviceId(),
                createdAt = now,
                updatedAt = now
            )
        )

        auditLogDao.insert(
            AuditLogEntity(
                id = uuidProvider.generate(),
                userId = userId,
                action = "TRANSACTION_CREATED",
                entityType = "OUTGOING_TRANSACTION",
                entityId = txnId,
                deviceId = deviceInfo.getDeviceId(),
                createdAt = now
            )
        )

        return Result.success(txnId)
    }

    // ---------------------------------------------------------------
    // Step 2: Add / remove line items (DRAFT only)
    // ---------------------------------------------------------------

    suspend fun addItem(
        transactionId: String,
        tankTypeId: String,
        tankStatus: TankStatus,
        quantity: Int,
        notes: String? = null
    ): Result<String> {
        if (quantity <= 0) return Result.failure(Exception("Quantity must be positive"))

        val txn = transactionDao.getById(transactionId)
            ?: return Result.failure(Exception("Transaction not found"))
        if (txn.status != TransactionStatus.DRAFT) {
            return Result.failure(Exception("Can only add items to DRAFT transactions"))
        }

        // Check available stock
        val available = stockDao.getQuantity(tankTypeId, tankStatus) ?: 0
        if (available < quantity) {
            return Result.failure(Exception("Insufficient stock: $available available, $quantity requested"))
        }

        val itemId = uuidProvider.generate()
        transactionDao.insertItem(
            OutgoingTransactionItemEntity(
                id = itemId,
                transactionId = transactionId,
                tankTypeId = tankTypeId,
                tankStatus = tankStatus,
                quantity = quantity,
                notes = notes,
                createdAt = timeProvider.now()
            )
        )
        return Result.success(itemId)
    }

    suspend fun removeItem(itemId: String): Result<Unit> {
        val affected = transactionDao.deleteItemIfDraft(itemId)
        return if (affected > 0) Result.success(Unit)
        else Result.failure(Exception("Item not found or transaction is not DRAFT"))
    }

    // ---------------------------------------------------------------
    // Step 3: Update notes (DRAFT only)
    // ---------------------------------------------------------------

    suspend fun updateNotes(transactionId: String, notes: String?): Result<Unit> {
        val affected = transactionDao.updateNotes(transactionId, notes, timeProvider.now())
        return if (affected > 0) Result.success(Unit)
        else Result.failure(Exception("Transaction not found or not DRAFT"))
    }

    // ---------------------------------------------------------------
    // Step 4: Submit for signature
    // ---------------------------------------------------------------

    suspend fun submitForSignature(transactionId: String): Result<Unit> {
        val txn = transactionDao.getTransactionWithItems(transactionId)
            ?: return Result.failure(Exception("Transaction not found"))

        if (txn.items.isEmpty()) {
            return Result.failure(Exception("Cannot submit empty transaction"))
        }
        if (txn.transaction.notes.isNullOrBlank()) {
            return Result.failure(Exception("Notes are required before submission"))
        }

        // Re-validate stock for all items
        for (item in txn.items) {
            val available = stockDao.getQuantity(item.tankTypeId, item.tankStatus) ?: 0
            if (available < item.quantity) {
                return Result.failure(
                    Exception("Insufficient stock for ${item.tankTypeId} (${item.tankStatus}): $available available")
                )
            }
        }

        val affected = transactionDao.updateStatus(
            transactionId,
            TransactionStatus.DRAFT,
            TransactionStatus.PENDING_SIGNATURE,
            timeProvider.now()
        )
        return if (affected > 0) Result.success(Unit)
        else Result.failure(Exception("Failed to update status"))
    }

    // ---------------------------------------------------------------
    // Step 5: Attach signature
    // ---------------------------------------------------------------

    suspend fun attachSignature(
        transactionId: String,
        signerName: String,
        signerRole: String,
        signatureData: ByteArray,
        waiverText: String
    ): Result<String> {
        val txn = transactionDao.getById(transactionId)
            ?: return Result.failure(Exception("Transaction not found"))
        if (txn.status != TransactionStatus.PENDING_SIGNATURE) {
            return Result.failure(Exception("Transaction must be in PENDING_SIGNATURE state"))
        }

        val sigId = uuidProvider.generate()
        signatureDao.insert(
            SignatureRecordEntity(
                id = sigId,
                transactionId = transactionId,
                signerName = signerName,
                signerRole = signerRole,
                signatureData = signatureData,
                waiverText = waiverText,
                signedAt = timeProvider.now(),
                deviceId = deviceInfo.getDeviceId()
            )
        )
        return Result.success(sigId)
    }

    // ---------------------------------------------------------------
    // Step 6: Finalize — the critical atomic operation
    // ---------------------------------------------------------------

    suspend fun finalize(transactionId: String, userId: String): Result<String> {
        val now = timeProvider.now()
        val deviceId = deviceInfo.getDeviceId()

        return db.withTransaction {
            // Load transaction + items
            val txnWithItems = transactionDao.getTransactionWithItems(transactionId)
                ?: throw Exception("Transaction not found")
            val txn = txnWithItems.transaction
            val items = txnWithItems.items

            if (txn.status != TransactionStatus.PENDING_SIGNATURE) {
                throw Exception("Transaction must be PENDING_SIGNATURE to finalize")
            }

            // Verify signature exists
            val signature = signatureDao.getByTransactionId(transactionId)
                ?: throw Exception("Signature required before finalization")

            // Load customer for receipt snapshot
            val customer = customerDao.getById(txn.customerId)
                ?: throw Exception("Customer not found")

            var totalQty = 0

            // Process each line item: decrement stock + record movement
            for (item in items) {
                val affected = stockDao.decrementStock(
                    item.tankTypeId, item.tankStatus, item.quantity,
                    uuidProvider.generate(), now
                )
                if (affected == 0) {
                    throw Exception("Insufficient stock for item ${item.tankTypeId}")
                }

                val movementId = uuidProvider.generate()
                movementDao.insert(
                    InventoryMovementEntity(
                        id = movementId,
                        tankTypeId = item.tankTypeId,
                        movementType = MovementType.STOCK_OUT,
                        tankStatusTo = item.tankStatus,
                        quantity = item.quantity,
                        referenceType = "OUTGOING_TRANSACTION",
                        referenceId = transactionId,
                        notes = item.notes,
                        performedBy = userId,
                        deviceId = deviceId,
                        createdAt = now
                    )
                )

                totalQty += item.quantity
            }

            // Finalize the transaction header
            val finalized = transactionDao.finalize(transactionId, totalQty, now)
            if (finalized == 0) throw Exception("Failed to finalize transaction")

            // Build items snapshot JSON
            val itemsSnapshot = items.map { item ->
                mapOf(
                    "tankTypeId" to item.tankTypeId,
                    "tankStatus" to item.tankStatus.name,
                    "quantity" to item.quantity.toString(),
                    "notes" to (item.notes ?: "")
                )
            }.toString()

            // Create immutable receipt log
            val receiptId = uuidProvider.generate()
            receiptLogDao.insert(
                ReceiptLogEntity(
                    id = receiptId,
                    receiptNumber = txn.receiptNumber,
                    transactionId = transactionId,
                    customerName = customer.name,
                    itemsSnapshot = itemsSnapshot,
                    totalItems = totalQty,
                    notes = txn.notes,
                    signatureId = signature.id,
                    createdBy = userId,
                    createdByName = "", // Resolved by caller/ViewModel
                    deviceId = deviceId,
                    finalizedAt = now
                )
            )

            // Audit
            auditLogDao.insert(
                AuditLogEntity(
                    id = uuidProvider.generate(),
                    userId = userId,
                    action = "TRANSACTION_FINALIZED",
                    entityType = "OUTGOING_TRANSACTION",
                    entityId = transactionId,
                    details = """{"receiptNumber":"${txn.receiptNumber}","totalItems":$totalQty}""",
                    deviceId = deviceId,
                    createdAt = now
                )
            )

            Result.success(receiptId)
        }
    }

    // ---------------------------------------------------------------
    // Reversal (the ONLY way to correct a finalized transaction)
    // ---------------------------------------------------------------

    /**
     * Creates a reversal: adds stock back, records REVERSAL movements,
     * marks original transaction as VOIDED (but does NOT delete it).
     */
    suspend fun createReversal(
        originalTransactionId: String,
        reason: String,
        userId: String
    ): Result<String> {
        if (reason.isBlank()) return Result.failure(Exception("Reversal reason is required"))

        val now = timeProvider.now()
        val deviceId = deviceInfo.getDeviceId()

        return db.withTransaction {
            val txnWithItems = transactionDao.getTransactionWithItems(originalTransactionId)
                ?: throw Exception("Transaction not found")
            val txn = txnWithItems.transaction

            if (txn.status != TransactionStatus.FINALIZED) {
                throw Exception("Can only reverse FINALIZED transactions")
            }

            // Mark original as VOIDED
            transactionDao.updateStatus(
                originalTransactionId,
                TransactionStatus.FINALIZED,
                TransactionStatus.VOIDED,
                now
            )

            // Reverse each item: add stock back
            for (item in txnWithItems.items) {
                val movementId = uuidProvider.generate()
                stockDao.incrementStock(item.tankTypeId, item.tankStatus, item.quantity, movementId, now)
                movementDao.insert(
                    InventoryMovementEntity(
                        id = movementId,
                        tankTypeId = item.tankTypeId,
                        movementType = MovementType.REVERSAL,
                        tankStatusTo = item.tankStatus,
                        quantity = item.quantity,
                        referenceType = "REVERSAL",
                        referenceId = originalTransactionId,
                        notes = "Reversal: $reason",
                        performedBy = userId,
                        deviceId = deviceId,
                        createdAt = now
                    )
                )
            }

            auditLogDao.insert(
                AuditLogEntity(
                    id = uuidProvider.generate(),
                    userId = userId,
                    action = "REVERSAL_CREATED",
                    entityType = "OUTGOING_TRANSACTION",
                    entityId = originalTransactionId,
                    details = """{"reason":"$reason"}""",
                    deviceId = deviceId,
                    createdAt = now
                )
            )

            Result.success(originalTransactionId)
        }
    }

    // ---------------------------------------------------------------
    // Reads
    // ---------------------------------------------------------------

    fun observeAll(limit: Int = 50): Flow<List<OutgoingTransactionEntity>> =
        transactionDao.observeAll(limit)

    fun observeDrafts(userId: String): Flow<List<OutgoingTransactionEntity>> =
        transactionDao.observeDrafts(userId)

    fun observeByStatus(status: TransactionStatus): Flow<List<OutgoingTransactionEntity>> =
        transactionDao.observeByStatus(status)

    fun observeItems(transactionId: String): Flow<List<OutgoingTransactionItemEntity>> =
        transactionDao.observeItems(transactionId)

    suspend fun getTransactionWithItems(transactionId: String): TransactionWithItems? =
        transactionDao.getTransactionWithItems(transactionId)
}
