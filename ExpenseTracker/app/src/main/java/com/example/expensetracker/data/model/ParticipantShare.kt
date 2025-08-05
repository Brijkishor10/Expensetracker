package com.example.expensetracker.data.model


data class ParticipantShare(
    val user: User, // The actual User object from your data layer
    var isSelected: Boolean, // True if this user is selected for the expense
    var share: Double // The share amount (can be edited by user)
)