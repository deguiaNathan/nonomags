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
    tableName = "signature_records",
    indices = [
        Index(value = ["transaction_id"], unique = true),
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
            entity = DeviceEntity::class,
            parentColumns = ["id"],
            childColumns = ["device_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class SignatureRecordEntity(
    @PrimaryKey
    val id: String,

    @ColumnInfo(name = "server_id")
    val serverId: String? = null,

    @ColumnInfo(name = "transaction_id")
    val transactionId: String,

    @ColumnInfo(name = "signer_name")
    val signerName: String,

    @ColumnInfo(name = "signer_role")
    val signerRole: String,

    @ColumnInfo(name = "signature_data")
    val signatureData: ByteArray,

    @ColumnInfo(name = "waiver_text")
    val waiverText: String,

    @ColumnInfo(name = "signed_at")
    val signedAt: String,

    @ColumnInfo(name = "device_id")
    val deviceId: String,

    @ColumnInfo(name = "sync_status", defaultValue = "PENDING")
    val syncStatus: SyncStatus = SyncStatus.PENDING
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SignatureRecordEntity) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}
