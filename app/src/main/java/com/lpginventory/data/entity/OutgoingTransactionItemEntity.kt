package com.lpginventory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lpginventory.data.model.TankStatus

@Entity(
    tableName = "outgoing_transaction_items",
    indices = [
        Index(value = ["transaction_id"]),
        Index(value = ["transaction_id", "tank_type_id", "tank_status"], unique = true)
    ],
    foreignKeys = [
        ForeignKey(
            entity = OutgoingTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transaction_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TankTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["tank_type_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class OutgoingTransactionItemEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "transaction_id")
    val transactionId: String,

    @ColumnInfo(name = "tank_type_id")
    val tankTypeId: String,

    @ColumnInfo(name = "tank_status")
    val tankStatus: TankStatus,

    @ColumnInfo(name = "quantity")
    val quantity: Int,

    @ColumnInfo(name = "notes")
    val notes: String? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: String
)
