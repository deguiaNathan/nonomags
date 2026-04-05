package com.lpginventory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lpginventory.data.model.DeviceStatus
import com.lpginventory.data.model.SyncStatus

@Entity(
    tableName = "devices",
    indices = [
        Index(value = ["android_id"], unique = true),
        Index(value = ["status"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["registered_by"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class DeviceEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "device_name")
    val deviceName: String,

    @ColumnInfo(name = "android_id")
    val androidId: String,

    @ColumnInfo(name = "os_version")
    val osVersion: String,

    @ColumnInfo(name = "app_version")
    val appVersion: String,

    @ColumnInfo(name = "status")
    val status: DeviceStatus = DeviceStatus.ACTIVE,

    @ColumnInfo(name = "registered_by")
    val registeredBy: String,

    @ColumnInfo(name = "last_seen_at")
    val lastSeenAt: String,

    @ColumnInfo(name = "last_sync_at")
    val lastSyncAt: String? = null,

    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,

    @ColumnInfo(name = "created_at")
    val createdAt: String,

    @ColumnInfo(name = "updated_at")
    val updatedAt: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
