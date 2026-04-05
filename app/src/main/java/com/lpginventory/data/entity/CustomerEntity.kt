package com.lpginventory.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.lpginventory.data.model.SyncStatus

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "server_id")
    val serverId: String? = null,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "contact_number")
    val contactNumber: String? = null,

    @ColumnInfo(name = "address")
    val address: String? = null,

    @ColumnInfo(name = "is_active", defaultValue = "1")
    val isActive: Boolean = true,

    @ColumnInfo(name = "created_at")
    val createdAt: String,

    @ColumnInfo(name = "updated_at")
    val updatedAt: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
