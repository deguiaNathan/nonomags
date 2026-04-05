package com.lpginventory.data.repository

import com.lpginventory.data.dao.ReceiptLogDao
import com.lpginventory.data.dao.SignatureRecordDao
import com.lpginventory.data.entity.ReceiptLogEntity
import com.lpginventory.data.entity.SignatureRecordEntity
import kotlinx.coroutines.flow.Flow

/**
 * Read-only access to finalized receipt logs and their signatures.
 *
 * This repository deliberately has NO update or delete methods.
 * Receipt logs are immutable by design. The only mutation path
 * is through OutgoingTransactionRepository.createReversal().
 */
class ReceiptRepository(
    private val receiptLogDao: ReceiptLogDao,
    private val signatureDao: SignatureRecordDao
) {
    fun observeAll(limit: Int = 50, offset: Int = 0): Flow<List<ReceiptLogEntity>> =
        receiptLogDao.observeAll(limit, offset)

    fun observeByDateRange(from: String, to: String): Flow<List<ReceiptLogEntity>> =
        receiptLogDao.observeByDateRange(from, to)

    fun search(query: String): Flow<List<ReceiptLogEntity>> =
        receiptLogDao.search(query)

    suspend fun getById(id: String): ReceiptLogEntity? =
        receiptLogDao.getById(id)

    suspend fun getByReceiptNumber(receiptNumber: String): ReceiptLogEntity? =
        receiptLogDao.getByReceiptNumber(receiptNumber)

    suspend fun getSignature(signatureId: String): SignatureRecordEntity? =
        signatureDao.getById(signatureId)
}
