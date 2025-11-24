package com.example.bobfriend.data.local.chatList

import androidx.room.*

@Dao
interface ChatRoomDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(chatRoom: ChatRoomEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatRoom(chat: ChatRoomEntity)

    @Query("SELECT * FROM chat_rooms ORDER BY lastTimestamp DESC")
    suspend fun getAllChatRooms(): List<ChatRoomEntity>

    @Query("DELETE FROM chat_rooms WHERE roomId = :roomId")
    suspend fun deleteRoom(roomId: String)

    @Query("SELECT COUNT(*) FROM chat_rooms WHERE roomId = :roomId")
    suspend fun exists(roomId: String): Int

    @Query("UPDATE chat_rooms SET lastMessage = :message, lastTimestamp = :timestamp WHERE roomId = :roomId")
    suspend fun updateMessageLastTime(roomId: String, message: String, timestamp: Long)
}