package com.example.bobfriend.data.local.chat

import androidx.room.*

@Dao
interface ChatDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(message: ChatEntity)

    @Query("SELECT * FROM chat_messages WHERE roomId = :roomId ORDER BY timestamp ASC")
    suspend fun getMessages(roomId: String): List<ChatEntity>

    @Query("SELECT * FROM chat_messages WHERE roomId = :roomId ORDER BY timestamp DESC LIMIT :pageSize OFFSET :offset")
    suspend fun getMessagesPaged(roomId: String, pageSize: Int, offset: Int): List<ChatEntity>

    @Query("DELETE FROM chat_messages WHERE roomId = :roomId")
    suspend fun deleteMessagesByRoomId(roomId: String)
}