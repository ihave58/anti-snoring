package com.ady.antisnoring.ui.main

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ady.antisnoring.R
import com.ady.antisnoring.data.model.Recording
import com.ady.antisnoring.databinding.ItemRecordingBinding
import com.ady.antisnoring.util.FormatUtil

class RecordingAdapter(
    private val onItemClick: (Recording) -> Unit,
    private val onDelete: (Recording) -> Unit,
    private val onRename: (Recording) -> Unit
) : ListAdapter<Recording, RecordingAdapter.ViewHolder>(DiffCallback) {

    inner class ViewHolder(private val binding: ItemRecordingBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(recording: Recording) {
            binding.textName.text = recording.name
            binding.textTimestamp.text = FormatUtil.formatDate(recording.createdAt)
            binding.textDuration.text = FormatUtil.formatDuration(recording.durationMs)
            binding.root.setOnClickListener { onItemClick(recording) }
            binding.btnOverflow.setOnClickListener { view ->
                val popup = PopupMenu(view.context, view)
                popup.inflate(R.menu.menu_recording_item)
                popup.setOnMenuItemClickListener { item ->
                    when (item.itemId) {
                        R.id.action_rename -> { onRename(recording); true }
                        R.id.action_delete -> { onDelete(recording); true }
                        else -> false
                    }
                }
                popup.show()
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemRecordingBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<Recording>() {
        override fun areItemsTheSame(a: Recording, b: Recording) = a.id == b.id
        override fun areContentsTheSame(a: Recording, b: Recording) = a == b
    }
}
