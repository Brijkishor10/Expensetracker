// File: app/src/main/java/com/example/expensetracker/ui/viewmodel/ExpenseViewModelFactory.kt
package com.example.expensetracker.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.expensetracker.data.repository.ExpenseRepository // Make sure this import exists!

// !!! CRITICAL CHANGE HERE: The constructor must accept ExpenseRepository !!!
class ExpenseViewModelFactory(private val repository: ExpenseRepository) : ViewModelProvider.Factory {


    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExpenseViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            // This 'repository' is now correctly an ExpenseRepository object
            return ExpenseViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}