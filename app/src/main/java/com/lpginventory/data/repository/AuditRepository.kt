package com.lpginventory.data.repository

import com.lpginventory.data.dao.AuditLogDao
import com.lpginventory.data.entity.AuditLogEntity
import kotlinx.coroutines.flow.Flow

/**
 * Read-only access to the audit trail.
 * Only Owner/Admin roles should access this via the ViewModel.
 * Append is done internally by other repositories during operations.
 */
class AuditRepository(
    private val auditLogDao: AuditLogDao
) {
    fun observeRecent(limit: Int = 100, offset: Int = 0): Flow<List<AuditLogEntity>> =
        auditLogDao.observeRecent(limit, offset)

    fun observeByUser(userId: String, limit: Int = 100): Flow<List<AuditLogEntity>> =
        auditLogDao.observeByUser(userId, limit)

    fun observeByEntity(entityType: String, entityId: String): Flow<List<AuditLogEntity>> =
        auditLogDao.observeByEntity(entityType, entityId)
}
