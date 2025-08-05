package com.example.expensetracker.data.dao

import androidx.room.*
import com.example.expensetracker.data.model.Group
import com.example.expensetracker.data.model.GroupMember
import com.example.expensetracker.data.model.GroupWithMembers
import com.example.expensetracker.data.model.User // Add this import if GroupWithMembers or other parts implicitly use User
import kotlinx.coroutines.flow.Flow

@Dao
interface GroupDao {
    @Insert
    suspend fun insertGroup(group: Group): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE) // Added OnConflictStrategy for safety
    suspend fun insertGroupMembers(groupMembers: List<GroupMember>)

    @Update
    suspend fun updateGroup(group: Group)

    @Delete
    suspend fun deleteGroup(group: Group)

    @Query("DELETE FROM group_member_table WHERE groupId = :groupId") // Changed circleId to groupId for consistency
    suspend fun deleteGroupMembersForGroup(groupId: Long)

    @Query("DELETE FROM group_member_table WHERE groupId = :groupId AND userId = :userId") // Changed circleId to groupId
    suspend fun deleteGroupMember(groupId: Long, userId: Long)

    @Transaction
    @Query("SELECT C.* FROM `group_table` AS C ORDER BY C.createdAt DESC")
    fun getAllGroupsWithMembers(): Flow<List<GroupWithMembers>>

    @Transaction
    @Query("SELECT C.* FROM `group_table` AS C WHERE C.groupId = :groupId") // Changed circleId to groupId
    fun getGroupWithMembers(groupId: Long): Flow<GroupWithMembers?>

    @Query("SELECT * FROM group_member_table WHERE groupId = :groupId")
    fun getGroupMembers(groupId: Long): Flow<List<GroupMember>>



    @Query("DELETE FROM group_table WHERE groupId = :groupId")
    suspend fun deleteGroupById(groupId: Long)
}