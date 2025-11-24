package com.example.bobfriend.data.model

data class UserItem(
    val id: String,
    val nickname: String,
    val profileUrl: String = "",
    val latitude: Double,
    val longitude: Double,
    val statusMessage: String = "",
    val mbti: String = "",
    val lastUpdated: Long = System.currentTimeMillis(),
    val profileHistoryUrls: List<String> = emptyList(),
    val canChat: Boolean = true
) {
    constructor() : this("", "", "", 0.0, 0.0, "", "", System.currentTimeMillis(), emptyList(), false)
}