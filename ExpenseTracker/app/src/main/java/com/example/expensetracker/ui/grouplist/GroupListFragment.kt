package com.example.expensetracker.ui.grouplist

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensetracker.R
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.model.GroupWithMembers
import com.example.expensetracker.data.repository.ExpenseRepository
import com.example.expensetracker.databinding.FragmentGroupListBinding
import com.example.expensetracker.ui.viewmodel.ExpenseViewModel
import com.example.expensetracker.ui.viewmodel.ExpenseViewModelFactory
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class GroupListFragment : Fragment(R.layout.fragment_group_list) {

    private var _binding: FragmentGroupListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ExpenseViewModel by viewModels {
        val database = AppDatabase.getDatabase(requireActivity().application)
        val repository = ExpenseRepository(
            database.userDao(),
            database.expenseDao(),
            database.groupDao(),
            database.settlementDao()
        )
        ExpenseViewModelFactory(repository)
    }

    private lateinit var groupAdapter: GroupAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentGroupListBinding.bind(view)

        setupRecyclerView()
        observeGroups()
        setupListeners()
    }

    private fun setupRecyclerView() {
        // --- FIX IS HERE: Provide both named parameters for the GroupAdapter constructor ---
        groupAdapter = GroupAdapter(
            onGroupClickListener = { groupWithMembers -> // This is the lambda for the main item click
                // When a group is clicked, navigate to ExpenseListFragment (your existing logic)
                val action = GroupListFragmentDirections.actionGroupListFragmentToExpenseListFragment(
                    groupId = groupWithMembers.group.groupId,
                    groupName = groupWithMembers.group.name
                )
                findNavController().navigate(action)
            },
            onDetailsClickListener = { groupId -> // This is the lambda for the new details button click
                // When the details button is clicked, navigate to GroupDetailFragment
                val action = GroupListFragmentDirections.actionGroupListFragmentToGroupDetailFragment(
                    groupId = groupId
                )
                findNavController().navigate(action)
            }
        )
        // ----------------------------------------------------------------------------------

        binding.recyclerViewGroups.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = groupAdapter
        }
    }

    private fun observeGroups() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.allGroupsWithMembers.collectLatest { groups ->
                groupAdapter.submitList(groups)
                // Show/hide empty message
                binding.emptyGroupsMessage.visibility = if (groups.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun setupListeners() {
        binding.fabAddGroup.setOnClickListener {
            findNavController().navigate(R.id.action_groupListFragment_to_createGroupFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}