package com.lpginventory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lpginventory.data.model.SyncStatus

/**
 * IMMUTABLE TABLE.
 * The DAO for this entity exposes ONLY @Insert and @Query.
 * No @Update. No @Delete. This is enforced by design.
 */
@Entity(
    tableName = "receipt_logs",
    indices = [
        Index(value = ["finalized_at"]),
        Index(value = ["receipt_number"], unique = true),
        Index(value = ["transaction_id"], unique = true),
        Index(value = ["signature_id"]),
        Index(value = ["created_by"]),
        Index(value = ["device_id"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = OutgoingTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transaction_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = SignatureRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["signature_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["created_by"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = DeviceEntity::class,
            parentColumns = ["id"],
            childColumns = ["device_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class ReceiptLogEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "server_id")
    val serverId: String? = null,

    @ColumnInfo(name = "receipt_number")
    val receiptNumber: String,

    @ColumnInfo(name = "transaction_id")
    val transactionId: String,

    @ColumnInfo(name = "customer_name")
    val customerName: String,

    @ColumnInfo(name = "truck_plate")
    val truckPlate: String? = null,

    @ColumnInfo(name = "items_snapshot")
    val itemsSnapshot: String,

    @ColumnInfo(name = "total_items")
    val totalItems: Int,

    @ColumnInfo(name = "notes")
    val notes: String? = null,

    @ColumnInfo(name = "signature_id")
    val signatureId: String,

    @ColumnInfo(name = "created_by")
    val createdBy: String,

    @ColumnInfo(name = "created_by_name")
    val createdByName: String,

    @ColumnInfo(name = "device_id")
    val deviceId: String,

    @ColumnInfo(name = "finalized_at")
    val finalizedAt: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
