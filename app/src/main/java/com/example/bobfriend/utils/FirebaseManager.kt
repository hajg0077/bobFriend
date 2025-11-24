package com.example.bobfriend.utils

import android.util.Log
import com.example.bobfriend.data.local.chat.ChatEntity
import com.example.bobfriend.data.local.chatList.ChatRoomEntity
import com.example.bobfriend.data.model.UserItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.database

object FirebaseManager {
    private val db: DatabaseReference = FirebaseDatabase.getInstance().reference

    fun blockUser(myId: String, targetId: String, onComplete: (Boolean) -> Unit) {
        db.child("blocks").child(myId).child(targetId)
            .setValue(true)
            .addOnCompleteListener { onComplete(it.isSuccessful) }
    }

    fun isBlocked(myId: String, senderId: String, onResult: (Boolean) -> Unit) {
        db.child("blocks").child(myId).child(senderId)
            .get().addOnSuccessListener {
                onResult(it.exists())
            }.addOnFailureListener {
                onResult(false)
            }
    }

    /**
     * 메시지를 Firebase에 전송하고, push().key를 messageId로 사용하여 저장한다.
     * @param roomId 채팅방 ID
     * @param chat 메시지 내용 (messageId는 이 안에 null 상태로 들어옴)
     * @param onResult 전송 성공 여부와 생성된 messageId를 콜백으로 전달
     */
    fun sendMessage(
        roomId: String,
        chat: ChatEntity,
        onResult: (Boolean, String?) -> Unit
    ) {
        val key = Firebase.database.getReference("chats").child(roomId).push().key
        if (key == null) {
            onResult(false, null)
            return
        }

        val chatWithId = chat.copy(messageId = key)

        Firebase.database.getReference("chats")
            .child(roomId)
            .child(key)
            .setValue(chatWithId)
            .addOnSuccessListener {
                Log.d("FirebaseManager", "메시지 전송 성공 - key: $key")
                onResult(true, key)
            }
            .addOnFailureListener {
                Log.e("FirebaseManager", "메시지 전송 실패: ${it.message}")
                onResult(false, null)
            }
    }

    fun listenMessages(roomId: String, onNewMessage: (ChatEntity) -> Unit) {
        db.child("chats").child(roomId).addChildEventListener(object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                snapshot.getValue(ChatEntity::class.java)?.let { onNewMessage(it) }
            }

            override fun onCancelled(error: DatabaseError) {}
            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
        })
    }

    /**
     * 채팅 시작 또는 메시지 전송 시 Firebase에 채팅방 정보를 양쪽 사용자에게 저장한다.
     *
     * @param myUserId 현재 사용자 UID
     * @param otherUser 상대방 UserItem (id, nickname, profileUrl, 위치 포함)
     * @param roomId 채팅방 ID
     * @param lastMessage 최근 메시지
     * @param timestamp 메시지 전송 시각 (밀리초)
     */
    fun registerChatRoomToFirebase(
        myUserId: String,
        otherUser: UserItem,
        roomId: String,
        otherLat: Double,
        otherLng: Double,
        lastMessage: String,
        timestamp: Long
    ) {
        val myRef = FirebaseDatabase.getInstance().getReference("chat_rooms").child(myUserId).child(roomId)
        val otherRef = FirebaseDatabase.getInstance().getReference("chat_rooms").child(otherUser.id).child(roomId)

        val myRoom = ChatRoomEntity(
            roomId = roomId,
            otherUserId = otherUser.id,
            otherNickname = otherUser.nickname,
            otherProfileUrl = otherUser.profileUrl,
            otherLat = otherLat,
            otherLng = otherLng,
            lastMessage = lastMessage,
            lastTimestamp = timestamp
        )

        val otherRoom = ChatRoomEntity(
            roomId = roomId,
            otherUserId = myUserId,
            otherNickname = AppSettings.getNickname() ?: "알 수 없음",
            otherProfileUrl = "",
            otherLat = otherLat,
            otherLng = otherLng,
            lastMessage = lastMessage,
            lastTimestamp = timestamp
        )

        myRef.setValue(myRoom)
        otherRef.setValue(otherRoom)
    }

    fun updateMessageLastTimeToFirebase(myUserId: String, otherUserId: String, roomId: String, message: String, timestamp: Long) {
        val myRef = FirebaseDatabase.getInstance().getReference("chat_rooms").child(myUserId).child(roomId)
        val otherRef = FirebaseDatabase.getInstance().getReference("chat_rooms").child(otherUserId).child(roomId)

        val updates = mapOf(
            "lastMessage" to message,
            "lastTimestamp" to timestamp
        )
        myRef.updateChildren(updates)
        otherRef.updateChildren(updates)
    }

    fun fetchProfileHistoryToFirebase(userId: String, onResult: (List<String>) -> Unit) {
        val ref = FirebaseDatabase.getInstance()
            .getReference("users")
            .child(userId)
            .child("profileHistory")

        ref.get()
            .addOnSuccessListener { snapshot ->
                val result = snapshot.children.mapNotNull { it.getValue(String::class.java) }
                onResult(result)
            }
            .addOnFailureListener {
                Log.e("FirebaseManager", "❌ 프로필 히스토리 불러오기 실패: ${it.message}")
                onResult(emptyList())
            }
    }

    fun saveNicknameToFirebase(nickname: String, onResult: (success: Boolean) -> Unit) {
        // 로컬 SharedPreferences에 저장
        AppSettings.setNickname(nickname)

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            Log.e("saveNickname", "로그인된 유저가 없습니다.")
            onResult(false)
            return
        }

        // Firebase Realtime Database에 업데이트
        val updates = mapOf("nickname" to nickname)
        FirebaseDatabase.getInstance().getReference("users")
            .child(uid)
            .updateChildren(updates)
            .addOnSuccessListener {
                Log.d("saveNickname", "닉네임 Firebase에 저장 완료")
                onResult(true)
            }
            .addOnFailureListener { e ->
                Log.e("saveNickname", "닉네임 저장 실패", e)
                onResult(false)
            }
    }

    fun saveStatusMessageToFirebase(statusMessage: String, onComplete: (Boolean) -> Unit) {
        val uid = Firebase.auth.currentUser?.uid
        if (uid == null) {
            onComplete(false)
            return
        }

        AppSettings.setStatusMessage(statusMessage)

        Firebase.database.getReference("users/$uid/statusMessage")
            .setValue(statusMessage)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { e ->
                Log.e("FirebaseManager", "상태메시지 저장 실패", e)
                onComplete(false)
            }
    }

    fun saveMbtiToFirebase(mbti: String, onComplete: (Boolean) -> Unit) {
        val uid = Firebase.auth.currentUser?.uid
        if (uid == null) {
            onComplete(false)
            return
        }

        AppSettings.setMbti(mbti)

        Firebase.database.getReference("users/$uid/mbti")
            .setValue(mbti)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { e ->
                Log.e("FirebaseManager", "MBTI 저장 실패", e)
                onComplete(false)
            }
    }
}