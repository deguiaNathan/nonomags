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
    tableName = "audit_logs",
    indices = [
        Index(value = ["entity_type", "entity_id"]),
        Index(value = ["created_at"]),
        Index(value = ["user_id"]),
        Index(value = ["device_id"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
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
data class AuditLogEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "server_id")
    val serverId: String? = null,

    @ColumnInfo(name = "user_id")
    val userId: String,

    @ColumnInfo(name = "action")
    val action: String,

    @ColumnInfo(name = "entity_type")
    val entityType: String,

    @ColumnInfo(name = "entity_id")
    val entityId: String,

    @ColumnInfo(name = "details")
    val details: String? = null,

    @ColumnInfo(name = "device_id")
    val deviceId: String,

    @ColumnInfo(name = "created_at")
    val createdAt: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
