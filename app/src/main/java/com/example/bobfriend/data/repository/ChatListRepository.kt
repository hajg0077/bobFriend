package com.example.bobfriend.data.repository

import android.content.Context
import com.example.bobfriend.data.local.chat.ChatDatabase
import com.example.bobfriend.data.local.chatList.ChatRoomEntity
import com.example.bobfriend.data.model.UserItem
import com.example.bobfriend.utils.FirebaseManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ChatListRepository(context: Context) {

    private val dao = ChatDatabase.getInstance(context).chatRoomDao()

    /**
     * Firebase에서 실시간 메시지를 수신하여
     * Room DB에 채팅방 정보를 갱신한다.
     *
     * @param roomId 채팅방 ID
     * @param currentUserId 내 UID
     * @param otherUserItem 상대방 유저 정보 (닉네임, 위치 등 포함)
     */
    fun listenAndUpdateRooms(roomId: String, currentUserId: String, otherUserItem: UserItem) {
        FirebaseManager.listenMessages(roomId) { msg ->
            CoroutineScope(Dispatchers.IO).launch {
                val lastMsg = ChatRoomEntity(
                    roomId = roomId,
                    otherUserId = otherUserItem.id,
                    otherNickname = otherUserItem.nickname,
                    otherLat = otherUserItem.latitude,
                    otherLng = otherUserItem.longitude,
                    lastMessage = msg.message,
                    lastTimestamp = msg.timestamp
                )
                dao.insertOrUpdate(lastMsg)
            }
        }
    }

    suspend fun getAllRooms(): List<ChatRoomEntity> {
        return dao.getAllChatRooms()
    }
}