package com.example.expensetracker.data.model

import androidx.room.Embedded
import androidx.room.Relation


data class ExpenseWithParticipants(
    @Embedded val expense: Expense,
    @Relation(
        parentColumn = "expenseId",
        entityColumn = "expenseId"
    )
    val participants: List<Participant>
)