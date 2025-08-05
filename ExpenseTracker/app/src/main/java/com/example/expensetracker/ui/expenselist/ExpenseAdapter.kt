package com.example.expensetracker.ui.expenselist

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.expensetracker.data.model.ExpenseWithParticipants
import com.example.expensetracker.data.model.User
import com.example.expensetracker.databinding.ItemExpenseBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExpenseAdapter(
    private val onItemClicked: (ExpenseWithParticipants) -> Unit,
    private var userNamesMap: Map<Long, String> = emptyMap()
) : ListAdapter<ExpenseWithParticipants, ExpenseAdapter.ExpenseViewHolder>(DiffCallback) {

    fun setUserNames(newUserNamesMap: Map<Long, String>) {
        this.userNamesMap = newUserNamesMap
        if (currentList.isNotEmpty()) {
            notifyDataSetChanged()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExpenseViewHolder {
        val binding = ItemExpenseBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ExpenseViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ExpenseViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current, userNamesMap)
        holder.itemView.setOnClickListener {
            onItemClicked(current)
        }
    }

    inner class ExpenseViewHolder(private val binding: ItemExpenseBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(expenseWithParticipants: ExpenseWithParticipants, userNamesMap: Map<Long, String>) {
            val expense = expenseWithParticipants.expense

            val paidByName = userNamesMap[expense.paidByUserId] ?: "Unknown User (ID: ${expense.paidByUserId})"

            binding.textViewDescription.text = expense.description
            // MODIFIED: Changed "$" to "₹" for amount display
            binding.textViewAmount.text = String.format("Amount: ₹%.2f", expense.amount)
            binding.textViewPaidBy.text = "Paid by: $paidByName"

            val participantsText = expenseWithParticipants.participants.joinToString(", ") { participant ->
                val participantName = userNamesMap[participant.userId] ?: "Unknown (ID: ${participant.userId})"
                // MODIFIED: Changed "$" to "₹" for participant share display
                "$participantName (₹%.2f)".format(participant.share)
            }
            binding.textViewParticipants.text = "For: $participantsText"

            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            binding.textViewDate.text = dateFormat.format(Date(expense.date))
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<ExpenseWithParticipants>() {
            override fun areItemsTheSame(oldItem: ExpenseWithParticipants, newItem: ExpenseWithParticipants): Boolean {
                return oldItem.expense.expenseId == newItem.expense.expenseId
            }

            override fun areContentsTheSame(oldItem: ExpenseWithParticipants, newItem: ExpenseWithParticipants): Boolean {
                return oldItem == newItem
            }
        }
    }
}