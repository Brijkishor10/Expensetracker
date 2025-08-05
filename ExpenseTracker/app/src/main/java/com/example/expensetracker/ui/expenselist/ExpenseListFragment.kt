package com.example.expensetracker.ui.expenselist

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.model.GroupWithMembers
import com.example.expensetracker.data.model.User
import com.example.expensetracker.data.repository.ExpenseRepository
import com.example.expensetracker.databinding.FragmentExpenseListBinding
import com.example.expensetracker.ui.viewmodel.ExpenseViewModel
import com.example.expensetracker.ui.viewmodel.ExpenseViewModelFactory
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.NumberFormat // NEW: Import for NumberFormat
import java.util.Locale     // NEW: Import for Locale

class ExpenseListFragment : Fragment() {
    private var _binding: FragmentExpenseListBinding? = null
    private val binding get() = _binding!!

    private val args: ExpenseListFragmentArgs by navArgs()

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

    private lateinit var expenseAdapter: ExpenseAdapter

    // NEW: Initialize NumberFormat for Indian Rupee and comma style
    private val indianCurrencyFormatter: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    // END NEW

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExpenseListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val groupId = args.groupId
        val groupName = args.groupName

        // Initialize adapter with an empty map. It will be updated when data is available.
        expenseAdapter = ExpenseAdapter(
            onItemClicked = { expenseWithParticipants ->
                val action = ExpenseListFragmentDirections.actionExpenseListFragmentToExpenseDetailFragment(expenseWithParticipants.expense.expenseId)
                findNavController().navigate(action)
            },
            userNamesMap = emptyMap() // Adapter will get its map updated
        )

        binding.recyclerViewExpenses.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = expenseAdapter
            setHasFixedSize(true)
        }

        // Add Expense FAB Listener
        binding.fabAddExpense.setOnClickListener {
            val action = ExpenseListFragmentDirections.actionExpenseListFragmentToAddExpenseFragment(groupId = groupId)
            findNavController().navigate(action)
        }

        // Listener for navigating to BalanceFragment
        binding.fabViewBalance.setOnClickListener {
            val action = ExpenseListFragmentDirections.actionExpenseListFragmentToBalanceFragment(
                groupId = groupId,
                groupName = groupName
            )
            findNavController().navigate(action)
        }

        // Core Logic for fetching and displaying group details and member names
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    expenseViewModel.getGroupDetails(groupId),
                    expenseViewModel.allUsers
                ) { groupWithMembers: GroupWithMembers?, allUsers: List<User> ->
                    val userNamesMap = allUsers.associate { it.userId to it.name }
                    expenseAdapter.setUserNames(userNamesMap) // Update adapter's map
                    groupWithMembers
                }.collectLatest { groupWithMembers ->
                    // Update UI elements related to group
                    groupWithMembers?.let { groupData: GroupWithMembers ->
                        binding.textViewExpenseListGroupName.text = "Expenses for: ${groupData.group.name}"
                        val memberNames = groupData.members.joinToString(", ") { it.name }
                        binding.textViewExpenseListGroupMembers.text = "Members: $memberNames"
                    } ?: run {
                        binding.textViewExpenseListGroupName.text = "Expenses for: Unknown Group"
                        binding.textViewExpenseListGroupMembers.text = "Members: N/A"
                    }
                }
            }
        }

        // Observe the list of expenses for the current groupId and calculate total
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                expenseViewModel.getGroupExpenses(groupId).collectLatest { expenses ->
                    expenseAdapter.submitList(expenses)
                    binding.emptyExpensesMessage.visibility = if (expenses.isEmpty()) View.VISIBLE else View.GONE

                    // --- MODIFIED: For total expenses to show commas ---
                    val totalExpenses = expenses.sumOf { it.expense.amount }
                    val formattedTotalExpenses = indianCurrencyFormatter.format(totalExpenses) // Use the formatter
                    binding.textViewTotalExpenses.text = "Total Expenses: $formattedTotalExpenses"
                    // --- END MODIFIED ---
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}