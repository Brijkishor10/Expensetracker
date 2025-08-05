package com.example.expensetracker.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.expensetracker.data.model.*
import com.example.expensetracker.data.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.abs

// NEW: Enum to define split types
enum class SplitType {
    EQUAL,
    UNEQUAL
}

class ExpenseViewModel(private val repository: ExpenseRepository) : ViewModel() {

    // --- User Operations ---
    val allUsers: StateFlow<List<User>> = repository.getAllUsers()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun insertUser(user: User) = viewModelScope.launch {
        repository.insertUser(user)
    }

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun deleteUser(user: User) = viewModelScope.launch {
        try {
            repository.deleteUser(user)
        } catch (e: Exception) {
            _errorMessage.value = "Error deleting user: ${e.message}"
            e.printStackTrace()
        }
    }

    // --- Expense Operations ---
    private val _selectedExpense = MutableStateFlow<ExpenseWithParticipants?>(null)
    val selectedExpense: StateFlow<ExpenseWithParticipants?> = _selectedExpense

    fun insertExpense(expense: Expense, participants: List<Participant>) = viewModelScope.launch {
        repository.insertExpense(expense, participants)
    }

    fun deleteExpense(expense: Expense) = viewModelScope.launch {
        repository.deleteExpense(expense)
        repository.deleteParticipantsForExpense(expense.expenseId)
    }

    fun getExpenseDetails(expenseId: Long) = viewModelScope.launch {
        _selectedExpense.value = repository.getExpenseWithParticipants(expenseId).firstOrNull()
    }

    fun getGroupExpenses(groupId: Long): Flow<List<ExpenseWithParticipants>> =
        repository.getGroupExpenses(groupId)

    // --- Group Operations ---
    val allGroupsWithMembers: StateFlow<List<GroupWithMembers>> = repository.getAllGroupsWithMembers()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun insertGroup(group: Group, members: List<User>) = viewModelScope.launch {
        repository.insertGroup(group, members)
    }

    fun getGroupDetails(groupId: Long): Flow<GroupWithMembers?> =
        repository.getGroupWithMembers(groupId)

    fun getGroupMembers(groupId: Long): Flow<List<User>> {
        return repository.getGroupMembers(groupId)
    }

    // --- Settlement Operations ---
    val allDebts: StateFlow<List<Debt>> = repository.getAllDebtsComputed()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun getGroupDebts(groupId: Long): Flow<List<Debt>> =
        repository.getGroupExpenses(groupId)
            .combine(repository.getSettlementsForGroup(groupId)) {
                    expenses: List<ExpenseWithParticipants>, settlements: List<Settlement> ->
                Pair(expenses, settlements)
            }
            .combine(getGroupMembers(groupId)) { (expenses, settlements), members: List<User> ->
                calculateOptimizedDebts(members, expenses, settlements)
            }

    fun recordPayment(fromUser: User, toUser: User, amount: Double, groupId: Long?) = viewModelScope.launch {
        val settlement = groupId?.let {
            Settlement(
                payerId = fromUser.userId,
                receiverId = toUser.userId,
                amount = amount,
                settlementDate = Date().time,
                groupId = it,
                settlementId = 0L,
                participant1 = fromUser.userId,
                participant2 = toUser.userId
            )
        }
        if (settlement != null) {
            repository.insertSettlement(settlement)
        }
    }

    // --- Debt Calculation Logic ---
    // This is the function that needs the more robust algorithm
    private fun calculateOptimizedDebts(
        groupMembers: List<User>,
        expenses: List<ExpenseWithParticipants>,
        settlements: List<Settlement>
    ): List<Debt> {
        val netBalances = mutableMapOf<Long, Double>().apply {
            groupMembers.forEach { user ->
                this[user.userId] = 0.0
            }
        }

        // Apply expenses
        expenses.forEach { expenseWithParticipants ->
            val expense = expenseWithParticipants.expense
            val paidBy = expense.paidByUserId
            val amount = expense.amount

            netBalances[paidBy] = netBalances.getOrDefault(paidBy, 0.0) + amount

            expenseWithParticipants.participants.forEach { participant ->
                netBalances[participant.userId] = netBalances.getOrDefault(participant.userId, 0.0) - participant.share
            }
        }

        // Apply settlements
        settlements.forEach { settlement ->
            val payerId = settlement.payerId
            val receiverId = settlement.receiverId
            val amount = settlement.amount

            // CORRECTED LOGIC FOR SETTLEMENTS:
            // Payer's balance (who made the payment) should move towards zero or positive,
            // meaning their debt is reduced or their credit increases.
            netBalances[payerId] = netBalances.getOrDefault(payerId, 0.0) + amount
            // Receiver's balance (who received the payment) should move towards zero or negative,
            // meaning the amount they are owed is reduced or they start to owe.
            netBalances[receiverId] = netBalances.getOrDefault(receiverId, 0.0) - amount
        }

        // Filter out users with near-zero balances and separate into creditors/debtors
        val creditors = mutableListOf<Pair<Long, Double>>() // (userId, amount they are owed)
        val debtors = mutableListOf<Pair<Long, Double>>()    // (userId, amount they owe) - stored as POSITIVE value

        val EPSILON = 0.01 // Tolerance for floating point comparisons

        netBalances.forEach { (userId, balance) ->
            if (balance > EPSILON) {
                creditors.add(userId to balance)
            } else if (balance < -EPSILON) {
                debtors.add(userId to abs(balance))
            }
        }

        val debts = mutableListOf<Debt>()
        val allUsersMap = groupMembers.associateBy { it.userId }

        // Sort for optimization: largest debt pays largest credit first (greedy)
        creditors.sortByDescending { it.second }
        debtors.sortByDescending { it.second }

        // More robust settlement algorithm using pointers
        var creditorIdx = 0
        var debtorIdx = 0

        while (creditorIdx < creditors.size && debtorIdx < debtors.size) {
            var (creditorId, creditorAmount) = creditors[creditorIdx]
            var (debtorId, debtorAmount) = debtors[debtorIdx]

            val amountToSettle = minOf(creditorAmount, debtorAmount)

            val fromUser = allUsersMap[debtorId]
            val toUser = allUsersMap[creditorId]

            if (fromUser != null && toUser != null) {
                debts.add(Debt(fromUser, toUser, amountToSettle))
            } else {
                // Log or handle error if user not found, but continue
                println("Error: User not found for ID $debtorId or $creditorId during debt calculation.")
                // Move pointers to skip invalid users, or you might have data integrity issues.
                if (fromUser == null) debtorIdx++
                if (toUser == null) creditorIdx++
                continue
            }

            // Update balances for the current transaction
            creditorAmount -= amountToSettle
            debtorAmount -= amountToSettle

            // Update the lists with new balances or advance pointers
            if (creditorAmount < EPSILON) {
                creditorIdx++ // Creditor fully paid
            } else {
                creditors[creditorIdx] = creditorId to creditorAmount // Creditor partially paid
            }

            if (debtorAmount < EPSILON) {
                debtorIdx++ // Debtor fully paid
            } else {
                debtors[debtorIdx] = debtorId to debtorAmount // Debtor partially paid
            }
        }
        return debts
    }

    // --- Expense Splitting Logic ---
    private val _participantShares = MutableStateFlow<List<ParticipantShare>>(emptyList())
    val participantShares: StateFlow<List<ParticipantShare>> = _participantShares

    /**
     * Calculates and updates the shares for participants based on the split type.
     * This function should be called from the Fragment when amount, split type, or participant selections change.
     * @param totalAmount The total expense amount.
     * @param currentParticipants The current list of ParticipantShare objects (from ViewModel's state, or from adapter if directly passed).
     * @param splitType The chosen split type (EQUAL or UNEQUAL).
     */
    fun calculateAndSetParticipantShares(
        totalAmount: Double,
        currentParticipants: List<ParticipantShare>,
        splitType: SplitType
    ) {
        val updatedShares = currentParticipants.map { participantShare ->
            if (splitType == SplitType.EQUAL) {
                if (participantShare.isSelected && totalAmount > 0) {
                    val selectedCount = currentParticipants.count { it.isSelected }
                    if (selectedCount > 0) {
                        participantShare.copy(share = totalAmount / selectedCount)
                    } else {
                        participantShare.copy(share = 0.0)
                    }
                } else {
                    participantShare.copy(share = 0.0) // Unselected or totalAmount <= 0
                }
            } else {
                // For UNEQUAL split, preserve existing share if selected, else 0.0
                if (participantShare.isSelected) {
                    participantShare // Keep the user-entered share (which might have been updated by adapter)
                } else {
                    participantShare.copy(share = 0.0) // Unselected in unequal split
                }
            }
        }
        _participantShares.value = updatedShares // Update the StateFlow with the new list of copies
    }

    /**
     * Initializes participant shares when group members are loaded.
     * This should be called once when the group members are available.
     * @param members List of User objects in the group.
     */
    fun initializeParticipantShares(members: List<User>) {
        // Only initialize if the list is empty to prevent overwriting existing user input on config changes
        if (_participantShares.value.isEmpty()) {
            val initialShares = members.map { user ->
                ParticipantShare(user, isSelected = true, share = 0.0)
            }
            _participantShares.value = initialShares
        }
    }

    /**
     * Updates a single participant's selection or share value.
     * Use this when user interacts with individual participant items in the RecyclerView.
     * It ensures immutability by creating a new list with the updated object.
     *
     * @param updatedParticipantShare A ParticipantShare object that has already been copied
     * and updated by the caller (e.g., ParticipantShareAdapter).
     */
    fun updateParticipantShare(updatedParticipantShare: ParticipantShare) {
        // Create a new list where the specific participant is replaced by its updated version.
        _participantShares.value = _participantShares.value.map { currentShare ->
            if (currentShare.user.userId == updatedParticipantShare.user.userId) {
                updatedParticipantShare // Use the new (copied) object provided by the adapter
            } else {
                currentShare
            }
        }
    }
}