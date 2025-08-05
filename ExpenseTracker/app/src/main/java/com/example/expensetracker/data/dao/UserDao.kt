package com.example.expensetracker.data.dao
import androidx.room.*
import com.example.expensetracker.data.model.User
import kotlinx.coroutines.flow.Flow
@Dao
interface UserDao {
    @Insert suspend fun insertUser(user: User): Long
    @Update suspend fun updateUser(user: User)
    @Delete suspend fun deleteUser(user: User)
    @Query("SELECT * FROM users ORDER BY name ASC") fun getAllUsers():
            Flow<List<User>>
    @Query("SELECT * FROM users WHERE userId = :userId") suspend fun
            getUserById(userId: Long): User?
}