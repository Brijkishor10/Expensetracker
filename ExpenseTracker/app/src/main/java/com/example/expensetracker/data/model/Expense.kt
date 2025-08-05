package com.example.expensetracker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expense_table")
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val expenseId: Long = 0,
    val description: String,
    val amount: Double,
    val paidByUserId: Long,
    val date: Long,
    val groupId: Long
)