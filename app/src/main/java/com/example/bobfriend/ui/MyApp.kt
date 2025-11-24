package com.example.bobfriend.ui

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.bobfriend.R
import com.example.bobfriend.utils.AppSettings
import com.example.bobfriend.utils.BlockManager
import com.example.bobfriend.utils.CloudinaryManager
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase
import com.kakao.sdk.common.KakaoSdk

class MyApp : Application() {

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        CloudinaryManager.init(this)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        KakaoSdk.init(this, getString(R.string.kakao_native_app_key))
        // ✅ Firebase Database 초기화
        val db = FirebaseDatabase.getInstance().reference
        AppSettings.init(this)
        // ✅ BlockManager 초기화
        BlockManager.init(this, db)

        // 🔍 로그로 확인
        android.util.Log.d("MyApp", "✅ MyApp 초기화 완료")
    }
}