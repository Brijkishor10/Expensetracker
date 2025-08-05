package com.example.expensetracker.data.dao

import androidx.room.*
import com.example.expensetracker.data.model.Settlement
import kotlinx.coroutines.flow.Flow

@Dao
interface SettlementDao {
    @Insert
    suspend fun insertSettlement(settlement: Settlement)

    @Update
    suspend fun updateSettlement(settlement: Settlement)

    @Delete
    suspend fun deleteSettlement(settlement: Settlement)

    @Query("SELECT * FROM settlements ORDER BY settlementDate DESC")
    fun getAllSettlements(): Flow<List<Settlement>>

    @Query("SELECT * FROM settlements WHERE payerId = :userId OR receiverId = :userId ORDER BY settlementDate DESC")
    fun getSettlementsForUser(userId: Long): Flow<List<Settlement>>


    @Query("SELECT * FROM settlements WHERE groupId = :groupId ORDER BY settlementDate DESC")
    fun getSettlementsForGroup(groupId: Long): Flow<List<Settlement>>
}