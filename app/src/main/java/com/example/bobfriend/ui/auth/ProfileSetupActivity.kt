package com.example.bobfriend.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.viewpager2.widget.ViewPager2
import com.example.bobfriend.databinding.ActivityProfileSetupBinding
import com.example.bobfriend.ui.main.MainActivity
import com.example.bobfriend.utils.AppSettings
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class ProfileSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileSetupBinding
    private lateinit var pagerAdapter: ProfileSetupPagerAdapter
    private lateinit var viewModel: ProfileSetupViewModel

    private val nicknameFragment = NicknameFragment()
    private val mbtiFragment = MbtiFragment()
    private val statusMessageFragment = StatusMessageFragment()

    private val fragments = listOf(nicknameFragment, mbtiFragment, statusMessageFragment)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[ProfileSetupViewModel::class.java]

        // ViewPager 연결
        pagerAdapter = ProfileSetupPagerAdapter(this, fragments)

        setupViewPager()
        setupNextButton()
        setupPreviousButton()
        setupCompleteButton()
    }

    /**
     * ViewPager2와 프래그먼트 어댑터를 초기화합니다.
     */
    private fun setupViewPager() {
        pagerAdapter = ProfileSetupPagerAdapter(this, fragments)
        binding.viewPager.adapter = pagerAdapter
        binding.viewPager.isUserInputEnabled = false // 스와이프 비활성화 (버튼으로만 이동)

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateNextButtonState(position)
                updateNavigationButtons(position)
            }
        })
    }


    private fun updateNextButtonState(position: Int) {
        when (position) {
            0 -> {
                val nickname = nicknameFragment.getNickname()
                binding.btnNext.isEnabled = nickname.isNotBlank()
                binding.viewPager.isUserInputEnabled = nickname.isNotBlank()
            }
            1 -> {
                val mbti = mbtiFragment.getSelectedMbti()
                binding.btnNext.isEnabled = mbti.isNotBlank()
                binding.viewPager.isUserInputEnabled = mbti.isNotBlank()
            }
            2 -> {
                val statusMessage = statusMessageFragment.getStatusMessage()
                binding.btnComplete.isEnabled = statusMessage.isNotBlank()
                binding.viewPager.isUserInputEnabled = statusMessage.isNotBlank()
            }
        }
    }


    /**
     * 현재 ViewPager 페이지에 따라 하단 버튼들의 표시 상태와 텍스트를 조정한다.
     */
    private fun updateNavigationButtons(position: Int) {
        when (position) {
            0 -> {
                // 닉네임 설정 페이지
                binding.btnPrevious.visibility = View.GONE
                binding.btnComplete.visibility = View.GONE
                binding.btnNext.visibility = View.VISIBLE
            }

            1 -> {
                // MBTI 설정 페이지
                binding.btnPrevious.visibility = View.VISIBLE
                binding.btnNext.visibility = View.VISIBLE
                binding.btnComplete.visibility = View.GONE
            }

            2 -> {
                // 상태메시지 설정 페이지
                binding.btnPrevious.visibility = View.VISIBLE
                binding.btnNext.visibility = View.GONE
                binding.btnComplete.visibility = View.VISIBLE
            }
        }
    }

    private fun setupNextButton() {
        binding.btnNext.setOnClickListener {
            val current = binding.viewPager.currentItem
            if (current < fragments.size - 1) {
                binding.viewPager.setCurrentItem(current + 1, true)
            }
        }
    }

    private fun setupPreviousButton() {
        val current = binding.viewPager.currentItem
        if (0 <= current - 1) {
            binding.viewPager.setCurrentItem(current - 1, true)
        }
    }

    private fun setupCompleteButton() {
        binding.btnComplete.setOnClickListener {
            saveProfileAndFinish()
        }
    }

    private fun saveProfileAndFinish() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        // 유효성 검사
        if (viewModel.isAllFieldsValid()) {
            Toast.makeText(this, "모든 정보를 입력해주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        val nickname = viewModel.nickname.value ?: ""
        val mbti = viewModel.mbti.value ?: ""
        val statusMessage = viewModel.statusMessage.value ?: ""


        val userRef = FirebaseDatabase.getInstance().getReference("users").child(uid)
        userRef.updateChildren(
            mapOf(
                "nickname" to nickname,
                "mbti" to mbti,
                "statusMessage" to statusMessage
            )
        ).addOnSuccessListener {
            AppSettings.setNickname(nickname)
            AppSettings.setMbti(mbti)
            AppSettings.setStatusMessage(statusMessage)
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }.addOnFailureListener {
            Toast.makeText(this, "저장 실패", Toast.LENGTH_SHORT).show()
        }
    }

    fun setCompleteEnabled(isValid: Boolean) {
        binding.btnComplete.isEnabled = isValid
        binding.btnComplete.alpha = if (isValid) 1f else 0.4f
    }

    /**
     * 다음 버튼 활성화/비활성화 설정
     */
    fun setNextEnabled(enabled: Boolean) {
        binding.btnNext.isEnabled = enabled
        binding.btnNext.alpha = if (enabled) 1f else 0.4f
    }

    override fun onDestroy() {
        super.onDestroy()
        viewModel.clearAll()
    }
}
