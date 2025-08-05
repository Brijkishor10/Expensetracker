package com.example.expensetracker.data.dao

import androidx.room.*
import com.example.expensetracker.data.model.Expense
import com.example.expensetracker.data.model.ExpenseWithParticipants
import com.example.expensetracker.data.model.Participant
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Insert
    suspend fun insertExpense(expense: Expense): Long

    @Insert
    suspend fun insertParticipants(participants: List<Participant>)

    @Update
    suspend fun updateExpense(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)

    @Query("DELETE FROM participant_table WHERE expenseId = :expenseId")
    suspend fun deleteParticipantsForExpense(expenseId: Long)

    @Transaction
    @Query("SELECT * FROM expense_table ORDER BY date DESC")
    fun getAllExpensesWithParticipants(): Flow<List<ExpenseWithParticipants>>

    @Transaction
    @Query("SELECT * FROM expense_table WHERE expenseId = :expenseId")
    fun getExpenseWithParticipants(expenseId: Long): Flow<ExpenseWithParticipants?>

    @Transaction
    @Query("SELECT * FROM expense_table WHERE groupId = :groupId ORDER BY date DESC")
    fun getGroupExpenses(groupId: Long): Flow<List<ExpenseWithParticipants>>


    @Query("DELETE FROM expense_table WHERE groupId = :groupId")
    suspend fun deleteExpensesByGroupId(groupId: Long)

}