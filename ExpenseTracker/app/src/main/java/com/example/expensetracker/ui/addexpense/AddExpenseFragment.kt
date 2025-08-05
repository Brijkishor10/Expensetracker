package com.example.expensetracker.ui.addexpense

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensetracker.R
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.repository.ExpenseRepository
import com.example.expensetracker.data.model.Expense
import com.example.expensetracker.data.model.Participant
import com.example.expensetracker.data.model.User
import com.example.expensetracker.databinding.FragmentAddExpenseBinding
import com.example.expensetracker.ui.viewmodel.ExpenseViewModel
import com.example.expensetracker.ui.viewmodel.ExpenseViewModelFactory
import com.example.expensetracker.ui.viewmodel.SplitType
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.abs
import androidx.core.widget.doAfterTextChanged


class AddExpenseFragment : Fragment(R.layout.fragment_add_expense) {

    private var _binding: FragmentAddExpenseBinding? = null
    private val binding get() = _binding!!

    private val args: AddExpenseFragmentArgs by navArgs()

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

    private lateinit var participantShareAdapter: ParticipantShareAdapter
    private var groupMembers: List<User> = emptyList()
    private var currentSplitType: SplitType = SplitType.EQUAL

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentAddExpenseBinding.bind(view)

        setupSpinners()
        setupRecyclerView()
        setupListeners()
        observeParticipantShares()

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.getGroupMembers(args.groupId).collectLatest { members ->
                groupMembers = members
                if (viewModel.participantShares.value.isEmpty()) {
                    viewModel.initializeParticipantShares(members)
                }

                val adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_spinner_item,
                    members.map { it.name }
                )
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.spinnerPaidBy.adapter = adapter


                val amount = binding.editTextAmount.text.toString().toDoubleOrNull() ?: 0.0
                viewModel.calculateAndSetParticipantShares(amount, viewModel.participantShares.value, currentSplitType)
            }
        }
    }

    private fun setupSpinners() {
        val categories = listOf("Food", "Transport", "Rent", "Utilities", "Shopping", "Other")
        val categoryAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            categories
        )
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerExpenseCategory.adapter = categoryAdapter
    }

    private fun setupRecyclerView() {
        participantShareAdapter = ParticipantShareAdapter(
            onShareChanged = { updatedParticipantShare, _ -> // We only care about the copied object here
                viewModel.updateParticipantShare(updatedParticipantShare)
                // When a share is manually changed in UNEQUAL split, the ViewModel's
                // state is updated. No need to re-calculate global shares here.
            },
            onSelectionChanged = { updatedParticipantShare, isSelected -> // We only care about the copied object here
                viewModel.updateParticipantShare(updatedParticipantShare) // Update ViewModel with new selection state

                // If in equal split mode, re-calculate shares when selection changes
                if (currentSplitType == SplitType.EQUAL) {
                    val amount = binding.editTextAmount.text.toString().toDoubleOrNull() ?: 0.0
                    // Pass the LATEST list from the ViewModel's state, as updateParticipantShare might have just updated it
                    viewModel.calculateAndSetParticipantShares(amount, viewModel.participantShares.value, currentSplitType)
                }
            },
            isUnequalSplit = currentSplitType == SplitType.UNEQUAL // Initial state
        )
        binding.recyclerViewParticipantsShares.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = participantShareAdapter
        }
    }

    private fun observeParticipantShares() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.participantShares.collectLatest { shares ->
                participantShareAdapter.submitList(shares)
                // Ensure adapter knows the current split type for UI updates (e.g., enable/disable share input)
                participantShareAdapter.updateSplitType(currentSplitType == SplitType.UNEQUAL)

                // IMPORTANT: This block is crucial. If shares are updated (e.g., by selection change),
                // and we are in EQUAL split, re-calculate based on the current amount.
                // This handles cases where amount is entered, then participants are selected/deselected.
                if (currentSplitType == SplitType.EQUAL) {
                    val amount = binding.editTextAmount.text.toString().toDoubleOrNull() ?: 0.0
                    viewModel.calculateAndSetParticipantShares(amount, shares, currentSplitType)
                }
            }
        }
    }

    private fun setupListeners() {
        binding.buttonSaveExpense.setOnClickListener {
            saveExpense()
        }

        // Use doAfterTextChanged for live updates and better debouncing for amount input
        binding.editTextAmount.doAfterTextChanged { editable ->
            val amount = editable.toString().toDoubleOrNull() ?: 0.0
            // Always recalculate when amount changes, regardless of focus,
            // but use a debounce to avoid too many rapid updates.
            // This ensures shares are updated as user types.
            binding.editTextAmount.removeCallbacks(null) // Cancel any pending previous callbacks
            binding.editTextAmount.postDelayed({
                viewModel.calculateAndSetParticipantShares(amount, viewModel.participantShares.value, currentSplitType)
            }, 300) // Debounce by 300ms
        }

        // Listener for Split Type radio group
        binding.radioGroupSplitType.setOnCheckedChangeListener { _, checkedId ->
            currentSplitType = when (checkedId) {
                R.id.radioButton_split_equal -> SplitType.EQUAL
                R.id.radioButton_split_unequal -> SplitType.UNEQUAL
                else -> SplitType.EQUAL
            }
            // Recalculate shares immediately based on new split type
            val amount = binding.editTextAmount.text.toString().toDoubleOrNull() ?: 0.0
            viewModel.calculateAndSetParticipantShares(amount, viewModel.participantShares.value, currentSplitType)
            participantShareAdapter.updateSplitType(currentSplitType == SplitType.UNEQUAL) // Update adapter for UI
        }
    }

    private fun saveExpense() {
        val description = binding.editTextDescription.text.toString().trim()
        val amountStr = binding.editTextAmount.text.toString().trim()
        val selectedPaidByPosition = binding.spinnerPaidBy.selectedItemPosition

        if (amountStr.isEmpty()) {
            Toast.makeText(requireContext(), getString(R.string.enter_valid_amount), Toast.LENGTH_SHORT).show()
            return
        }

        val amount = amountStr.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            Toast.makeText(requireContext(), getString(R.string.enter_valid_amount), Toast.LENGTH_SHORT).show()
            return
        }

        if (description.isEmpty()) {
            Toast.makeText(requireContext(), getString(R.string.enter_description), Toast.LENGTH_SHORT).show()
            return
        }

        // Check if groupMembers are loaded before trying to access selectedPaidByPosition
        if (groupMembers.isEmpty() || selectedPaidByPosition == -1 || selectedPaidByPosition >= groupMembers.size) {
            Toast.makeText(requireContext(), getString(R.string.no_group_members_available), Toast.LENGTH_SHORT).show()
            return
        }

        val paidByUserId = groupMembers[selectedPaidByPosition].userId

        // Get the latest shares from ViewModel's StateFlow RIGHT BEFORE saving
        val currentViewModelShares = viewModel.participantShares.value

        // Filter for selected participants. In unequal split, even 0.0 share is valid if selected
        val participantsToSave = currentViewModelShares
            .filter { it.isSelected }
            .map { uiShare ->
                // Ensure we save the calculated/entered share
                Participant(
                    expenseId = 0L, // Will be updated when expense is inserted
                    userId = uiShare.user.userId,
                    share = uiShare.share // Use the share value from the ParticipantShare object
                )
            }

        if (participantsToSave.isEmpty()) {
            Toast.makeText(requireContext(), getString(R.string.select_at_least_one_participant), Toast.LENGTH_SHORT).show()
            return
        }

        // Check for unequal split amount mismatch
        if (currentSplitType == SplitType.UNEQUAL) {
            val totalAssignedShare = participantsToSave.sumOf { it.share }
            val tolerance = 0.01 // Small tolerance for floating point comparisons
            if (abs(amount - totalAssignedShare) > tolerance) {
                Toast.makeText(
                    requireContext(),
                    getString(R.string.unequal_split_mismatch_error) + " (Expected: ₹%.2f, Actual: ₹%.2f)".format(amount, totalAssignedShare),
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        val newExpense = Expense(
            groupId = args.groupId,
            description = description,
            amount = amount,
            paidByUserId = paidByUserId,
            date = Date().time // Current timestamp
        )

        // Insert the expense and its participants
        viewModel.insertExpense(newExpense, participantsToSave)
        Toast.makeText(requireContext(), getString(R.string.expense_added), Toast.LENGTH_SHORT).show()
        findNavController().popBackStack() // Go back to the previous fragment (ExpenseListFragment)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}