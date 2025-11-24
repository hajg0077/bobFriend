package com.example.bobfriend.utils

import android.app.ActivityManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.bobfriend.R
import com.example.bobfriend.ui.chat.ChatActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class FirebaseMessagingService : FirebaseMessagingService() {
    private val TAG = "FirebaseMessagingService"

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New token: $token")
        // 서버에 토큰 저장 (예: users/{uid}/fcmToken)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        val senderId = data["senderId"] ?: return
        val roomId = data["roomId"] ?: return
        val message = data["message"] ?: return
        val otherUserNickname = data["nickname"] ?: "새 메시지"

        // 🔒 차단 여부 확인 (비동기 X, 로컬에서 즉시 판단)
        if (BlockManager.isBlockedLocally(senderId)) {
            Log.d("FCM", "차단된 유저 메시지 무시: $senderId")
            return
        }

        // 🚫 앱이 포그라운드일 때는 알림 무시
        if (isAppInForeground(this)) {
            Log.d("FCM", "앱 포그라운드 상태, 알림 무시")
            return
        }

        showNotification("$otherUserNickname 님의 메시지", message, roomId, senderId)
    }

    private fun showNotification(title: String, message: String, roomId: String, otherUserId: String) {
        val intent = Intent(this, ChatActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("roomId", roomId)
            putExtra("otherUserId", otherUserId)
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, "chat_channel")
            .setSmallIcon(R.drawable.ic_chat)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(1001, notification)
    }

    private fun isAppInForeground(context: Context): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val appProcesses = activityManager.runningAppProcesses ?: return false
        val packageName = context.packageName

        for (appProcess in appProcesses) {
            if (appProcess.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
                && appProcess.processName == packageName) {
                return true
            }
        }
        return false
    }
}
