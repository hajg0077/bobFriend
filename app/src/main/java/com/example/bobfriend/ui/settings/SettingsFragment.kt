package com.example.bobfriend.ui.settings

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
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.bobfriend.R
import com.example.bobfriend.data.model.SettingsMenuId
import com.example.bobfriend.data.model.SettingsMenuItem
import com.example.bobfriend.databinding.FragmentSettingsBinding
import com.example.bobfriend.ui.settings.profileHistory.ProfileHistoryAdapter
import com.example.bobfriend.ui.settings.profileHistory.ProfileHistoryDialogFragment
import com.example.bobfriend.utils.AppSettings
import com.example.bobfriend.utils.CloudinaryManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.GenericTypeIndicator
import com.google.firebase.database.ValueEventListener

class SettingsFragment : Fragment() {
    private val TAG = "SettingsFragment"
    private lateinit var binding: FragmentSettingsBinding

    private lateinit var profileHistoryAdapter: ProfileHistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        Log.d(TAG, "설정 화면 생성됨")

        // 1. 어댑터 먼저 세팅
        profileHistoryAdapter = ProfileHistoryAdapter { imageUrl ->
            val dialog = ProfileHistoryDialogFragment.newInstance(imageUrl)
                .setOnApplyClickListener { selectedUrl ->
                    applyProfileUrl(selectedUrl)
                }
            dialog.show(parentFragmentManager, "ProfilePreview")
        }
        binding.rvProfileHistory.apply {
            adapter = profileHistoryAdapter
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        }

        // 2. 프로필 히스토리 먼저 불러오고
        loadProfileHistory()

        // 3. 사용자 프로필 설정
        setupUserProfile()

        // 4. 메뉴 설정
        setupSettingsMenu()
    }

    /**
     * 상단에 사용자 프로필 정보(이미지, 이름, 이메일)를 설정한다.
     */
    private fun setupUserProfile() {
        Log.i(TAG, "setupUserProfile init")
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val userRef = FirebaseDatabase.getInstance().getReference("users").child(uid)
        binding.tvName.text = AppSettings.getNickname()
        binding.tvMbti.text = AppSettings.getMbti()
        binding.tvStatusMessage.text = AppSettings.getStatusMessage() ?: "상태메시지 없음"
        userRef.get().addOnSuccessListener { snapshot ->
            val profileUrl = snapshot.child("profileUrl").getValue(String::class.java)
            Log.d(TAG, "snapshot profileUrl: ${snapshot.child("profileUrl").getValue(String::class.java)}")

            Glide.with(this)
                .load(profileUrl)
                .placeholder(R.drawable.ic_profile_none) // 로딩 중일 때 표시
                .error(R.drawable.ic_profile_none)       // 로드 실패 시 표시
                .fallback(R.drawable.ic_profile_none)    // URL이 null일 때 표시
                .skipMemoryCache(true) // 메모리 캐시 비활성화
                .diskCacheStrategy(DiskCacheStrategy.NONE) // 디스크 캐시 비활성화
                .into(binding.ivProfile)
        }

        Log.d("SettingsFragment", "프로필 정보 설정 완료")

        binding.ivProfile.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            pickImageLauncher.launch(intent)
        }
    }

    /**
     * 설정 메뉴 리스트를 구성하고 클릭 이벤트를 처리한다.
     */
    private fun setupSettingsMenu() {
        val menuItems = listOf(
            SettingsMenuItem(SettingsMenuId.PROFILE, "프로필 설정", R.drawable.ic_person),
            SettingsMenuItem(SettingsMenuId.DISTANCE, "거리 설정", R.drawable.ic_distance),
            SettingsMenuItem(SettingsMenuId.BLOCK_LIST, "차단 관리", R.drawable.ic_block),
            SettingsMenuItem(SettingsMenuId.ACCOUNT, "계정 관리", R.drawable.ic_account)
        )

        val adapter = SettingsMenuAdapter(menuItems) { item ->
            when (item.id) {
                SettingsMenuId.PROFILE -> findNavController().navigate(R.id.action_settings_to_profileSettings)
                SettingsMenuId.DISTANCE -> findNavController().navigate(R.id.action_settings_to_distanceSettings)
                SettingsMenuId.BLOCK_LIST -> findNavController().navigate(R.id.action_settings_to_blockList)
                SettingsMenuId.ACCOUNT -> findNavController().navigate(R.id.action_settings_to_accountSettings)
            }
        }


        binding.rvSettingsMenu.apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = adapter
        }

        Log.d("SettingsFragment", "설정 메뉴 구성 완료")
    }

    private fun loadProfileHistory() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("users").child(uid).child("profileHistoryUrls")

        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val urls = snapshot.getValue(object : GenericTypeIndicator<List<String>>() {}) ?: emptyList()
                Log.d(TAG, "프로필 히스토리 개수: ${urls.size}")
                profileHistoryAdapter.submitList(urls.reversed())
                showLoading(false)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "불러오기 실패", error.toException())
                showLoading(false)
            }
        })
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            uri?.let { uploadProfileImage(it) }
        }
    }

    private fun uploadProfileImage(imageUri: Uri) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        if (uid.isEmpty()) {
            Toast.makeText(requireContext(), "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
            return
        }

        if (imageUri.toString().isEmpty()) {
            Toast.makeText(requireContext(), "유효하지 않은 이미지입니다.", Toast.LENGTH_SHORT).show()
            return
        }

        showLoading(true) // ✅ 로딩 시작

        CloudinaryManager.uploadImage(requireContext(), imageUri) { imageUrl, publicId ->
            if (imageUrl != null && publicId != null) {
                saveCurrentProfileUrl(uid, imageUrl)
                addToProfileHistory(uid, imageUrl)
                updateProfileUI(imageUrl)
                loadProfileHistory() // ✅ 추가
            } else {
                Toast.makeText(requireContext(), "업로드 실패", Toast.LENGTH_SHORT).show()
                showLoading(false)
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        binding.profileProgressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.ivProfile.isEnabled = !isLoading
    }

    private fun saveCurrentProfileUrl(uid: String, url: String) {
        if (url.isBlank()) {
            Log.w(TAG, "❌ 저장 시도된 profileUrl이 비어 있음 - 저장하지 않음")
            return
        }

        FirebaseDatabase.getInstance().getReference("users")
            .child(uid)
            .child("profileUrl")
            .setValue(url)
    }

    private fun addToProfileHistory(uid: String, newUrl: String?) {
        if (newUrl.isNullOrBlank()) {
            Log.w(TAG, "❌ newUrl이 비어 있음, 저장 생략")
            return
        }

        val ref = FirebaseDatabase.getInstance().getReference("users")
            .child(uid)
            .child("profileHistoryUrls")

        ref.get().addOnSuccessListener { snapshot ->
            val currentList = snapshot.getValue(object : GenericTypeIndicator<List<String>>() {}) ?: emptyList()

            val updatedList = (currentList + newUrl).takeLast(5)
            ref.setValue(updatedList)
                .addOnSuccessListener {
                    Log.d(TAG, "✅ 프로필 히스토리 업데이트 완료 (${updatedList.size}개)")
                }
        }.addOnFailureListener {
            Log.e(TAG, "❌ 프로필 히스토리 가져오기 실패", it)
        }
    }

    private fun updateProfileUI(url: String) {
        Glide.with(this)
            .load(url)
            .error(R.drawable.ic_profile_none)       // 로드 실패 시 표시
            .fallback(R.drawable.ic_profile_none)    // URL이 null일 때 표시
            .skipMemoryCache(true) // 메모리 캐시 비활성화
            .diskCacheStrategy(DiskCacheStrategy.NONE) // 디스크 캐시 비활성화
            .into(binding.ivProfile)

        showLoading(false)
    }

    private fun applyProfileUrl(newUrl: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val userRef = FirebaseDatabase.getInstance().getReference("users").child(uid)

        showLoading(true)

        if (newUrl.isBlank()) {
            Log.w(TAG, "❌ 빈 URL은 적용하지 않음")
            Toast.makeText(requireContext(), "잘못된 프로필 이미지입니다.", Toast.LENGTH_SHORT).show()
            return
        }

        // 현재 profileUrl 가져오기
        userRef.child("profileUrl").get().addOnSuccessListener { snapshot ->
            val currentUrl = snapshot.getValue(String::class.java)

            // ✅ 현재와 다를 때만 히스토리에 추가
            if (!currentUrl.isNullOrEmpty()) {
                addCurrentProfileToHistoryIfNeeded(userRef, currentUrl) {
                    loadProfileHistory()
                }
            }

            // ✅ 새 프로필로 업데이트
            userRef.child("profileUrl").setValue(newUrl)
                .addOnSuccessListener {
                    updateProfileUI(newUrl)
                    showLoading(false)
                    Toast.makeText(requireContext(), "프로필이 변경되었습니다.", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener {
                    Toast.makeText(requireContext(), "변경 실패", Toast.LENGTH_SHORT).show()
                }

        }.addOnFailureListener {
            Toast.makeText(requireContext(), "현재 프로필 조회 실패", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addCurrentProfileToHistoryIfNeeded(
        userRef: DatabaseReference,
        currentUrl: String,
        onComplete: () -> Unit
    ) {
        val currentPublicId = CloudinaryManager.extractPublicId(currentUrl)
        val timestamp = System.currentTimeMillis()
        val historyRef = userRef.child("profileHistory")

        historyRef.get().addOnSuccessListener { historySnapshot ->
            val children = historySnapshot.children.toList()

            if (children.size >= 5) {
                val oldest = children.minByOrNull { it.key?.toLongOrNull() ?: Long.MAX_VALUE }
                val oldestPublicId = oldest?.child("publicId")?.getValue(String::class.java)
                oldest?.ref?.removeValue()
                oldestPublicId?.let { CloudinaryManager.deleteImage(it) }
            }

            historyRef.child(timestamp.toString()).setValue(
                mapOf("url" to currentUrl, "publicId" to currentPublicId)
            ).addOnSuccessListener {
                onComplete()
            }
        }
    }
}