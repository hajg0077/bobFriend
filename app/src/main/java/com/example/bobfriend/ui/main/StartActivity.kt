package com.example.bobfriend.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.bobfriend.ui.auth.LoginActivity
import com.google.firebase.auth.FirebaseAuth

class StartActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Firebase 로그인 여부 확인
        val currentUser = FirebaseAuth.getInstance().currentUser

        if (currentUser != null) {
            // ✅ 로그인된 경우 → MainActivity로
            startActivity(Intent(this, MainActivity::class.java))
        } else {
            // ❌ 로그인 안된 경우 → LoginActivity로
            startActivity(Intent(this, LoginActivity::class.java))
        }

        finish() // StartActivity는 종료
    }
}