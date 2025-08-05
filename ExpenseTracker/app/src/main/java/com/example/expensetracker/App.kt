package com.example.expensetracker

import android.app.Application
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.repository.ExpenseRepository

class ExpenseTrackerApp : Application() {
    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy {
        ExpenseRepository(
            database.userDao(),
            database.expenseDao(),
            database.groupDao(),
            database.settlementDao()
        )
    }
}