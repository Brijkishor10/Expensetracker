
// Participant.kt (No changes)
package com.example.expensetracker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "participant_table")
data class Participant(
    @PrimaryKey(autoGenerate = true)
    val participantId: Long = 0,
    val expenseId: Long = 0,
    val userId: Long,
    val share: Double,
    val isPayer: Boolean = false
)