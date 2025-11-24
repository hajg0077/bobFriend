package com.example.bobfriend.ui.chat

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bobfriend.data.local.chat.ChatEntity
import com.example.bobfriend.data.local.chatList.ChatRoomEntity
import com.example.bobfriend.data.model.UserItem
import com.example.bobfriend.utils.FirebaseManager
import com.example.bobfriend.data.repository.ChatRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


class ChatViewModel(private val chatRepository: ChatRepository) : ViewModel() {

    private val allMessages = mutableListOf<ChatEntity>()
    private var currentOffset = 0
    private val pageSize = 30
    var currentChatUser: UserItem? = null  // ✅ 채팅 상대 저장

    // ✅ UI 전용 LiveData
    private val _chatItems = MutableLiveData<List<ChatItem>>()
    val chatItems: LiveData<List<ChatItem>> = _chatItems


    fun loadInitialMessages(roomId: String) {
        viewModelScope.launch {
            currentOffset = 0
            allMessages.clear()

            val result = chatRepository.getMessagesPaged(roomId, pageSize, currentOffset)
            allMessages.addAll(result)
            _chatItems.value = toChatItems(allMessages)
            currentOffset += result.size
        }
    }

    fun loadMoreMessages(roomId: String) {
        viewModelScope.launch {
            val result = chatRepository.getMessagesPaged(roomId, pageSize, currentOffset)
            if (result.isNotEmpty()) {
                allMessages.addAll(0, result)
                _chatItems.value = toChatItems(allMessages)
                currentOffset += result.size
            }
        }
    }

    fun sendMessage(chat: ChatEntity) {
        FirebaseManager.sendMessage(
            roomId = chat.roomId,
            chat = chat
        ) { success, messageId ->
            if (success && messageId != null) {
                val otherUser = currentChatUser ?: return@sendMessage

                val updatedChat = chat.copy(messageId = messageId)

                viewModelScope.launch {
                    val exists = chatRepository.isChatRoomExists(chat.roomId)

                    if (!exists) {
                        val newRoom = ChatRoomEntity(
                            roomId = chat.roomId,
                            otherUserId = otherUser.id,
                            otherNickname = otherUser.nickname,
                            otherLat = otherUser.latitude,
                            otherLng = otherUser.longitude,
                            lastMessage = updatedChat.message,
                            lastTimestamp = updatedChat.timestamp
                        )
                        chatRepository.saveChatListLocally(newRoom)

                        FirebaseManager.registerChatRoomToFirebase(
                            myUserId = updatedChat.senderId,
                            otherUser = otherUser,
                            otherLat = otherUser.latitude,
                            otherLng = otherUser.longitude,
                            roomId = updatedChat.roomId,
                            lastMessage = updatedChat.message,
                            timestamp = updatedChat.timestamp
                        )
                    } else {
                        chatRepository.updateMessageLastTime(updatedChat.roomId, updatedChat.message, updatedChat.timestamp)
                        FirebaseManager.updateMessageLastTimeToFirebase(
                            myUserId = updatedChat.senderId,
                            otherUserId = otherUser.id,
                            roomId = updatedChat.roomId,
                            message = updatedChat.message,
                            timestamp = updatedChat.timestamp
                        )
                    }

                    // 메시지 UI 갱신
                    _chatItems.value = _chatItems.value.orEmpty() + ChatItem.Message(updatedChat)
                }
            } else {
                Log.e("ChatViewModel", "메시지 전송 실패")
            }
        }
    }


    fun deleteMessage(chat: ChatEntity) {
        val deleted = chat.copy(
            message = "삭제된 메시지입니다.",
            isDeleted = true
        )

        // 1. Firebase에 isDeleted = true 반영
        chatRepository.deleteMessage(deleted)

        // 2. Room에도 저장
        viewModelScope.launch {
            chatRepository.saveMessage(deleted)
            val updated = chatRepository.getMessages(chat.roomId)
            _chatItems.postValue(toChatItems(updated))
        }
    }

    private fun toChatItems(chats: List<ChatEntity>): List<ChatItem> {
        val items = mutableListOf<ChatItem>()
        var lastDate: String? = null
        val formatter = SimpleDateFormat("yyyy년 M월 d일 (E)", Locale.getDefault())

        for (chat in chats.sortedBy { it.timestamp }) {
            val dateStr = formatter.format(Date(chat.timestamp))
            if (dateStr != lastDate) {
                items.add(ChatItem.DateHeader(dateStr))
                lastDate = dateStr
            }
            items.add(ChatItem.Message(chat))
        }

        return items
    }

    fun deleteAllMessages(roomId: String) {
        chatRepository.deleteAllMessages(roomId)
    }

    fun leaveChatRoom(roomId: String) {
        chatRepository.leaveChatRoom(roomId)
    }
}