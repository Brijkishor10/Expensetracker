package com.example.expensetracker.data.model

data class Debt(
    val fromUser: User,
    val toUser: User,
    val amount: Double
)