package com.example.expensetracker.data.repository

import com.example.expensetracker.data.dao.ExpenseDao
import com.example.expensetracker.data.dao.GroupDao
import com.example.expensetracker.data.dao.SettlementDao
import com.example.expensetracker.data.dao.UserDao
import com.example.expensetracker.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.combine
import kotlin.math.abs

class ExpenseRepository(
    private val userDao: UserDao,
    private val expenseDao: ExpenseDao,
    private val groupDao: GroupDao,
    private val settlementDao: SettlementDao
) {
    suspend fun insertUser(user: User): Long = userDao.insertUser(user)
    fun getAllUsers(): Flow<List<User>> = userDao.getAllUsers()
    suspend fun getUserById(userId: Long): User? = userDao.getUserById(userId)
    suspend fun updateUser(user: User) = userDao.updateUser(user)
    suspend fun deleteUser(user: User) = userDao.deleteUser(user)

    suspend fun insertExpense(expense: Expense, participants: List<Participant>) {
        val expenseId = expenseDao.insertExpense(expense)
        expenseDao.insertParticipants(participants.map { it.copy(expenseId = expenseId) })
    }

    fun getExpenseWithParticipants(expenseId: Long): Flow<ExpenseWithParticipants?> =
        expenseDao.getExpenseWithParticipants(expenseId)

    suspend fun deleteExpense(expense: Expense) = expenseDao.deleteExpense(expense)
    suspend fun updateExpense(expense: Expense) = expenseDao.updateExpense(expense)
    suspend fun deleteParticipantsForExpense(expenseId: Long) = expenseDao.deleteParticipantsForExpense(expenseId)

    fun getGroupExpenses(groupId: Long): Flow<List<ExpenseWithParticipants>> =
        expenseDao.getGroupExpenses(groupId)

    suspend fun insertGroup(group: Group, members: List<User>): Long {
        val groupId = groupDao.insertGroup(group)
        val groupMembers = members.map { GroupMember(groupId = groupId, userId = it.userId) }
        if (groupMembers.isNotEmpty()) {
            groupDao.insertGroupMembers(groupMembers)
        }
        return groupId
    }

    fun getAllGroupsWithMembers(): Flow<List<GroupWithMembers>> = groupDao.getAllGroupsWithMembers()

    fun getGroupWithMembers(groupId: Long): Flow<GroupWithMembers?> =
        groupDao.getGroupWithMembers(groupId)

    fun getGroupMembers(groupId: Long): Flow<List<User>> =
        groupDao.getGroupMembers(groupId).flatMapConcat { groupMembers ->
            flow {
                val users = groupMembers.mapNotNull { groupMember ->
                    // Correctly calling suspend function getUserById inside a flow builder
                    userDao.getUserById(groupMember.userId)
                }
                emit(users)
            }
        }

    suspend fun updateGroup(group: Group) = groupDao.updateGroup(group)
    suspend fun deleteGroup(group: Group) = groupDao.deleteGroup(group)

    suspend fun insertSettlement(settlement: Settlement) = settlementDao.insertSettlement(settlement)
    suspend fun deleteSettlement(settlement: Settlement) = settlementDao.deleteSettlement(settlement)

    fun getSettlementsForGroup(groupId: Long): Flow<List<Settlement>> =
        settlementDao.getSettlementsForGroup(groupId)

    fun getAllDebtsComputed(): Flow<List<Debt>> {
        return combine(
            expenseDao.getAllExpensesWithParticipants(),
            userDao.getAllUsers(),
            settlementDao.getAllSettlements()
        ) { allExpenses, allUsers, allSettlements ->
            val netBalances = mutableMapOf<Long, Double>()
            allUsers.forEach { user -> netBalances[user.userId] = 0.0 }

            allExpenses.forEach { expenseWithParticipants ->
                val expense = expenseWithParticipants.expense
                val paidBy = expense.paidByUserId
                val amount = expense.amount
                netBalances[paidBy] = netBalances.getOrDefault(paidBy, 0.0) + amount

                expenseWithParticipants.participants.forEach { participant ->
                    netBalances[participant.userId] = netBalances.getOrDefault(participant.userId, 0.0) - participant.share
                }
            }

            allSettlements.forEach { settlement ->
                netBalances[settlement.payerId] = netBalances.getOrDefault(settlement.payerId, 0.0) - settlement.amount
                netBalances[settlement.receiverId] = netBalances.getOrDefault(settlement.receiverId, 0.0) + settlement.amount
            }

            val creditors = mutableListOf<Pair<Long, Double>>()
            val debtors = mutableListOf<Pair<Long, Double>>()

            val EPSILON = 0.01
            netBalances.forEach { (userId, balance) ->
                if (balance > EPSILON) {
                    creditors.add(userId to balance)
                } else if (balance < -EPSILON) {
                    debtors.add(userId to abs(balance))
                }
            }

            creditors.sortByDescending { it.second }
            debtors.sortByDescending { it.second }

            val debts = mutableListOf<Debt>()
            var i = 0
            var j = 0

            val allUsersMap = allUsers.associateBy { it.userId }

            while (i < creditors.size && j < debtors.size) {
                val (creditorId, creditorAmount) = creditors[i]
                val (debtorId, debtorAmount) = debtors[j]

                val settledAmount = minOf(creditorAmount, debtorAmount)

                val fromUser = allUsersMap[debtorId]
                val toUser = allUsersMap[creditorId]

                if (fromUser != null && toUser != null) {
                    debts.add(Debt(fromUser, toUser, settledAmount))
                } else {
                    println("Warning: User not found for debt calculation - Debtor ID: $debtorId, Creditor ID: $creditorId")
                }

                creditors[i] = creditorId to (creditorAmount - settledAmount)
                debtors[j] = debtorId to (debtorAmount - settledAmount)

                if (creditors[i].second < EPSILON) i++
                if (debtors[j].second < EPSILON) j++
            }
            return@combine debts
        }
    }
}