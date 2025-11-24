package com.example.bobfriend.data.repository

import android.content.Context
import android.util.Log
import com.example.bobfriend.data.local.chat.ChatDatabase
import com.example.bobfriend.data.local.chat.ChatEntity
import com.example.bobfriend.data.local.chatList.ChatRoomEntity
import com.example.bobfriend.utils.FirebaseManager
import com.google.firebase.Firebase
import com.google.firebase.database.database
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ChatRepository(context: Context) {

    private val db = ChatDatabase.getInstance(context)
    private val dao = db.chatDao()
    private val chatListDao = db.chatRoomDao()

    suspend fun isChatRoomExists(roomId: String): Boolean {
        return chatListDao.exists(roomId) > 0
    }

    suspend fun updateMessageLastTime(roomId: String, message: String, timestamp: Long) {
        chatListDao.updateMessageLastTime(roomId, message, timestamp)
    }

    suspend fun getMessages(roomId: String): List<ChatEntity> {
        return dao.getMessages(roomId)
    }

    suspend fun saveMessage(chat: ChatEntity) {
        dao.insertMessage(chat)
    }

    /**
     * Firebase에 메시지를 전송하고, 성공 시 messageId 포함된 ChatEntity 반환
     * @param roomId 채팅방 ID
     * @param chat 전송할 메시지 객체 (messageId는 null 상태)
     * @param onResult 전송 결과 (성공 여부 + messageId 포함된 ChatEntity)
     */
    fun sendMessage(
        roomId: String,
        chat: ChatEntity,
        onResult: (Boolean, ChatEntity?) -> Unit  // ✅ 성공/실패 콜백 추가
    ) {
        FirebaseManager.sendMessage(roomId, chat) { success, key ->
            if (success && key != null) {
                val updated = chat.copy(messageId = key)
                onResult(true, updated)
            } else {
                onResult(false, null)
            }
        }
    }

    suspend fun getMessagesPaged(roomId: String, pageSize: Int, offset: Int): List<ChatEntity> {
        return dao.getMessagesPaged(roomId, pageSize, offset)
    }

    fun deleteMessage(chat: ChatEntity) {
        val key = chat.messageId ?: return

        val updates = mapOf(
            "message" to "삭제된 메시지입니다.",
            "isDeleted" to true
        )

        Firebase.database.getReference("chats")
            .child(chat.roomId)
            .child(key)
            .updateChildren(updates)
            .addOnSuccessListener {
                Log.d("FirebaseDelete", "메시지 삭제 성공: $key")
            }
            .addOnFailureListener {
                Log.e("FirebaseDelete", "메시지 삭제 실패: ${it.message}")
            }
    }

    fun deleteAllMessages(roomId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            dao.deleteMessagesByRoomId(roomId)
        }
    }

    fun leaveChatRoom(roomId: String) {
        Firebase.database.getReference("chats").child(roomId).removeValue()

        CoroutineScope(Dispatchers.IO).launch {
            dao.deleteMessagesByRoomId(roomId)
            chatListDao.deleteRoom(roomId)
        }
    }

    /**
     * 📦 새로운 채팅방 정보를 Room DB에 저장하는 함수
     */
    suspend fun saveChatListLocally(chatRoom: ChatRoomEntity) {
        Log.d("ChatRepository", "💾 채팅방 로컬 저장: ${chatRoom.roomId}")
        chatListDao.insertChatRoom(chatRoom)
    }
}
