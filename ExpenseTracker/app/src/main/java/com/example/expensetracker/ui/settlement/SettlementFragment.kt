package com.example.expensetracker.ui.settlement

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensetracker.R
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.model.Debt // <--- ADD THIS IMPORT
import com.example.expensetracker.data.repository.ExpenseRepository
import com.example.expensetracker.databinding.FragmentSettlementBinding
import com.example.expensetracker.ui.viewmodel.ExpenseViewModel
import com.example.expensetracker.ui.viewmodel.ExpenseViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch


class SettlementFragment : Fragment() {
    private var _binding: FragmentSettlementBinding? = null
    private val binding get() = _binding!!

    private val expenseViewModel: ExpenseViewModel by viewModels {
        val application = requireActivity().application
        val database = AppDatabase.getDatabase(application)

        val repository = ExpenseRepository(
            userDao = database.userDao(),
            expenseDao = database.expenseDao(),
            groupDao = database.groupDao(),
            settlementDao = database.settlementDao()
        )
        ExpenseViewModelFactory(repository)
    }

    private lateinit var debtAdapter: DebtAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettlementBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        observeDebts()
        setupRecordPaymentButton()
    }

    private fun setupRecyclerView() {
        debtAdapter = DebtAdapter()
        binding.recyclerViewDebts.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = debtAdapter
            setHasFixedSize(true)
        }
    }

    private fun observeDebts() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // FIX: Collect from expenseViewModel.allDebts (assuming you add this property)
                expenseViewModel.allDebts.collect { debts: List<Debt> -> // Explicit type for clarity
                    debtAdapter.submitList(debts)
                    // Ensure 'emptyDebtsMessage' ID exists in fragment_settlement.xml
                    binding.emptyDebtsMessage.visibility = if (debts.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun setupRecordPaymentButton() {
        binding.buttonRecordPayment.setOnClickListener {
            showRecordPaymentDialog()
        }
    }

    private fun showRecordPaymentDialog() {
        viewLifecycleOwner.lifecycleScope.launch {
            val users = expenseViewModel.allUsers.firstOrNull() ?: emptyList()

            if (users.size < 2) {
                Toast.makeText(context, R.string.need_at_least_two_users_for_settlement, Toast.LENGTH_SHORT).show()
                return@launch
            }

            val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_record_payment, null)

            val spinnerFrom = dialogView.findViewById<Spinner>(R.id.spinner_from_user)
            val spinnerTo = dialogView.findViewById<Spinner>(R.id.spinner_to_user)
            val etAmount = dialogView.findViewById<TextInputEditText>(R.id.editText_payment_amount)

            val userNames = users.map { it.name }
            val fromUserAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, userNames)
            fromUserAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerFrom.adapter = fromUserAdapter

            val toUserAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, userNames)
            toUserAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerTo.adapter = toUserAdapter

            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.record_payment_title)
                .setView(dialogView)
                .setPositiveButton(R.string.record) { dialogInterface, _ ->
                    val fromUser = users[spinnerFrom.selectedItemPosition]
                    val toUser = users[spinnerTo.selectedItemPosition]
                    val amount = etAmount.text.toString().toDoubleOrNull()

                    if (amount == null || amount <= 0) {
                        Toast.makeText(context, R.string.enter_valid_amount, Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }

                    if (fromUser.userId == toUser.userId) {
                        Toast.makeText(context, R.string.cannot_pay_self, Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }

                    // FIX: Pass -1L as a placeholder groupId for global settlement
                    // IMPORTANT: Your repository.recordPayment and DAO logic MUST handle this -1L
                    // For example, if -1L means "no group", ensure the settlement can be recorded without a groupId.
                    expenseViewModel.recordPayment(fromUser, toUser, amount, groupId = -1L)
                    Toast.makeText(context, R.string.payment_recorded_toast, Toast.LENGTH_SHORT).show()
                    dialogInterface.dismiss()
                }
                .setNegativeButton(R.string.cancel) { dialogInterface, _ ->
                    dialogInterface.dismiss()
                }
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}