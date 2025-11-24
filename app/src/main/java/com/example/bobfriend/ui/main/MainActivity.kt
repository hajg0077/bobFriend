package com.example.bobfriend.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.bobfriend.R
import com.example.bobfriend.databinding.ActivityMainBinding
import com.example.bobfriend.ui.chat.ChatListFragment
import com.example.bobfriend.ui.map.MainMapFragment
import com.example.bobfriend.ui.settings.SettingsFragment
import com.example.bobfriend.utils.LocationManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class MainActivity : AppCompatActivity() {
    private val TAG = "MainActivity"
    private lateinit var binding: ActivityMainBinding
    private val REQUEST_PERMISSION_CODE = 10001
    private var lastBackPressedTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (hasLocationPermission()) {
            updateMyLocation()
        } else {
            requestPermissionsIfNeeded()
        }

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNavigation.setupWithNavController(navController)

        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked), // 선택됨
            intArrayOf(-android.R.attr.state_checked) // 선택 안됨
        )

        val colors = intArrayOf(
            Color.parseColor("#3A86FF"),  // 선택 색상
            Color.parseColor("#999999")   // 기본 색상
        )

        val colorStateList = ColorStateList(states, colors)

        // 아이콘과 텍스트 색상 수동 적용
        bottomNavigation.itemIconTintList = colorStateList
        bottomNavigation.itemTextColor = colorStateList

        val selectedTab = savedInstanceState?.getInt("SELECTED_TAB") ?: R.id.mainMapFragment
        binding.bottomNavigation.selectedItemId = selectedTab
        // ✅ 위치 권한 요청
        setupBottomNavigation(savedInstanceState)
    }

    private fun hasLocationPermission(): Boolean {
        return REQUIRED_PERMISSIONS.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    // ✅ 권한 목록: 필요 시 추가 관리 가능
    private val REQUIRED_PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    /**
     * BottomNavigation + NavigationController 연동
     */
    private fun setupBottomNavigation(savedInstanceState: Bundle?) {
        val navHostFragment = supportFragmentManager
            .findFragmentById(binding.navHostFragment.id) as NavHostFragment
        val navController = navHostFragment.navController

        val bottomNavigation = findViewById<BottomNavigationView>(binding.bottomNavigation.id)
        bottomNavigation.setupWithNavController(navController)

        // ✅ 이전에 선택한 탭 복원
        val selectedTab = savedInstanceState?.getInt("SELECTED_TAB") ?: R.id.mainMapFragment
        bottomNavigation.selectedItemId = selectedTab
    }

    /**
     * 선택된 탭 ID 저장
     */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("SELECTED_TAB", binding.bottomNavigation.selectedItemId)
    }

    /**
     * 필요한 권한이 없으면 사용자에게 요청한다.
     */
    private fun requestPermissionsIfNeeded() {
        val missingPermissions = REQUIRED_PERMISSIONS.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                missingPermissions.toTypedArray(),
                REQUEST_PERMISSION_CODE
            )
        }
    }

    /**
     * 권한 요청 결과 처리
     */
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                updateMyLocation()
            } else {
                val permanentlyDenied = permissions.any { permission ->
                    !ActivityCompat.shouldShowRequestPermissionRationale(this, permission)
                }

                if (permanentlyDenied) {
                    // 🔒 영구 거부된 권한이 있음 → 설정화면 안내 다이얼로그 표시
                    showPermissionDeniedDialog()
                }
            }
        }
    }

    override fun onBackPressed() {
        val currentFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
            ?.childFragmentManager?.primaryNavigationFragment

        val isTopLevelFragment = currentFragment is MainMapFragment ||
                currentFragment is ChatListFragment ||
                currentFragment is SettingsFragment

        if (isTopLevelFragment) {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastBackPressedTime < 2000) {
                finish() // 앱 종료
            } else {
                Toast.makeText(this, "한 번 더 누르면 앱이 종료됩니다.", Toast.LENGTH_SHORT).show()
                lastBackPressedTime = currentTime
            }
        } else {
            super.onBackPressed() // 일반 뒤로가기
        }
    }

    private fun showPermissionDeniedDialog() {
        AlertDialog.Builder(this)
            .setTitle("위치 권한이 필요합니다")
            .setMessage("앱에서 위치 서비스를 사용하려면 설정에서 권한을 허용해 주세요.")
            .setPositiveButton("설정으로 이동") { _, _ ->
                // 설정 화면 이동
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
                startActivity(intent)
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun updateMyLocation() {
        val locationManager = LocationManager(this)

        locationManager.getCurrentLocation(
            onSuccess = { location ->
                val lat = location.latitude
                val lng = location.longitude
                Log.d(TAG, "📍 내 위치: $lat, $lng")

                // ✅ Firebase에 위치 저장
                val myUserId = FirebaseAuth.getInstance().currentUser?.uid
                if (myUserId != null) {
                    val userRef = FirebaseDatabase.getInstance().getReference("users/$myUserId")
                    userRef.child("lat").setValue(lat)
                    userRef.child("lng").setValue(lng)
                }
            },
            onFailure = {
                Log.w(TAG, "⚠️ 위치 정보를 가져올 수 없습니다.")
            }
        )
    }
}