package com.example.bobfriend.data.local.chatList

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_rooms")
data class ChatRoomEntity(
    @PrimaryKey val roomId: String,
    val otherUserId: String,
    val otherNickname: String,
    val otherProfileUrl: String = "",
    val otherLat: Double,
    val otherLng: Double,
    val lastMessage: String,
    val lastTimestamp: Long
)