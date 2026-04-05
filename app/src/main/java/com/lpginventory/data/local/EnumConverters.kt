package com.lpginventory.data.local

import androidx.room.TypeConverter
import com.lpginventory.data.model.*

class EnumConverters {

    // --- UserRole ---
    @TypeConverter
    fun fromUserRole(value: UserRole): String = value.name

    @TypeConverter
    fun toUserRole(value: String): UserRole = UserRole.valueOf(value)

    // --- TankStatus ---
    @TypeConverter
    fun fromTankStatus(value: TankStatus): String = value.name

    @TypeConverter
    fun toTankStatus(value: String): TankStatus = TankStatus.valueOf(value)

    // --- MovementType ---
    @TypeConverter
    fun fromMovementType(value: MovementType): String = value.name

    @TypeConverter
    fun toMovementType(value: String): MovementType = MovementType.valueOf(value)

    // --- TransactionStatus ---
    @TypeConverter
    fun fromTransactionStatus(value: TransactionStatus): String = value.name

    @TypeConverter
    fun toTransactionStatus(value: String): TransactionStatus = TransactionStatus.valueOf(value)

    // --- SyncStatus ---
    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = SyncStatus.valueOf(value)

    // --- DeviceStatus ---
    @TypeConverter
    fun fromDeviceStatus(value: DeviceStatus): String = value.name

    @TypeConverter
    fun toDeviceStatus(value: String): DeviceStatus = DeviceStatus.valueOf(value)
}
