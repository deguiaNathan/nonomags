package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.lpginventory.data.entity.SignatureRecordEntity
import com.lpginventory.data.model.SyncStatus

/**
 * Signatures are write-once. No @Update or @Delete.
 */
@Dao
interface SignatureRecordDao {

    @Insert
    suspend fun insert(signature: SignatureRecordEntity)

    @Query("SELECT * FROM signature_records WHERE id = :id")
    suspend fun getById(id: String): SignatureRecordEntity?

    @Query("SELECT * FROM signature_records WHERE transaction_id = :transactionId")
    suspend fun getByTransactionId(transactionId: String): SignatureRecordEntity?

    @Query("UPDATE signature_records SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)
}
