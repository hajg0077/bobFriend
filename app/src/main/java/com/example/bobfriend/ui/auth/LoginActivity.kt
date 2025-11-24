package com.example.bobfriend.ui.auth

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.bobfriend.databinding.ActivityLoginBinding
import com.example.bobfriend.ui.main.MainActivity
import com.example.bobfriend.utils.BlockManager
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.database.FirebaseDatabase
import com.kakao.sdk.auth.model.OAuthToken
import com.kakao.sdk.user.UserApiClient

class LoginActivity : ComponentActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var firebaseAuth: FirebaseAuth

    private val TAG = "LoginActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()

        setupGoogleLogin()
        setupKakaoLogin()
    }

    /**
     * Google 로그인 초기화 및 버튼 이벤트 설정
     */
    private fun setupGoogleLogin() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(com.example.bobfriend.R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)

        binding.btnGoogleLogin.setOnClickListener {
            val intent = googleSignInClient.signInIntent
            googleLoginLauncher.launch(intent)
        }
    }

    private val googleLoginLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.result
                val credential = GoogleAuthProvider.getCredential(account.idToken, null)
                firebaseAuth.signInWithCredential(credential)
                    .addOnSuccessListener {
                        Log.d(TAG, "Google 로그인 성공")
                        checkUserProfileSetup()
                    }
                    .addOnFailureListener {
                        Log.e(TAG, "Google 로그인 Firebase 인증 실패", it)
                        Toast.makeText(this, "Google 로그인 실패", Toast.LENGTH_SHORT).show()
                    }
            } catch (e: Exception) {
                Log.e(TAG, "Google 로그인 예외", e)
            }
        }
    }

    /**
     * Kakao 로그인 버튼 이벤트 처리
     */
    private fun setupKakaoLogin() {
        binding.btnKakaoLogin.setOnClickListener {
            if (UserApiClient.instance.isKakaoTalkLoginAvailable(this)) {
                UserApiClient.instance.loginWithKakaoTalk(this) { token, error ->
                    handleKakaoLogin(token, error)
                }
            } else {
                UserApiClient.instance.loginWithKakaoAccount(this) { token, error ->
                    handleKakaoLogin(token, error)
                }
            }
        }
    }

    /**
     * 카카오 로그인 콜백 처리
     */
    private fun handleKakaoLogin(token: OAuthToken?, error: Throwable?) {
        if (error != null) {
            Log.e(TAG, "카카오 로그인 실패", error)
            Toast.makeText(this, "카카오 로그인 실패", Toast.LENGTH_SHORT).show()
        } else if (token != null) {
            Log.d(TAG, "카카오 로그인 성공 - accessToken: ${token.accessToken}")
            // 별도 Firebase 인증 없이 사용자 프로필로 바로 이동
            checkUserProfileSetup()
        }
    }

    /**
     * 사용자 프로필이 설정되어 있는지 확인하고 메인/프로필화면으로 분기
     */
    private fun checkUserProfileSetup() {
        Log.i(TAG, "checkUserProfileSetup init")
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("users").child(uid)

        ref.get().addOnSuccessListener { snapshot ->
            Log.i(TAG, "여기 안타는듯")
            val hasProfileData = snapshot.child("nickname").exists()
                    && snapshot.child("mbti").exists()
                    && snapshot.child("statusMessage").exists()

            if (snapshot.exists() && hasProfileData) {
                startActivity(Intent(this, MainActivity::class.java))
            } else {
                startActivity(Intent(this, ProfileSetupActivity::class.java))
            }
            BlockManager.syncBlockedUsers(uid) {
                Log.d(TAG, "차단 목록 동기화 완료")
            }
            finish()
        }
    }
}