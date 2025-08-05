package com.example.expensetracker.ui.grouplist

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.expensetracker.data.model.GroupWithMembers
import com.example.expensetracker.databinding.ItemGroupBinding

class GroupAdapter(
    private val onGroupClickListener: (GroupWithMembers) -> Unit, // For main item click
    private val onDetailsClickListener: (Long) -> Unit // NEW: For the details button click
) : ListAdapter<GroupWithMembers, GroupAdapter.GroupViewHolder>(GroupDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupViewHolder {
        val binding = ItemGroupBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GroupViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GroupViewHolder, position: Int) {
        val groupWithMembers = getItem(position)
        holder.bind(groupWithMembers, onGroupClickListener, onDetailsClickListener) // Pass both listeners
    }

    class GroupViewHolder(private val binding: ItemGroupBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(
            groupWithMembers: GroupWithMembers,
            onGroupClickListener: (GroupWithMembers) -> Unit,
            onDetailsClickListener: (Long) -> Unit // Receive the new listener
        ) {
            // Updated TextView IDs to match your item_group.xml
            binding.textViewGroupName.text = groupWithMembers.group.name
            binding.textViewGroupMembersCount.text = "${groupWithMembers.members.size} members" // Assuming you want to display count

            // Existing listener for the entire item (navigates to ExpenseListFragment)
            binding.root.setOnClickListener {
                onGroupClickListener(groupWithMembers)
            }

            // NEW: Listener for the separate details button (navigates to GroupDetailFragment)
            binding.buttonViewGroupDetails.setOnClickListener {
                onDetailsClickListener(groupWithMembers.group.groupId)
            }
        }
    }

    class GroupDiffCallback : DiffUtil.ItemCallback<GroupWithMembers>() {
        override fun areItemsTheSame(oldItem: GroupWithMembers, newItem: GroupWithMembers): Boolean {
            return oldItem.group.groupId == newItem.group.groupId
        }

        override fun areContentsTheSame(oldItem: GroupWithMembers, newItem: GroupWithMembers): Boolean {
            return oldItem == newItem
        }
    }
}