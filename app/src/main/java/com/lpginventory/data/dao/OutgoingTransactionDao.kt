package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.lpginventory.data.entity.OutgoingTransactionEntity
import com.lpginventory.data.entity.OutgoingTransactionItemEntity
import com.lpginventory.data.model.SyncStatus
import com.lpginventory.data.model.TransactionStatus
import kotlinx.coroutines.flow.Flow

data class TransactionWithItems(
    val transaction: OutgoingTransactionEntity,
    val items: List<OutgoingTransactionItemEntity>
)

@Dao
interface OutgoingTransactionDao {

    // --- Transaction header ---

    @Insert
    suspend fun insert(transaction: OutgoingTransactionEntity)

    /**
     * Only updates DRAFT transactions. Finalized records are protected.
     */
    @Query("""
        UPDATE outgoing_transactions
        SET notes = :notes, updated_at = :now, sync_status = 'PENDING'
        WHERE id = :id AND status = 'DRAFT'
    """)
    suspend fun updateNotes(id: String, notes: String?, now: String): Int

    @Query("""
        UPDATE outgoing_transactions
        SET status = :newStatus, updated_at = :now, sync_status = 'PENDING'
        WHERE id = :id AND status = :expectedCurrentStatus
    """)
    suspend fun updateStatus(
        id: String,
        expectedCurrentStatus: TransactionStatus,
        newStatus: TransactionStatus,
        now: String
    ): Int

    @Query("""
        UPDATE outgoing_transactions
        SET status = 'FINALIZED',
            finalized_at = :now,
            total_items = :totalItems,
            updated_at = :now,
            sync_status = 'PENDING'
        WHERE id = :id AND status = 'PENDING_SIGNATURE'
    """)
    suspend fun finalize(id: String, totalItems: Int, now: String): Int

    @Query("SELECT * FROM outgoing_transactions WHERE id = :id")
    suspend fun getById(id: String): OutgoingTransactionEntity?

    @Query("SELECT * FROM outgoing_transactions WHERE receipt_number = :receiptNumber")
    suspend fun getByReceiptNumber(receiptNumber: String): OutgoingTransactionEntity?

    @Query("""
        SELECT * FROM outgoing_transactions
        ORDER BY created_at DESC
        LIMIT :limit OFFSET :offset
    """)
    fun observeAll(limit: Int, offset: Int = 0): Flow<List<OutgoingTransactionEntity>>

    @Query("""
        SELECT * FROM outgoing_transactions
        WHERE status = :status
        ORDER BY created_at DESC
    """)
    fun observeByStatus(status: TransactionStatus): Flow<List<OutgoingTransactionEntity>>

    @Query("SELECT * FROM outgoing_transactions WHERE status = 'DRAFT' AND created_by = :userId")
    fun observeDrafts(userId: String): Flow<List<OutgoingTransactionEntity>>

    // --- Line items ---

    @Insert
    suspend fun insertItem(item: OutgoingTransactionItemEntity)

    @Insert
    suspend fun insertItems(items: List<OutgoingTransactionItemEntity>)

    @Query("SELECT * FROM outgoing_transaction_items WHERE transaction_id = :transactionId")
    suspend fun getItems(transactionId: String): List<OutgoingTransactionItemEntity>

    @Query("SELECT * FROM outgoing_transaction_items WHERE transaction_id = :transactionId")
    fun observeItems(transactionId: String): Flow<List<OutgoingTransactionItemEntity>>

    /**
     * Only delete items from DRAFT transactions.
     */
    @Query("""
        DELETE FROM outgoing_transaction_items
        WHERE id = :itemId
          AND transaction_id IN (
              SELECT id FROM outgoing_transactions WHERE status = 'DRAFT'
          )
    """)
    suspend fun deleteItemIfDraft(itemId: String): Int

    @Query("""
        DELETE FROM outgoing_transaction_items
        WHERE transaction_id = :transactionId
          AND transaction_id IN (
              SELECT id FROM outgoing_transactions WHERE status = 'DRAFT'
          )
    """)
    suspend fun clearItemsIfDraft(transactionId: String): Int

    // --- Combined ---

    @Transaction
    suspend fun getTransactionWithItems(transactionId: String): TransactionWithItems? {
        val txn = getById(transactionId) ?: return null
        val items = getItems(transactionId)
        return TransactionWithItems(txn, items)
    }

    // --- Sync ---

    @Query("UPDATE outgoing_transactions SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)

    // --- Receipt number generation ---

    @Query("""
        SELECT COUNT(*) FROM outgoing_transactions
        WHERE receipt_number LIKE 'OUT-' || :datePrefix || '-%'
    """)
    suspend fun countByDate(datePrefix: String): Int
}
