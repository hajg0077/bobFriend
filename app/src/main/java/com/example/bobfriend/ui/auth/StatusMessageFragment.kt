package com.example.bobfriend.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.bobfriend.databinding.FragmentStatusMessageBinding

class StatusMessageFragment() : Fragment() {

    private var _binding: FragmentStatusMessageBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ProfileSetupViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatusMessageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // ViewModel 값으로 복원
        binding.etStatusMessage.setText(viewModel.statusMessage.value)

        binding.etStatusMessage.addTextChangedListener { text ->
            viewModel.setStatusMessage(text.toString())
            (activity as? ProfileSetupActivity)?.setCompleteEnabled(text.toString().isNotBlank())
        }
    }

    fun getStatusMessage(): String {
        return viewModel.statusMessage.value ?: ""
    }
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
