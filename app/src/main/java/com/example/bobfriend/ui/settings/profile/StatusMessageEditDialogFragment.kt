package com.example.bobfriend.ui.settings.profile

import android.app.Dialog
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.bobfriend.utils.FirebaseManager.saveStatusMessageToFirebase
import com.example.bobfriend.utils.AppSettings

class StatusMessageEditDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val editText = EditText(requireContext()).apply {
            hint = "상태 메시지를 입력하세요"
            setText(AppSettings.getStatusMessage())
        }

        return AlertDialog.Builder(requireContext())
            .setTitle("상태메시지 수정")
            .setView(editText)
            .setPositiveButton("저장") { _, _ ->
                val msg = editText.text.toString().trim()

                // Firebase에 저장
                saveStatusMessageToFirebase(msg) { success ->
                    if (success) {
                        Toast.makeText(requireContext(), "상태메시지가 저장되었습니다.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), "상태메시지 저장 실패", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("취소", null)
            .create()
    }
}
