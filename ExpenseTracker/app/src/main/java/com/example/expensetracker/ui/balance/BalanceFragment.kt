// BalanceFragment.kt (Now group-specific)
package com.example.expensetracker.ui.balance

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.navArgs
import com.example.expensetracker.R
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.model.Debt
import com.example.expensetracker.data.repository.ExpenseRepository
import com.example.expensetracker.databinding.FragmentBalanceBinding
import com.example.expensetracker.ui.custom.DebtArrowView
import com.example.expensetracker.ui.viewmodel.ExpenseViewModel
import com.example.expensetracker.ui.viewmodel.ExpenseViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class BalanceFragment : Fragment() {
    private var _binding: FragmentBalanceBinding? = null
    private val binding get() = _binding!!

    private val args: BalanceFragmentArgs by navArgs() // Expects groupId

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

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBalanceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupSettleUpButton()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Collect group-specific debts
                expenseViewModel.getGroupDebts(args.groupId).collect { debts: List<Debt> ->
                    displayDebts(debts)
                }
            }
        }
    }

    private fun setupSettleUpButton() {
        binding.buttonSettleUp.setOnClickListener {
            showRecordPaymentDialog(args.groupId)
        }
    }

    private fun showRecordPaymentDialog(groupId: Long) {
        viewLifecycleOwner.lifecycleScope.launch {
            // Get group members instead of all users
            val users = expenseViewModel.getGroupMembers(groupId).firstOrNull() ?: emptyList()
            if (users.size < 2) {
                Toast.makeText(
                    context,
                    R.string.need_at_least_two_users_for_settlement,
                    Toast.LENGTH_SHORT
                ).show()
                return@launch
            }

            val dialogView =
                LayoutInflater.from(requireContext()).inflate(R.layout.dialog_record_payment, null)
            val spinnerFrom = dialogView.findViewById<Spinner>(R.id.spinner_from_user)
            val spinnerTo = dialogView.findViewById<Spinner>(R.id.spinner_to_user)
            val etAmount =
                dialogView.findViewById<TextInputEditText>(R.id.editText_payment_amount)

            val fromUserAdapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_item,
                users.map { it.name }
            )
            fromUserAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerFrom.adapter = fromUserAdapter

            val toUserAdapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_item,
                users.map { it.name }
            )
            toUserAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerTo.adapter = toUserAdapter

            val dialog = MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.record_payment_title)
                .setView(dialogView)
                .setPositiveButton(R.string.record) { dialogInterface, _ ->
                    val fromUser = users[spinnerFrom.selectedItemPosition]
                    val toUser = users[spinnerTo.selectedItemPosition]
                    val amount = etAmount.text.toString().toDoubleOrNull()

                    if (amount == null || amount <= 0) {
                        Toast.makeText(
                            context,
                            R.string.enter_valid_amount,
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setPositiveButton
                    }

                    if (fromUser.userId == toUser.userId) {
                        Toast.makeText(
                            context,
                            R.string.cannot_pay_self,
                            Toast.LENGTH_SHORT
                        ).show()
                        return@setPositiveButton
                    }

                    // Record payment for the specific group
                    expenseViewModel.recordPayment(fromUser, toUser, amount, groupId)
                    Toast.makeText(
                        context,
                        R.string.payment_recorded_toast,
                        Toast.LENGTH_SHORT
                    ).show()
                    dialogInterface.dismiss()
                }
                .setNegativeButton(R.string.cancel) { dialogInterface, _ ->
                    dialogInterface.dismiss()
                }
                .create()
            dialog.show()
        }
    }

    private fun displayDebts(debts: List<Debt>) {
        if (_binding == null) return

        binding.linearLayoutDebtContainer.removeAllViews()

        if (debts.isEmpty()) {
            binding.textViewNoDebts.visibility = View.VISIBLE
        } else {
            binding.textViewNoDebts.visibility = View.GONE
            debts.forEach { debt ->
                val debtArrowView = DebtArrowView(requireContext()).apply {
                    setDebtData(debt.fromUser.name, debt.toUser.name, debt.amount)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        resources.getDimensionPixelSize(R.dimen.debt_arrow_height)
                    ).apply {
                        setMargins(
                            0,
                            resources.getDimensionPixelSize(R.dimen.spacing_large),
                            0,
                            0
                        )
                    }
                }
                binding.linearLayoutDebtContainer.addView(debtArrowView)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}