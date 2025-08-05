package com.example.expensetracker.data.model
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "group_table")
data class Group(
    @PrimaryKey(autoGenerate = true) val groupId: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)