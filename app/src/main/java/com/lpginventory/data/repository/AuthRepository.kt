package com.lpginventory.data.repository

import com.lpginventory.data.dao.AuditLogDao
import com.lpginventory.data.dao.UserDao
import com.lpginventory.data.entity.AuditLogEntity
import com.lpginventory.data.entity.UserEntity
import com.lpginventory.data.model.UserRole
import com.lpginventory.data.util.DeviceInfo
import com.lpginventory.data.util.TimeProvider
import com.lpginventory.data.util.UuidProvider
import kotlinx.coroutines.flow.Flow

/**
 * Handles login, session, PIN verification, and user management.
 *
 * Responsibilities:
 * - Authenticate user by username + password hash (offline check against Room)
 * - Maintain current session (logged-in user stored in memory + DataStore)
 * - Verify PIN for quick re-auth
 * - CRUD for users (owner/admin only)
 * - Log every LOGIN / LOGOUT to audit_logs
 */
class AuthRepository(
    private val userDao: UserDao,
    private val auditLogDao: AuditLogDao,
    private val timeProvider: TimeProvider,
    private val uuidProvider: UuidProvider,
    private val deviceInfo: DeviceInfo
) {
    suspend fun login(username: String, passwordHash: String): Result<UserEntity> {
        val user = userDao.getByUsername(username)
            ?: return Result.failure(Exception("User not found"))
        if (user.passwordHash != passwordHash) {
            return Result.failure(Exception("Invalid credentials"))
        }
        auditLogDao.insert(
            AuditLogEntity(
                id = uuidProvider.generate(),
                userId = user.id,
                action = "LOGIN",
                entityType = "USER",
                entityId = user.id,
                deviceId = deviceInfo.getDeviceId(),
                createdAt = timeProvider.now()
            )
        )
        return Result.success(user)
    }

    suspend fun verifyPin(userId: String, pinHash: String): Boolean {
        val user = userDao.getById(userId) ?: return false
        return user.pinHash == pinHash
    }

    suspend fun logout(userId: String) {
        auditLogDao.insert(
            AuditLogEntity(
                id = uuidProvider.generate(),
                userId = userId,
                action = "LOGOUT",
                entityType = "USER",
                entityId = userId,
                deviceId = deviceInfo.getDeviceId(),
                createdAt = timeProvider.now()
            )
        )
    }

    suspend fun createUser(user: UserEntity) {
        userDao.insert(user)
    }

    fun observeActiveUsers(): Flow<List<UserEntity>> = userDao.observeActiveUsers()

    suspend fun deactivateUser(userId: String) {
        userDao.deactivate(userId, timeProvider.now())
    }

    /**
     * Check if the current user's role can perform an action.
     * Owner/Admin: full access
     * Store Manager: create transactions, manage daily inventory, view logs
     * Staff: stock-in, view inventory
     * Driver: view assigned transactions only
     */
    fun canManageUsers(role: UserRole): Boolean =
        role == UserRole.OWNER || role == UserRole.ADMIN

    fun canCreateTransaction(role: UserRole): Boolean =
        role in listOf(UserRole.OWNER, UserRole.ADMIN, UserRole.STORE_MANAGER)

    fun canViewAuditLogs(role: UserRole): Boolean =
        role == UserRole.OWNER || role == UserRole.ADMIN

    fun canPerformStockIn(role: UserRole): Boolean =
        role != UserRole.DRIVER
}
