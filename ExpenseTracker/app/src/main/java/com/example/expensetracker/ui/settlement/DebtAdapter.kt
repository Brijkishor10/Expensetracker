package com.example.expensetracker.ui.settlement

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.expensetracker.data.model.Debt
import com.example.expensetracker.databinding.ItemDebtBinding

class DebtAdapter : ListAdapter<Debt, DebtAdapter.DebtViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DebtViewHolder {
        val binding = ItemDebtBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DebtViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DebtViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class DebtViewHolder(private val binding: ItemDebtBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(debt: Debt) {
            binding.debtArrowView.setDebtData(
                debt.fromUser.name,
                debt.toUser.name,
                debt.amount
            )
            binding.textViewDebtSummary.text =
                "${debt.fromUser.name} owes ${debt.toUser.name} $${"%.2f".format(debt.amount)}"
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<Debt>() {
            override fun areItemsTheSame(oldItem: Debt, newItem: Debt): Boolean {
                return oldItem.fromUser.userId == newItem.fromUser.userId &&
                        oldItem.toUser.userId == newItem.toUser.userId
            }

            override fun areContentsTheSame(oldItem: Debt, newItem: Debt): Boolean {
                return oldItem == newItem
            }
        }
    }
}