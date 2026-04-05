package com.lpginventory.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.lpginventory.data.dao.*
import com.lpginventory.data.entity.*

@Database(
    entities = [
        UserEntity::class,
        DeviceEntity::class,
        TankTypeEntity::class,
        CustomerEntity::class,
        TruckEntity::class,
        InventoryStockEntity::class,
        InventoryMovementEntity::class,
        OutgoingTransactionEntity::class,
        OutgoingTransactionItemEntity::class,
        SignatureRecordEntity::class,
        ReceiptLogEntity::class,
        AuditLogEntity::class,
        SyncQueueEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(EnumConverters::class)
abstract class LpgDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun deviceDao(): DeviceDao
    abstract fun tankTypeDao(): TankTypeDao
    abstract fun customerDao(): CustomerDao
    abstract fun truckDao(): TruckDao
    abstract fun inventoryStockDao(): InventoryStockDao
    abstract fun inventoryMovementDao(): InventoryMovementDao
    abstract fun outgoingTransactionDao(): OutgoingTransactionDao
    abstract fun signatureRecordDao(): SignatureRecordDao
    abstract fun receiptLogDao(): ReceiptLogDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun syncQueueDao(): SyncQueueDao
}
