package com.example.bobfriend.ui.settings.profile

import android.app.Dialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.bobfriend.utils.FirebaseManager.saveMbtiToFirebase
import com.example.bobfriend.utils.AppSettings

class MbtiSelectDialogFragment : DialogFragment() {

    private val mbtiList = listOf("ISTJ", "ISFJ", "INFJ", "INTJ", "ISTP", "ISFP", "INFP", "INTP",
        "ESTP", "ESFP", "ENFP", "ENTP", "ESTJ", "ESFJ", "ENFJ", "ENTJ")

    private var selectedMbti: String? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("MBTI 선택")

        builder.setSingleChoiceItems(mbtiList.toTypedArray(), -1) { _, which ->
            selectedMbti = mbtiList[which]
        }

        builder.setPositiveButton("저장") { _, _ ->
            selectedMbti?.let { mbti ->
                AppSettings.setMbti(mbti)

                // Firebase에 저장
                saveMbtiToFirebase(mbti) { success ->
                    if (success) {
                        Toast.makeText(requireContext(), "MBTI가 저장되었습니다.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), "MBTI 저장 실패", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        builder.setNegativeButton("취소", null)

        return builder.create()
    }
}
