package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.lpginventory.data.entity.ReceiptLogEntity
import com.lpginventory.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow

/**
 * IMMUTABLE DAO.
 * Only @Insert and @Query are exposed. No @Update. No @Delete.
 * This is the critical business rule: finalized receipts cannot be modified.
 */
@Dao
interface ReceiptLogDao {

    @Insert
    suspend fun insert(receipt: ReceiptLogEntity)

    @Query("SELECT * FROM receipt_logs WHERE id = :id")
    suspend fun getById(id: String): ReceiptLogEntity?

    @Query("SELECT * FROM receipt_logs WHERE receipt_number = :receiptNumber")
    suspend fun getByReceiptNumber(receiptNumber: String): ReceiptLogEntity?

    @Query("SELECT * FROM receipt_logs WHERE transaction_id = :transactionId")
    suspend fun getByTransactionId(transactionId: String): ReceiptLogEntity?

    @Query("""
        SELECT * FROM receipt_logs
        ORDER BY finalized_at DESC
        LIMIT :limit OFFSET :offset
    """)
    fun observeAll(limit: Int, offset: Int = 0): Flow<List<ReceiptLogEntity>>

    @Query("""
        SELECT * FROM receipt_logs
        WHERE finalized_at BETWEEN :from AND :to
        ORDER BY finalized_at DESC
    """)
    fun observeByDateRange(from: String, to: String): Flow<List<ReceiptLogEntity>>

    @Query("""
        SELECT * FROM receipt_logs
        WHERE customer_name LIKE '%' || :query || '%'
           OR receipt_number LIKE '%' || :query || '%'
        ORDER BY finalized_at DESC
    """)
    fun search(query: String): Flow<List<ReceiptLogEntity>>

    @Query("UPDATE receipt_logs SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)

    @Query("SELECT * FROM receipt_logs WHERE sync_status = :status ORDER BY finalized_at ASC")
    suspend fun getBySyncStatus(status: SyncStatus): List<ReceiptLogEntity>
}
