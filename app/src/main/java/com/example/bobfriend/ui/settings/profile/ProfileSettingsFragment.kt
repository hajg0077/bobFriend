package com.example.bobfriend.ui.settings.profile

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bobfriend.R
import com.example.bobfriend.databinding.FragmentProfileSettingsBinding
import com.example.bobfriend.ui.settings.profileHistory.ProfileHistoryDialogFragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import androidx.navigation.fragment.findNavController
import com.example.bobfriend.utils.CloudinaryManager
import com.google.firebase.database.GenericTypeIndicator

class ProfileSettingsFragment : Fragment() {
    private val TAG = "ProfileSettingsFragment"
    private lateinit var binding: FragmentProfileSettingsBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentProfileSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 🔙 툴바 설정
        binding.toolbarProfileSettings.setNavigationIcon(R.drawable.ic_arrow_back)
        binding.toolbarProfileSettings.setNavigationOnClickListener {
            findNavController().navigateUp() // 이전 프래그먼트로 이동 (SettingsFragment)
        }

        setupProfileSettingsMenu()
    }

    /**
     * 프로필 설정 메뉴를 리사이클러뷰로 구성
     */
    private fun setupProfileSettingsMenu() {
        val menuItems = listOf("닉네임 수정", "프로필 사진 수정", "이전 프로필 보기", "MBTI 수정", "상태메시지 수정")

        binding.rvProfileSettings.layoutManager = LinearLayoutManager(requireContext())
        binding.rvProfileSettings.adapter = ProfileSettingsAdapter(menuItems) { title ->
            when (title) {
                "닉네임 수정" -> {
                    NicknameEditDialogFragment().show(parentFragmentManager, "NicknameEditDialog")
                }
                "프로필 사진 수정" -> {
                    val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                    pickImageLauncher.launch(intent)
                }
                "이전 프로필 보기" -> {
                    ProfileHistoryDialogFragment().show(parentFragmentManager, "ProfileHistoryDialog")
                }
                "MBTI 수정" -> {
                    MbtiSelectDialogFragment().show(parentFragmentManager, "MbtiSelectDialog")
                }
                "상태메시지 수정" -> {
                    StatusMessageEditDialogFragment().show(parentFragmentManager, "StatusMessageDialog")
                }
            }
        }
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            Log.i(TAG, "pickImageLauncher RESULT_OK | uri : $uri")
            uri?.let { uploadProfileImage(it) }
        }
    }

    private fun uploadProfileImage(imageUri: Uri) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid.isNullOrEmpty()) {
            Toast.makeText(requireContext(), "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
            return
        }

        if (imageUri.toString().isEmpty()) {
            Toast.makeText(requireContext(), "유효하지 않은 이미지입니다.", Toast.LENGTH_SHORT).show()
            return
        }

        Log.d(TAG, "이미지 업로드 시작: $imageUri")

        // ✅ CloudinaryManager를 이용해 업로드
        CloudinaryManager.uploadImage(requireContext(), imageUri) { imageUrl, publicId ->
            if (imageUrl != null && publicId != null) {
                saveCurrentProfileUrl(uid, imageUrl)
                addToProfileHistory(uid, imageUrl)
                Toast.makeText(requireContext(), "프로필이 변경되었습니다.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "업로드 실패", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * 현재 프로필 URL을 Firebase에 저장
     */
    private fun saveCurrentProfileUrl(uid: String, url: String) {
        FirebaseDatabase.getInstance().getReference("users")
            .child(uid)
            .child("profileUrl")
            .setValue(url)
    }

    /**
     * 프로필 히스토리에 새 URL과 publicId 추가 (최대 5개 유지)
     */
    private fun addToProfileHistory(uid: String, newUrl: String) {
        val ref = FirebaseDatabase.getInstance().getReference("users")
            .child(uid)
            .child("profileHistoryUrls")

        ref.get().addOnSuccessListener { snapshot ->
            val currentList = snapshot.getValue(object : GenericTypeIndicator<List<String>>() {}) ?: emptyList()

            val updatedList = (currentList + newUrl).takeLast(5) // 최대 5개 유지
            ref.setValue(updatedList)
                .addOnSuccessListener {
                    Log.d(TAG, "✅ 프로필 히스토리 업데이트 완료 (${updatedList.size}개)")
                }
        }
    }
}