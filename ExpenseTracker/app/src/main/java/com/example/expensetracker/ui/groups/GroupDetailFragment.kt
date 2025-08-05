package com.example.expensetracker.ui.groups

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
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expensetracker.R
import com.example.expensetracker.data.AppDatabase
import com.example.expensetracker.data.model.Debt
import com.example.expensetracker.data.model.GroupWithMembers
import com.example.expensetracker.data.repository.ExpenseRepository
import com.example.expensetracker.databinding.FragmentGroupDetailBinding
import com.example.expensetracker.ui.custom.DebtArrowView
import com.example.expensetracker.ui.expenselist.ExpenseAdapter // Correct import for ExpenseAdapter
import com.example.expensetracker.ui.settlement.DebtAdapter // Correct import for DebtAdapter
import com.example.expensetracker.ui.viewmodel.ExpenseViewModel
import com.example.expensetracker.ui.viewmodel.ExpenseViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class GroupDetailFragment : Fragment() {

    private var _binding: FragmentGroupDetailBinding? = null
    private val binding get() = _binding!!
    private val args: GroupDetailFragmentArgs by navArgs()
    private lateinit var expenseAdapter: ExpenseAdapter
    private lateinit var debtAdapter: DebtAdapter // You'll likely need to use this with a RecyclerView for debts or directly with `debtContainer`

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
        _binding = FragmentGroupDetailBinding.inflate(inflater, container, false)
        // Set the lifecycleOwner for DataBinding if you use a <data> block in your XML
        // and bind a 'group' variable. If not, this line can be commented out.
        // binding.lifecycleOwner = viewLifecycleOwner
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val groupId = args.groupId

        // --- TOOLBAR SETUP ---
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp() // Navigates back to the previous fragment/screen
        }
        // If your toolbar title is NOT set via data binding (app:title="@{group.name}"),
        // you would set it here after fetching group details. Otherwise, data binding handles it.
        // binding.toolbar.title = "Loading Group..." // Optional: temporary title
        // --- END TOOLBAR SETUP ---

        // --- RECYCLERVIEW SETUP ---
        // Initialize ExpenseAdapter with an empty map. It will be updated when group members load.
        expenseAdapter = ExpenseAdapter(
            onItemClicked = { expense ->
                // Navigate to expense detail. Ensure this action is defined in your nav_graph.xml.
                val action = GroupDetailFragmentDirections
                    .actionGroupDetailFragmentToExpenseDetailFragment(expense.expense.expenseId)
                findNavController().navigate(action)
            },
            userNamesMap = emptyMap() // Provide an initial empty map
        )

        // Initialize DebtAdapter
        debtAdapter = DebtAdapter() // Ensure your DebtAdapter constructor is parameterless or takes needed args

        binding.recyclerViewExpenses.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = expenseAdapter
            setHasFixedSize(true) // Improves performance if item heights are fixed
        }
        // --- END RECYCLERVIEW SETUP ---

        // --- BUTTON LISTENERS ---
        binding.fabAddExpense.setOnClickListener {
            showAddExpenseDialog(groupId)
        }

        binding.btnRecordPayment.setOnClickListener {
            showRecordPaymentDialog(groupId)
        }
        // --- END BUTTON LISTENERS ---

        // --- OBSERVE DATA FROM VIEWMODEL ---
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Collect group details (group name, members)
                launch {
                    expenseViewModel.getGroupDetails(groupId).collectLatest { group: GroupWithMembers? ->
                        group?.let {
                            // Update the TextViews at the top with group info
                            binding.textViewGroupDetailName.text = it.group.name // Use groupName property from your Group model
                            binding.textViewGroupDetailMembers.text =
                                "Members: ${it.members.joinToString { user -> user.name }}"

                            // Update the toolbar title explicitly if not using data binding for it
                            binding.toolbar.title = it.group.name

                            // Pass the list of users to the ExpenseAdapter for displaying names
                            expenseAdapter.setUserNames(it.members.associateBy({it.userId}, {it.name})) // Convert List<User> to Map<Long, String>
                        }
                    }
                }

                // Collect group expenses
                launch {
                    expenseViewModel.getGroupExpenses(groupId).collectLatest { expenses ->
                        expenseAdapter.submitList(expenses)
                    }
                }

                // Collect group debts
                launch {
                    expenseViewModel.getGroupDebts(groupId).collectLatest { debts: List<Debt> ->
                        if (debts.isEmpty()) {
                            binding.debtContainer.visibility = View.GONE
                            binding.textViewNoDebts.visibility = View.VISIBLE
                        } else {
                            binding.debtContainer.visibility = View.VISIBLE
                            binding.textViewNoDebts.visibility = View.GONE
                            renderDebts(debts) // Renders custom DebtArrowView instances
                        }
                    }
                }
            }
        }
    }

    // --- DIALOG AND NAVIGATION HELPER FUNCTIONS ---

    private fun showAddExpenseDialog(groupId: Long) {
        val items = arrayOf("Hotel", "Tea", "Toll", "Food", "Other")

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Add Expense")
            .setItems(items) { _, which ->
                when (which) {
                    4 -> showCustomExpenseDialog(groupId) // "Other" category
                    else -> navigateToAddExpense(groupId, items[which])
                }
            }
            .show()
    }

    private fun showCustomExpenseDialog(groupId: Long) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_custom_expense, null)
        val etDescription = dialogView.findViewById<com.google.android.material.textfield.TextInputEditText>(
            R.id.etCustomDescription
        )

        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val description = etDescription.text.toString().trim()
                if (description.isNotEmpty()) {
                    navigateToAddExpense(groupId, description)
                } else {
                    Toast.makeText(context, "Please enter a description", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun navigateToAddExpense(groupId: Long, description: String) {
        // Ensure this action and arguments are correctly defined in nav_graph.xml
        val action = GroupDetailFragmentDirections
            .actionGroupDetailFragmentToAddExpenseFragment(description, groupId)
        findNavController().navigate(action)
    }

    private fun showRecordPaymentDialog(groupId: Long) {
        viewLifecycleOwner.lifecycleScope.launch {
            // Collect the group details for the dialog (should be quick as it's already cached by flow)
            expenseViewModel.getGroupDetails(groupId).collectLatest { group: GroupWithMembers? ->
                group?.let {
                    val users = it.members
                    if (users.size < 2) {
                        Toast.makeText(
                            context,
                            "Need at least two members to record a payment",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@let // Exit this lambda if condition not met
                    }

                    val dialogView = LayoutInflater.from(requireContext())
                        .inflate(R.layout.dialog_record_payment, null)
                    val spinnerFrom = dialogView.findViewById<android.widget.Spinner>(R.id.spinner_from_user)
                    val spinnerTo = dialogView.findViewById<android.widget.Spinner>(R.id.spinner_to_user)
                    val etAmount = dialogView.findViewById<com.google.android.material.textfield.TextInputEditText>(
                        R.id.editText_payment_amount
                    )

                    val userNames = users.map { user -> user.name }
                    val adapter = ArrayAdapter<String>(
                        requireContext(),
                        android.R.layout.simple_spinner_item,
                        userNames
                    ).apply {
                        setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    }

                    spinnerFrom.adapter = adapter
                    spinnerTo.adapter = adapter

                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Record Payment")
                        .setView(dialogView)
                        .setPositiveButton("Record") { _, _ ->
                            val fromIndex = spinnerFrom.selectedItemPosition
                            val toIndex = spinnerTo.selectedItemPosition
                            val amountText = etAmount.text.toString()

                            if (fromIndex == toIndex) {
                                Toast.makeText(context, "Cannot pay yourself", Toast.LENGTH_SHORT).show()
                                return@setPositiveButton
                            }

                            val amount = amountText.toDoubleOrNull()
                            if (amount == null || amount <= 0) {
                                Toast.makeText(context, "Enter a valid amount", Toast.LENGTH_SHORT).show()
                                return@setPositiveButton
                            }

                            val fromUser = users[fromIndex]
                            val toUser = users[toIndex]

                            expenseViewModel.recordPayment(fromUser, toUser, amount, groupId)
                            Toast.makeText(context, "Payment recorded successfully", Toast.LENGTH_SHORT).show()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
        }
    }

    private fun renderDebts(debts: List<Debt>) {
        // Clear any previously added views to prevent duplicates
        binding.debtContainer.removeAllViews()
        debts.forEach { debt ->
            val debtView = DebtArrowView(requireContext()).apply {
                // Ensure DebtArrowView can display sender, receiver, and amount
                setDebtData(debt.fromUser.name, debt.toUser.name, debt.amount)
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    resources.getDimensionPixelSize(R.dimen.debt_arrow_view_height) // Define this in dimens.xml
                )
            }
            binding.debtContainer.addView(debtView)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}