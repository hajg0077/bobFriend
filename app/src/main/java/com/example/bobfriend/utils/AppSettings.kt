package com.example.bobfriend.utils

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.preference.PreferenceManager
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object AppSettings {
    private lateinit var prefs: SharedPreferences

    /**
     * 앱 시작 시 Application 클래스에서 반드시 호출해야 함
     */
    fun init(context: Context) {
        prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        Log.d("AppSettings", "✅ AppSettings 초기화 완료")
    }

    fun getNickname(): String? = prefs.getString("nickname", null)
    fun setNickname(value: String) = prefs.edit().putString("nickname", value).apply()

    @Deprecated("profileUrl은 Firebase에서만 관리됨")
    fun getProfileUrl(): String? = prefs.getString("profileUrl", "")
    @Deprecated("profileUrl은 Firebase에서만 관리됨")
    fun setProfileUrl(value: Uri) = prefs.edit().putString("profileUrl", value.toString()).apply()

    fun getStatusMessage(): String? = prefs.getString("statusMessage", null)
    fun setStatusMessage(value: String) = prefs.edit().putString("statusMessage", value).apply()

    fun getMbti(): String = prefs.getString("mbti", "") ?: ""
    fun setMbti(value: String) = prefs.edit().putString("mbti", value).apply()

    fun getMaxDistance(): Int = prefs.getInt("maxDistance", 1)
    fun setMaxDistance(km: Int) = prefs.edit().putInt("maxDistance", km).apply()

    @Deprecated("profileHistory는 Firebase에서만 사용됨")
    fun setProfileHistory(list: List<String>) {
        val trimmed = list.takeLast(5)
        val json = Gson().toJson(trimmed)
        prefs.edit().putString("profileHistory", json).apply()
    }
    @Deprecated("profileHistory는 Firebase에서만 사용됨")
    fun getProfileHistory(): List<String> {
        val json = prefs.getString("profileHistory", "[]")
        return Gson().fromJson(json, object : TypeToken<List<String>>() {}.type)
    }
}
