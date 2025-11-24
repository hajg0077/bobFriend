package com.example.bobfriend.ui.settings.account

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContentProviderCompat.requireContext
import androidx.core.content.ContextCompat.startActivity
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.bobfriend.R
import com.example.bobfriend.databinding.FragmentAccountSettingsBinding
import com.example.bobfriend.ui.auth.LoginActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase

class AccountSettingsFragment : Fragment() {

    private lateinit var binding: FragmentAccountSettingsBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = Firebase.database.reference

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentAccountSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // 🔙 툴바 설정
        binding.toolbarSettings.setNavigationIcon(R.drawable.ic_arrow_back)
        binding.toolbarSettings.setNavigationOnClickListener {
            findNavController().navigateUp() // 이전 프래그먼트로 이동 (SettingsFragment)
        }

        binding.btnLogout.setOnClickListener {
            handleLogout()
        }

        binding.btnDeleteAccount.setOnClickListener {
            confirmAccountDeletion()
        }
    }

    /** 로그아웃 처리 후 로그인 화면으로 이동 */
    private fun handleLogout() {
        auth.signOut()
        Toast.makeText(requireContext(), "로그아웃되었습니다", Toast.LENGTH_SHORT).show()
        navigateToLogin()
    }

    /** 회원 탈퇴 확인 다이얼로그 */
    private fun confirmAccountDeletion() {
        AlertDialog.Builder(requireContext())
            .setTitle("회원 탈퇴")
            .setMessage("정말 계정을 삭제하시겠습니까?")
            .setPositiveButton("삭제") { _, _ ->
                deleteAccount()
            }
            .setNegativeButton("취소", null)
            .show()
    }

    /** 계정 삭제 처리: Auth + DB 제거 */
    private fun deleteAccount() {
        val user = auth.currentUser
        val uid = user?.uid ?: return

        // DB 데이터 삭제
        db.child("users").child(uid).removeValue()
        db.child("blocks").child(uid).removeValue()
        db.child("chats").orderByChild("senderId").equalTo(uid) // 선택적 삭제
        // 더 필요한 경우 추가 삭제 가능

        // Firebase Auth에서 계정 삭제
        user.delete()
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "계정이 삭제되었습니다", Toast.LENGTH_SHORT).show()
                navigateToLogin()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "삭제 실패: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun navigateToLogin() {
        val intent = Intent(requireContext(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }
}
