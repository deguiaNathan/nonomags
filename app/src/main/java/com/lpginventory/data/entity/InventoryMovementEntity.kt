package com.lpginventory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lpginventory.data.model.MovementType
import com.lpginventory.data.model.SyncStatus
import com.lpginventory.data.model.TankStatus

/**
 * IMMUTABLE TABLE.
 * The DAO for this entity exposes ONLY @Insert and @Query.
 * No @Update. No @Delete. This is enforced by design.
 */
@Entity(
    tableName = "inventory_movements",
    indices = [
        Index(value = ["reference_type", "reference_id"]),
        Index(value = ["created_at"]),
        Index(value = ["tank_type_id"]),
        Index(value = ["performed_by"]),
        Index(value = ["device_id"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = TankTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["tank_type_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["performed_by"],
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
data class InventoryMovementEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "server_id")
    val serverId: String? = null,

    @ColumnInfo(name = "tank_type_id")
    val tankTypeId: String,

    @ColumnInfo(name = "movement_type")
    val movementType: MovementType,

    @ColumnInfo(name = "tank_status_from")
    val tankStatusFrom: TankStatus? = null,

    @ColumnInfo(name = "tank_status_to")
    val tankStatusTo: TankStatus,

    @ColumnInfo(name = "quantity")
    val quantity: Int,

    @ColumnInfo(name = "reference_type")
    val referenceType: String? = null,

    @ColumnInfo(name = "reference_id")
    val referenceId: String? = null,

    @ColumnInfo(name = "notes")
    val notes: String? = null,

    @ColumnInfo(name = "performed_by")
    val performedBy: String,

    @ColumnInfo(name = "device_id")
    val deviceId: String,

    @ColumnInfo(name = "created_at")
    val createdAt: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
