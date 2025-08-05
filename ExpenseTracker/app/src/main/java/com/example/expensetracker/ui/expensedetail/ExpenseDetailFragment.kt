package com.example.expensetracker.ui.expensedetail

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.expensetracker.R
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.model.Expense
import com.example.expensetracker.data.model.ExpenseWithParticipants
import com.example.expensetracker.data.repository.ExpenseRepository
import com.example.expensetracker.databinding.FragmentExpenseDetailBinding
import com.example.expensetracker.ui.viewmodel.ExpenseViewModel
import com.example.expensetracker.ui.viewmodel.ExpenseViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.NumberFormat // Keep this import
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExpenseDetailFragment : Fragment() {
    private var _binding: FragmentExpenseDetailBinding? = null
    private val binding get() = _binding!!

    private val args: ExpenseDetailFragmentArgs by navArgs()

    private var expenseWithParticipants: ExpenseWithParticipants? = null

    private val expenseViewModel: ExpenseViewModel by viewModels {
        val application = requireActivity().application
        val database = AppDatabase.getDatabase(application.applicationContext)
        val repository = ExpenseRepository(
            database.userDao(),
            database.expenseDao(),
            database.groupDao(),
            database.settlementDao()
        )
        ExpenseViewModelFactory(repository)
    }

    // --- NEW: Initialize the Indian Locale and Currency Formatter once ---
    private val indianLocale: Locale = Locale("en", "IN")
    private val indianCurrencyFormatter: NumberFormat = NumberFormat.getCurrencyInstance(indianLocale)
    // --- END NEW ---

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExpenseDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val expenseId = args.expenseId
        expenseViewModel.getExpenseDetails(expenseId) // Ensure this triggers selectedExpense flow

        binding.buttonDeleteExpense.setOnClickListener {
            expenseWithParticipants?.let {
                showDeleteConfirmationDialog(it.expense)
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Combine selectedExpense details with allUsers to get names
                expenseViewModel.selectedExpense.combine(expenseViewModel.allUsers) {
                        expenseDetail, allUsers ->
                    Pair(expenseDetail, allUsers)
                }.collect { (expenseDetail, allUsers) ->
                    expenseWithParticipants = expenseDetail

                    expenseDetail?.let { currentExpenseDetail ->
                        val expense = currentExpenseDetail.expense
                        val participants = currentExpenseDetail.participants

                        binding.textViewDetailDescription.text = expense.description
                        // MODIFIED: Formats the total expense amount using Indian formatter
                        binding.textViewDetailAmount.text = indianCurrencyFormatter.format(expense.amount)
                        binding.textViewDetailDate.text =
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(expense.date)) // Date format can stay default or be explicitly set to Indian if desired

                        val paidByUser = allUsers.find { user -> user.userId == expense.paidByUserId }
                        binding.textViewDetailPaidBy.text =
                            getString(R.string.expense_paid_by, paidByUser?.name ?: "Unknown User")

                        val participantsText = StringBuilder()
                        participants.forEach { participant ->
                            val participantUser = allUsers.find { user -> user.userId == participant.userId }
                            // MODIFIED: Formats individual participant share using Indian formatter
                            participantsText.append(
                                "- %s: %s\n".format(
                                    // Removed Locale.getDefault() from here as format() takes formatted string
                                    participantUser?.name ?: "Unknown User",
                                    indianCurrencyFormatter.format(participant.share) // Use the Indian NumberFormat
                                )
                            )
                        }
                        binding.textViewDetailParticipants.text = participantsText.toString()

                        val payer = allUsers.find { user -> user.userId == expense.paidByUserId }
                        val owedParticipants = participants.filter { it.userId != expense.paidByUserId }

                        if (payer != null && owedParticipants.isNotEmpty()) {
                            // Find the first participant who is not the payer
                            val firstOwedParticipant = owedParticipants.firstOrNull()

                            if (firstOwedParticipant != null) {
                                val firstOwedUser = allUsers.find { user -> user.userId == firstOwedParticipant.userId }

                                if (firstOwedUser != null) {
                                    val debtAmountForArrow = firstOwedParticipant.share.toDouble()

                                    // DebtArrowView itself is responsible for formatting, just pass the raw double
                                    binding.debtArrowView.setDebtData(
                                        from = firstOwedUser.name,
                                        to = payer.name,
                                        amt = debtAmountForArrow
                                    )

                                    // --- START OF CRITICAL MODIFICATION FOR DEBT SUMMARY ---
                                    val debtAmountForSummary = firstOwedParticipant.share.toDouble()
                                    // Use the pre-initialized Indian currency formatter
                                    val formattedDebtAmount = indianCurrencyFormatter.format(debtAmountForSummary)

                                    binding.textViewDebtSummary.text =
                                        getString(
                                            R.string.debt_summary_text,
                                            firstOwedUser.name,
                                            payer.name,
                                            formattedDebtAmount // Pass the pre-formatted string
                                        )
                                    // --- END OF CRITICAL MODIFICATION ---

                                    binding.cardDebtArrowSummary.visibility = View.VISIBLE
                                } else {
                                    binding.cardDebtArrowSummary.visibility = View.GONE
                                }
                            } else {
                                binding.cardDebtArrowSummary.visibility = View.GONE
                            }
                        } else {
                            binding.cardDebtArrowSummary.visibility = View.GONE
                        }

                    } ?: run {
                        binding.textViewDetailDescription.text = getString(R.string.expense_not_found)
                        binding.textViewDetailAmount.text = ""
                        binding.textViewDetailDate.text = ""
                        binding.textViewDetailPaidBy.text = ""
                        binding.textViewDetailParticipants.text = ""
                        binding.cardDebtArrowSummary.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun showDeleteConfirmationDialog(expense: Expense) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.delete_expense_title))
            .setMessage(getString(R.string.delete_expense_confirmation, expense.description))
            .setPositiveButton(R.string.delete) { dialog: DialogInterface, which: Int ->
                deleteExpense(expense)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun deleteExpense(expense: Expense) {
        viewLifecycleOwner.lifecycleScope.launch {
            expenseViewModel.deleteExpense(expense)
            Toast.makeText(context, R.string.expense_deleted_toast, Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}