package com.lpginventory.data.model

enum class UserRole {
    OWNER,
    ADMIN,
    STORE_MANAGER,
    STAFF,
    DRIVER
}

enum class TankStatus {
    FILLED,
    EMPTY,
    FOR_REFILL,
    DAMAGED,
    FOR_RETURN
}

enum class MovementType {
    STOCK_IN,
    STOCK_OUT,
    ADJUSTMENT,
    REVERSAL,
    RETURN_IN,
    REFILL_SEND,
    REFILL_RECEIVE,
    DAMAGE_OUT
}

enum class TransactionStatus {
    DRAFT,
    PENDING_SIGNATURE,
    FINALIZED,
    VOIDED
}

enum class SyncStatus {
    PENDING,
    IN_PROGRESS,
    SYNCED,
    FAILED
}

enum class DeviceStatus {
    ACTIVE,
    REVOKED,
    LOST
}
