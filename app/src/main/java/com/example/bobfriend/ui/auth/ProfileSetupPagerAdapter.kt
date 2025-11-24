package com.example.bobfriend.ui.auth

import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter

/**
 * 프로필 설정을 위한 ViewPager2 어댑터
 * - 닉네임 → MBTI → 상태메시지 입력 순서로 3개의 프래그먼트를 구성
 */
class ProfileSetupPagerAdapter(
    activity: AppCompatActivity,
    private val fragments: List<Fragment>
    ) : FragmentStateAdapter(activity) {
    override fun getItemCount(): Int = fragments.size

    override fun createFragment(position: Int): Fragment = fragments[position]
}