package com.example.expensetracker.ui.addexpense

import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.expensetracker.R
import com.example.expensetracker.data.model.ParticipantShare
import java.text.DecimalFormat

class ParticipantShareAdapter(
    private val onShareChanged: (ParticipantShare, Double) -> Unit,
    private val onSelectionChanged: (ParticipantShare, Boolean) -> Unit,
    private var isUnequalSplit: Boolean
) : ListAdapter<ParticipantShare, ParticipantShareAdapter.ParticipantShareViewHolder>(ParticipantShareDiffCallback()) {

    private val currencyFormat = DecimalFormat("#,##0.00")

    fun updateSplitType(isUnequal: Boolean) {
        this.isUnequalSplit = isUnequal
        notifyDataSetChanged() // Re-render all items based on new split type
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ParticipantShareViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_participant_share, parent, false)
        return ParticipantShareViewHolder(view)
    }

    override fun onBindViewHolder(holder: ParticipantShareViewHolder, position: Int) {
        val participantShare = getItem(position)
        holder.bind(participantShare, onShareChanged, onSelectionChanged, isUnequalSplit, currencyFormat)
    }

    class ParticipantShareViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val userName: TextView = itemView.findViewById(R.id.textView_participant_name)
        private val shareAmount: EditText = itemView.findViewById(R.id.editText_share_amount)
        private val checkBox: CheckBox = itemView.findViewById(R.id.checkBoxSelectParticipant)

        // Store a reference to the TextWatcher to properly remove it
        private var currentTextWatcher: TextWatcher? = null

        fun bind(
            participantShare: ParticipantShare,
            onShareChanged: (ParticipantShare, Double) -> Unit,
            onSelectionChanged: (ParticipantShare, Boolean) -> Unit,
            isUnequalSplit: Boolean,
            currencyFormat: DecimalFormat
        ) {
            userName.text = participantShare.user.name

            // Unset listener to prevent it from firing when we set the text programmatically
            checkBox.setOnCheckedChangeListener(null)
            checkBox.isChecked = participantShare.isSelected
            checkBox.setOnCheckedChangeListener { _, isChecked ->
                // Create a *copy* of the ParticipantShare with the updated selection
                val updatedCopy = participantShare.copy(isSelected = isChecked)
                onSelectionChanged(updatedCopy, isChecked) // Pass the copied object

                // Immediate UI update based on selection
                if (!isChecked) {
                    shareAmount.setText("0.00") // Set text to 0.00 in UI
                    shareAmount.isEnabled = false // Disable if unselected
                    // No need to call onShareChanged(participantShare, 0.0) here.
                    // The ViewModel's calculateAndSetParticipantShares will handle shares for unselected participants
                    // when the main amount or split type changes, or updateParticipantShare will receive it as 0.0
                    // if that's what's passed from the ViewModel.

                    // Remove TextWatcher if unchecked, as it's no longer editable
                    currentTextWatcher?.let { shareAmount.removeTextChangedListener(it) }
                    currentTextWatcher = null

                } else if (isUnequalSplit) { // Re-enable if selected and unequal split
                    shareAmount.isEnabled = true
                    // Re-attach TextWatcher if it's an unequal split and re-enabled
                    if (currentTextWatcher == null) { // Only add if not already present
                        attachTextWatcher(participantShare, onShareChanged)
                    }
                }
            }

            // Remove previous TextWatcher to avoid multiple listeners
            currentTextWatcher?.let { shareAmount.removeTextChangedListener(it) }
            currentTextWatcher = null // Clear reference

            // Control EditText visibility and editability based on split type
            if (isUnequalSplit) {
                shareAmount.visibility = View.VISIBLE
                shareAmount.isEnabled = participantShare.isSelected // Only editable if selected

                // Set initial text without triggering listener
                val formattedShare = currencyFormat.format(participantShare.share)
                // Remove grouping separator if present for editing (e.g., 1,000.00 -> 1000.00)
                shareAmount.setText(formattedShare.replace(currencyFormat.decimalFormatSymbols.groupingSeparator.toString(), ""))

                // Attach a new TextWatcher ONLY if enabled
                if (shareAmount.isEnabled) {
                    attachTextWatcher(participantShare, onShareChanged)
                }

            } else { // Equal split
                shareAmount.visibility = View.VISIBLE
                shareAmount.isEnabled = false // Not editable for equal split
                shareAmount.setText(currencyFormat.format(participantShare.share))
                // No TextWatcher needed for equal split as it's not user-editable
            }
        }

        private fun attachTextWatcher(
            participantShare: ParticipantShare,
            onShareChanged: (ParticipantShare, Double) -> Unit
        ) {
            val newTextWatcher = object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(editable: Editable?) {
                    val newShare = editable.toString().toDoubleOrNull() ?: 0.0
                    // Debounce input to prevent too frequent updates for every character typed
                    shareAmount.removeCallbacks(null) // Cancel previous pending calls
                    shareAmount.postDelayed({
                        // Create a *copy* of the ParticipantShare with the updated share
                        val updatedCopy = participantShare.copy(share = newShare)
                        onShareChanged(updatedCopy, newShare) // Pass the copied object
                    }, 300) // Small delay (e.g., 300ms)
                }
            }
            shareAmount.addTextChangedListener(newTextWatcher)
            currentTextWatcher = newTextWatcher // Store reference
        }
    }

    class ParticipantShareDiffCallback : DiffUtil.ItemCallback<ParticipantShare>() {
        override fun areItemsTheSame(oldItem: ParticipantShare, newItem: ParticipantShare): Boolean {
            return oldItem.user.userId == newItem.user.userId
        }

        override fun areContentsTheSame(oldItem: ParticipantShare, newItem: ParticipantShare): Boolean {
            // Data class equals will compare all properties including isSelected and share
            return oldItem == newItem
        }
    }
}