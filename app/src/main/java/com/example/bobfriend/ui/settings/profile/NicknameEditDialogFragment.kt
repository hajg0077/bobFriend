package com.example.bobfriend.ui.settings.profile

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.bobfriend.utils.FirebaseManager.saveNicknameToFirebase
import com.example.bobfriend.databinding.DialogEditNicknameBinding
import com.example.bobfriend.utils.AppSettings

class NicknameEditDialogFragment() : DialogFragment() {

    private var _binding: DialogEditNicknameBinding? = null
    private val binding get() = _binding!!

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogEditNicknameBinding.inflate(LayoutInflater.from(context))

        // 초기 닉네임 설정
        binding.editNickname.setText(AppSettings.getNickname())

        val dialog = AlertDialog.Builder(requireContext())
            .setView(binding.root)
            .create()

        // 버튼 이벤트 처리
        binding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        binding.btnSave.setOnClickListener {
            val newNickname = binding.editNickname.text.toString().trim()
            if (newNickname.isNotEmpty()) {
                saveNicknameToFirebase(newNickname) { success ->
                    if (success) {
                        Toast.makeText(requireContext(), "닉네임이 저장되었어요!", Toast.LENGTH_SHORT).show()
                        dismiss() // 다이얼로그 닫기
                    } else {
                        Toast.makeText(requireContext(), "닉네임 저장 실패 😢", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                binding.editNickname.error = "닉네임을 입력해주세요"
            }
        }

        return dialog
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}