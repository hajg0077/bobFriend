package com.example.bobfriend.utils

import android.content.Context
import android.util.Log
import com.google.firebase.database.DatabaseReference

object BlockManager {
    private val TAG = "BlockManager"
    private lateinit var context: Context
    private lateinit var db: DatabaseReference

    /**
     * BlockManager를 사용하기 전에 반드시 초기화해야 함
     */
    fun init(appContext: Context, database: DatabaseReference) {
        context = appContext.applicationContext
        db = database
    }

    /**
     * 🔄 Firebase에서 내 차단 유저 목록을 가져와 SharedPreferences에 저장하는 함수
     */
    fun syncBlockedUsers(myId: String, onComplete: () -> Unit) {
        Log.d(TAG, "🛠️ 차단 유저 목록 동기화 시작: $myId")

        db.child("blocks").child(myId)
            .get()
            .addOnSuccessListener { snapshot ->
                val prefs = context.getSharedPreferences("blocked_users", Context.MODE_PRIVATE)
                prefs.edit().clear().apply()

                snapshot.children.forEach {
                    val blockedId = it.key ?: return@forEach
                    Log.d(TAG, "차단된 사용자 동기화: $blockedId")
                    prefs.edit().putBoolean(blockedId, true).apply()
                }

                Log.d(TAG, "✅ 차단 목록 동기화 완료")
                onComplete()
            }.addOnFailureListener {
                Log.e(TAG, "❌ 차단 목록 동기화 실패: ${it.message}")
                onComplete()
            }
    }

    /**
     * 📦 로컬 SharedPreferences에 저장된 차단 유저 목록에서 해당 사용자가 차단되었는지 확인
     */
    fun isBlockedLocally(senderId: String): Boolean {
        val prefs = context.getSharedPreferences("blocked_users", Context.MODE_PRIVATE)
        val result = prefs.getBoolean(senderId, false)
        Log.d(TAG, "📡 로컬 차단 여부 확인: $senderId → $result")
        return result
    }
}