package com.example.bobfriend.data.model

/**
 * 설정 메뉴 항목을 표현하는 데이터 클래스
 *
 * @param title 메뉴에 표시될 텍스트
 * @param iconResId 메뉴 앞에 표시될 아이콘 리소스 ID
 */
data class SettingsMenuItem(
    val id: SettingsMenuId,
    val title: String,
    val iconResId: Int
)

enum class SettingsMenuId {
    PROFILE, DISTANCE, BLOCK_LIST, ACCOUNT
}