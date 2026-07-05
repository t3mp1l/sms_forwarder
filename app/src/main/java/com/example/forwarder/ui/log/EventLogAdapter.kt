package com.example.forwarder.ui.log

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.forwarder.data.local.DeliveryStatus
import com.example.forwarder.data.local.EventEntity
import com.example.forwarder.databinding.ItemEventLogBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EventLogAdapter : ListAdapter<EventEntity, EventLogAdapter.ViewHolder>(DIFF) {

    private val dateFormat = SimpleDateFormat("dd.MM HH:mm:ss", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemEventLogBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemEventLogBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(entity: EventEntity) {
            binding.tvType.text = entity.type.name
            binding.tvSource.text = entity.source
            binding.tvBody.text = entity.title?.let { "[$it] ${entity.body}" } ?: entity.body
            binding.tvTime.text = dateFormat.format(Date(entity.timestampMs))
            binding.tvStatus.text = entity.status.name
            binding.tvStatus.setTextColor(
                binding.root.context.getColor(
                    when (entity.status) {
                        DeliveryStatus.DELIVERED -> android.R.color.holo_green_dark
                        DeliveryStatus.FAILED -> android.R.color.holo_red_dark
                        DeliveryStatus.RETRYING -> android.R.color.holo_orange_dark
                        DeliveryStatus.PENDING -> android.R.color.darker_gray
                    }
                )
            )
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<EventEntity>() {
            override fun areItemsTheSame(old: EventEntity, new: EventEntity) = old.id == new.id
            override fun areContentsTheSame(old: EventEntity, new: EventEntity) = old == new
        }
    }
}
