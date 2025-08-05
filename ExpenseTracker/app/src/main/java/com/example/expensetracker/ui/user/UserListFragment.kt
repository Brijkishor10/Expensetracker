package com.example.expensetracker.ui.user

import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.model.User
import com.example.expensetracker.data.repository.ExpenseRepository
import com.example.expensetracker.databinding.FragmentUserListBinding // This binding will be generated
import com.example.expensetracker.ui.viewmodel.ExpenseViewModel
import com.example.expensetracker.ui.viewmodel.ExpenseViewModelFactory
import kotlinx.coroutines.launch

class UserListFragment : Fragment() {

    private var _binding: FragmentUserListBinding? = null
    private val binding get() = _binding!!

    private val expenseViewModel: ExpenseViewModel by viewModels {
        val application = requireActivity().application
        val database = AppDatabase.getDatabase(application)
        val repository = ExpenseRepository(
            database.userDao(),
            database.expenseDao(),
            database.groupDao(),
            database.settlementDao()
        )
        ExpenseViewModelFactory(repository)
    }

    private lateinit var userAdapter: UserAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUserListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        userAdapter = UserAdapter { userToDelete ->
            // Handle delete button click
            showDeleteConfirmationDialog(userToDelete)
        }

        binding.recyclerViewUsers.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = userAdapter
            setHasFixedSize(true)
        }

        // Observe all users from the ViewModel
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    expenseViewModel.allUsers.collect { users ->
                        userAdapter.submitList(users)
                    }
                }
            }
        }

        // Observe error messages from the ViewModel for deletion
        expenseViewModel.errorMessage.observe(viewLifecycleOwner) { errorMessage ->
            errorMessage?.let {
                Toast.makeText(context, it, Toast.LENGTH_LONG).show()
                expenseViewModel.clearErrorMessage() // Clear the message after showing
            }
        }

        // Handle Add User FAB click
        binding.fabAddUser.setOnClickListener {
            showAddUserDialog()
        }
    }

    private fun showAddUserDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Add New User")

        val input = EditText(requireContext())
        input.hint = "User Name"
        input.inputType = InputType.TYPE_CLASS_TEXT
        builder.setView(input)

        builder.setPositiveButton("Add") { dialog, _ ->
            val userName = input.text.toString().trim()
            if (userName.isNotEmpty()) {
                expenseViewModel.insertUser(User(name = userName))
            } else {
                Toast.makeText(requireContext(), "User name cannot be empty", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }
        builder.setNegativeButton("Cancel") { dialog, _ ->
            dialog.cancel()
        }
        builder.show()
    }

    private fun showDeleteConfirmationDialog(user: User) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete User")
            .setMessage("Are you sure you want to delete '${user.name}'? This cannot be undone.")
            .setPositiveButton("Delete") { dialog, _ ->
                expenseViewModel.deleteUser(user)
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.cancel()
            }
            .show()
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}