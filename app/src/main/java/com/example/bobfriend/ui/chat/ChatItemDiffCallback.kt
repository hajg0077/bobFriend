package com.example.bobfriend.ui.chat

import androidx.recyclerview.widget.DiffUtil

class ChatItemDiffCallback : DiffUtil.ItemCallback<ChatItem>() {
    override fun areItemsTheSame(oldItem: ChatItem, newItem: ChatItem): Boolean {
        return when {
            oldItem is ChatItem.Message && newItem is ChatItem.Message ->
                oldItem.chat.timestamp == newItem.chat.timestamp &&
                        oldItem.chat.senderId == newItem.chat.senderId
            oldItem is ChatItem.DateHeader && newItem is ChatItem.DateHeader ->
                oldItem.date == newItem.date
            else -> false
        }
    }

    override fun areContentsTheSame(oldItem: ChatItem, newItem: ChatItem): Boolean {
        return oldItem == newItem
    }
}