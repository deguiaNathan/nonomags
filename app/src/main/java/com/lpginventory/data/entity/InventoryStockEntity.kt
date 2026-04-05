package com.lpginventory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lpginventory.data.model.SyncStatus
import com.lpginventory.data.model.TankStatus

@Entity(
    tableName = "inventory_stock",
    indices = [
        Index(value = ["tank_type_id", "tank_status"], unique = true),
        Index(value = ["tank_type_id"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = TankTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["tank_type_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class InventoryStockEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "tank_type_id")
    val tankTypeId: String,

    @ColumnInfo(name = "tank_status")
    val tankStatus: TankStatus,

    @ColumnInfo(name = "quantity")
    val quantity: Int,

    @ColumnInfo(name = "last_movement_id")
    val lastMovementId: String? = null,

    @ColumnInfo(name = "updated_at")
    val updatedAt: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
