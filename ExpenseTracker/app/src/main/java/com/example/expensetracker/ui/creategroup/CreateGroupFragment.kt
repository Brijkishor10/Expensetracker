// CreateGroupFragment.kt (New Fragment for creating groups)
package com.example.expensetracker.ui.creategroup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensetracker.R
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.model.Group
import com.example.expensetracker.data.model.User
import com.example.expensetracker.data.repository.ExpenseRepository
import com.example.expensetracker.databinding.FragmentCreateGroupBinding
import com.example.expensetracker.ui.viewmodel.ExpenseViewModel
import com.example.expensetracker.ui.viewmodel.ExpenseViewModelFactory
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class CreateGroupFragment : Fragment() {

    private var _binding: FragmentCreateGroupBinding? = null
    private val binding get() = _binding!!

    private val expenseViewModel: ExpenseViewModel by viewModels {
        val database = AppDatabase.getDatabase(requireActivity().application)
        val repository = ExpenseRepository(
            database.userDao(),
            database.expenseDao(),
            database.groupDao(),
            database.settlementDao()
        )
        ExpenseViewModelFactory(repository)
    }

    private lateinit var groupMembersAdapter: GroupMembersAdapter
    private var allUsers: List<User> = emptyList()
    private val selectedMembers: MutableList<User> = mutableListOf()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCreateGroupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupUI()
        observeUsers()
    }

    private fun setupUI() {
        groupMembersAdapter = GroupMembersAdapter(
            onRemoveClick = { user ->
                selectedMembers.remove(user)
                groupMembersAdapter.submitList(selectedMembers.toList()) // Update RecyclerView
                updateAddUserSpinner() // Refresh spinner to potentially re-add removed user
            }
        )
        binding.recyclerViewGroupMembers.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = groupMembersAdapter
        }

        binding.buttonAddUserToGroup.setOnClickListener {
            val selectedUserName = binding.spinnerAddUser.selectedItem?.toString()
            val selectedUser = allUsers.find { it.name == selectedUserName }

            if (selectedUser != null) {
                if (!selectedMembers.any { it.userId == selectedUser.userId }) {
                    selectedMembers.add(selectedUser)
                    groupMembersAdapter.submitList(selectedMembers.toList()) // Update RecyclerView
                    updateAddUserSpinner() // Refresh spinner to remove the added user
                } else {
                    Toast.makeText(context, R.string.user_already_added, Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, R.string.please_select_a_user, Toast.LENGTH_SHORT).show()
            }
        }

        binding.buttonCreateGroup.setOnClickListener {
            createGroup()
        }

        binding.buttonAddNewUser.setOnClickListener {
            val userName = binding.editTextNewUserName.text.toString().trim()
            if (userName.isNotEmpty()) {
                expenseViewModel.insertUser(User(name = userName))
                binding.editTextNewUserName.text?.clear()
                Toast.makeText(context, "New user '$userName' added.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Please enter user name", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun observeUsers() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                expenseViewModel.allUsers.collectLatest { users ->
                    allUsers = users
                    updateAddUserSpinner()
                }
            }
        }
    }

    private fun updateAddUserSpinner() {
        val availableUsers = allUsers.filter { user ->
            !selectedMembers.any { it.userId == user.userId }
        }
        val userNames = availableUsers.map { it.name }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, userNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerAddUser.adapter = adapter
    }

    private fun createGroup() {
        val groupName = binding.editTextGroupName.text.toString().trim()

        if (groupName.isEmpty()) {
            Toast.makeText(context, R.string.group_name_cannot_be_empty, Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedMembers.isEmpty()) {
            Toast.makeText(context, R.string.group_needs_members, Toast.LENGTH_SHORT).show()
            return
        }

        val newGroup = Group(name = groupName)
        expenseViewModel.insertGroup(newGroup, selectedMembers.toList())
        Toast.makeText(context, getString(R.string.group_created_toast, groupName), Toast.LENGTH_SHORT).show()
        findNavController().popBackStack() // Go back to GroupListFragment
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}