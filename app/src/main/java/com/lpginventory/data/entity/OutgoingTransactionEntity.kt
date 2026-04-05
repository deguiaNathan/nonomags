package com.lpginventory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lpginventory.data.model.SyncStatus
import com.lpginventory.data.model.TransactionStatus

@Entity(
    tableName = "outgoing_transactions",
    indices = [
        Index(value = ["status"]),
        Index(value = ["created_at"]),
        Index(value = ["receipt_number"], unique = true),
        Index(value = ["customer_id"]),
        Index(value = ["truck_id"]),
        Index(value = ["created_by"]),
        Index(value = ["device_id"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customer_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = TruckEntity::class,
            parentColumns = ["id"],
            childColumns = ["truck_id"],
            onDelete = ForeignKey.SET_NULL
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
data class OutgoingTransactionEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "server_id")
    val serverId: String? = null,

    @ColumnInfo(name = "receipt_number")
    val receiptNumber: String,

    @ColumnInfo(name = "customer_id")
    val customerId: String,

    @ColumnInfo(name = "truck_id")
    val truckId: String? = null,

    @ColumnInfo(name = "status", defaultValue = "DRAFT")
    val status: TransactionStatus = TransactionStatus.DRAFT,

    @ColumnInfo(name = "notes")
    val notes: String? = null,

    @ColumnInfo(name = "total_items", defaultValue = "0")
    val totalItems: Int = 0,

    @ColumnInfo(name = "created_by")
    val createdBy: String,

    @ColumnInfo(name = "finalized_at")
    val finalizedAt: String? = null,

    @ColumnInfo(name = "device_id")
    val deviceId: String,

    @ColumnInfo(name = "created_at")
    val createdAt: String,

    @ColumnInfo(name = "updated_at")
    val updatedAt: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
