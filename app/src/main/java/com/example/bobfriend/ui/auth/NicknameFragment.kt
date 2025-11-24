package com.example.bobfriend.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.bobfriend.databinding.FragmentNickNameBinding

class NicknameFragment : Fragment() {

    private var _binding: FragmentNickNameBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileSetupViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNickNameBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // ViewModel에서 값 가져와 초기 설정
        binding.etNickname.setText(viewModel.nickname.value)

        // 닉네임 입력 감지하여 버튼 활성화
        binding.etNickname.addTextChangedListener { text ->
            val isNotEmpty = !text.isNullOrBlank()
            viewModel.setNickname(text.toString())
            (activity as? ProfileSetupActivity)?.setNextEnabled(isNotEmpty)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    fun getNickname(): String {
        return viewModel.nickname.value ?: ""
    }
}
