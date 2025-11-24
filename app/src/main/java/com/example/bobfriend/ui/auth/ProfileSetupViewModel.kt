package com.example.bobfriend.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class ProfileSetupViewModel : ViewModel() {

    private val _nickname = MutableLiveData<String>()
    val nickname: LiveData<String> = _nickname

    private val _mbti = MutableLiveData<String>()
    val mbti: LiveData<String> = _mbti

    private val _statusMessage = MutableLiveData<String>()
    val statusMessage: LiveData<String> = _statusMessage

    fun setNickname(value: String) {
        _nickname.value = value
    }

    fun setMbti(value: String) {
        _mbti.value = value
    }

    fun setStatusMessage(value: String) {
        _statusMessage.value = value
    }

    fun isAllFieldsValid(): Boolean {
        return !nickname.value.isNullOrBlank()
                && !mbti.value.isNullOrBlank()
                && statusMessage.value != null
    }

    // ViewModel 내부
    fun clearAll() {
        _nickname.value = ""
        _mbti.value = ""
        _statusMessage.value = ""
    }
}