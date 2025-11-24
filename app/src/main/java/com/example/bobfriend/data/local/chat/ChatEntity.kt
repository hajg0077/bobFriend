package com.example.bobfriend.data.local.chat

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MessageStatus { SENDING, SENT, FAILED }

@Entity(tableName = "chat_messages")
data class ChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val roomId: String,
    val senderId: String,
    val message: String,
    val timestamp: Long,

    val status: MessageStatus = MessageStatus.SENDING,
    val isDeleted: Boolean = false,

    val messageId: String? = null  // ✅ Firebase에 저장된 고유 메시지 키
)