package com.example.bobfriend.data.model

data class ChatListItem(
    val roomId: String,
    val otherUserItem: UserItem,
    val lastMessage: String,
    val lastTimestamp: Long
)