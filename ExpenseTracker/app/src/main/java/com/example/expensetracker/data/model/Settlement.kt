// app/src/main/java/com/example/expensetracker/data/model/Settlement.kt

package com.example.expensetracker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settlements")
data class Settlement(
    @PrimaryKey(autoGenerate = true)
    val settlementId: Long = 0,

    val participant1: Long, // Keep your existing fields
    val participant2: Long,
    val amount: Double,

    val settlementDate: Long,
    val payerId: Long,
    val receiverId: Long,
    val groupId: Long         // Added this field

)