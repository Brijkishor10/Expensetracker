package com.example.expensetracker.ui.groups

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.expensetracker.data.model.User
import com.example.expensetracker.databinding.ItemUserSelectBinding

// Data class to hold user and their selection state
data class SelectableUser(val user: User, var isSelected: Boolean)

class UserSelectionAdapter(
    private val onUserSelected: (User, Boolean) -> Unit
) : ListAdapter<SelectableUser, UserSelectionAdapter.UserSelectViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserSelectViewHolder {
        val binding = ItemUserSelectBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserSelectViewHolder(binding, onUserSelected)
    }

    override fun onBindViewHolder(holder: UserSelectViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class UserSelectViewHolder(
        private val binding: ItemUserSelectBinding,
        private val onUserSelected: (User, Boolean) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(selectableUser: SelectableUser) {
            binding.checkBoxUserName.text = selectableUser.user.name

            // Set the checked state without triggering the listener initially
            binding.checkBoxUserName.isChecked = selectableUser.isSelected

            // Set the listener after setting the initial state to avoid unwanted callbacks
            binding.checkBoxUserName.setOnCheckedChangeListener { _, isChecked ->
                selectableUser.isSelected = isChecked
                onUserSelected(selectableUser.user, isChecked)
            }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<SelectableUser>() {
            override fun areItemsTheSame(oldItem: SelectableUser, newItem: SelectableUser): Boolean {
                return oldItem.user.userId == newItem.user.userId
            }

            override fun areContentsTheSame(oldItem: SelectableUser, newItem: SelectableUser): Boolean {
                // For 'areContentsTheSame', it's crucial to compare all relevant data fields
                // that, if changed, should cause the item's view to be re-bound.
                // In this case, both the user data and the selection state are important.
                return oldItem.user == newItem.user && oldItem.isSelected == newItem.isSelected
            }
        }
    }
}