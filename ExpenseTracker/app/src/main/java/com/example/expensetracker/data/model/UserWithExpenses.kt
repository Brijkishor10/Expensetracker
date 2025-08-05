package com.example.expensetracker.data.model
import androidx.room.Embedded
import androidx.room.Relation
data class UserWithExpenses(
    @Embedded val user: User,
    @Relation(
        parentColumn = "userId",
        entityColumn = "paidByUserId"
    )
    val expensesPaid: List<Expense>
)