package com.example.expensetracker.ui.creategroup

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.expensetracker.data.model.User
import com.example.expensetracker.databinding.ItemGroupMemberSelectionBinding

class GroupMembersAdapter(
    private val onRemoveClick: (User) -> Unit
) : ListAdapter<User, GroupMembersAdapter.GroupMemberViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupMemberViewHolder {
        val binding = ItemGroupMemberSelectionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return GroupMemberViewHolder(binding, onRemoveClick)
    }

    override fun onBindViewHolder(holder: GroupMemberViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class GroupMemberViewHolder(
        private val binding: ItemGroupMemberSelectionBinding,
        private val onRemoveClick: (User) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(user: User) {
            binding.textViewMemberName.text = user.name
            binding.buttonRemoveMember.setOnClickListener {
                onRemoveClick(user)
            }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<User>() {
            override fun areItemsTheSame(oldItem: User, newItem: User): Boolean {
                return oldItem.userId == newItem.userId
            }

            override fun areContentsTheSame(oldItem: User, newItem: User): Boolean {
                return oldItem == newItem
            }
        }
    }
}