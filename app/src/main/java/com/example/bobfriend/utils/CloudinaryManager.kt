package com.example.bobfriend.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import com.cloudinary.Cloudinary
import com.example.bobfriend.BuildConfig
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object CloudinaryManager {
    fun init(context: Context) {
        val config = HashMap<String, Any>().apply {
            put("cloud_name", BuildConfig.CLOUD_NAME)
            put("api_key", BuildConfig.CLOUDINARY_API_KEY)
            put("api_secret", BuildConfig.CLOUDINARY_API_SECRET)
        }

        MediaManager.init(context, config)
    }

    fun uploadImage(
        context: Context,
        imageUri: Uri,
        onComplete: (imageUrl: String?, publicId: String?) -> Unit
    ) {
        MediaManager.get().upload(imageUri)
            .option("folder", "profile_images/")
            .callback(object : UploadCallback {
                override fun onStart(requestId: String?) {}
                override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {}

                override fun onSuccess(requestId: String?, resultData: Map<*, *>) {
                    val url = resultData["secure_url"] as? String
                    val publicId = resultData["public_id"] as? String
                    Log.d("CloudinaryManager", "업로드 성공: $url, $publicId")
                    onComplete(url, publicId)
                }

                override fun onError(requestId: String?, error: ErrorInfo?) {
                    Log.e("CloudinaryManager", "업로드 실패: ${error?.description}")
                    onComplete(null, null)
                }

                override fun onReschedule(requestId: String?, error: ErrorInfo?) {
                    Log.w("CloudinaryManager", "재스케줄 발생: ${error?.description}")
                }
            })
            .dispatch()
    }

    fun deleteImage(publicId: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val config: MutableMap<String, String> = mutableMapOf(
                    "cloud_name" to BuildConfig.CLOUD_NAME,
                    "api_key" to BuildConfig.CLOUDINARY_API_KEY,
                    "api_secret" to BuildConfig.CLOUDINARY_API_SECRET
                )

                val cloudinary = Cloudinary(config)
                val result = cloudinary.uploader().destroy(publicId, mapOf("invalidate" to true))

                Log.d("CloudinaryManager", "삭제 성공: $result")
            } catch (e: Exception) {
                Log.e("CloudinaryManager", "삭제 실패", e)
            }
        }
    }

    fun getImageUrl(publicId: String): String {
        return "https://res.cloudinary.com/${BuildConfig.CLOUD_NAME}/image/upload/$publicId"
    }

    fun extractPublicId(url: String): String {
        // 예시: https://res.cloudinary.com/<cloud_name>/image/upload/profile/abc123.jpg
        val parts = url.split("/upload/")
        return parts.getOrNull(1)?.substringBeforeLast(".") ?: ""
    }
}