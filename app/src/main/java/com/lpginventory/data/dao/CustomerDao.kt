package com.lpginventory.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.lpginventory.data.entity.CustomerEntity
import com.lpginventory.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(customer: CustomerEntity)

    @Update
    suspend fun update(customer: CustomerEntity)

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getById(id: String): CustomerEntity?

    @Query("SELECT * FROM customers WHERE is_active = 1 ORDER BY name ASC")
    fun observeActive(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE is_active = 1 ORDER BY name ASC")
    suspend fun getActive(): List<CustomerEntity>

    @Query("""
        SELECT * FROM customers
        WHERE is_active = 1 AND (name LIKE '%' || :query || '%' OR plate_number LIKE '%' || :query || '%')
        ORDER BY name ASC
    """)
    suspend fun search(query: String): List<CustomerEntity>

    @Query("UPDATE customers SET sync_status = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)
}
