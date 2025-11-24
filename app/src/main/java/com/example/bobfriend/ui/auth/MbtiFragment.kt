package com.example.bobfriend.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.bobfriend.databinding.FragmentMbtiBinding
import com.example.bobfriend.utils.AppSettings

class MbtiFragment : Fragment() {

    private var _binding: FragmentMbtiBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileSetupViewModel by activityViewModels()

    private val mbtiButtons: List<Button> = listOf(
        binding.btnISFJ, binding.btnISFP,
        binding.btnISTJ, binding.btnISTP,
        binding.btnINFJ, binding.btnINFP,
        binding.btnINTJ, binding.btnINTP,
        binding.btnESFJ, binding.btnESFP,
        binding.btnESTJ, binding.btnESTP,
        binding.btnENFJ, binding.btnENFP,
        binding.btnENTJ, binding.btnENTP,
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMbtiBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // ViewModel 값이 있으면 자동 선택되게
        val selected = viewModel.mbti.value
        if (!selected.isNullOrEmpty()) {
            updateButtonStyles(selected)
            (activity as? ProfileSetupActivity)?.setNextEnabled(true)
        }

        setupMbtiButtons()
    }

    private fun setupMbtiButtons() {
        mbtiButtons.forEach { button ->
            button.setOnClickListener {
                val selected = button.text.toString()
                updateSelectedMbti(selected)
            }
        }

        // LiveData 관찰하여 버튼 상태 반영
        viewModel.mbti.observe(viewLifecycleOwner) { selected ->
            updateButtonStyles(selected)
            // 부모 Activity에 버튼 활성/비활성 요청
            (activity as? ProfileSetupActivity)?.setNextEnabled(selected.isNotBlank())
        }
    }

    private fun updateSelectedMbti(selected: String) {
        viewModel.setMbti(selected)
    }

    private fun updateButtonStyles(selected: String) {
        mbtiButtons.forEach { button ->
            button.isSelected = (button.text.toString() == selected)
        }
    }

    fun getSelectedMbti(): String {
        return viewModel.mbti.value ?: ""
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
