package com.example.bobfriend.ui.settings.distance

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.*
import android.widget.AdapterView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.bobfriend.R
import com.example.bobfriend.databinding.FragmentDistanceSettingsBinding
import com.example.bobfriend.utils.AppSettings

class DistanceSettingsFragment : Fragment() {

    private lateinit var binding: FragmentDistanceSettingsBinding
    private val prefs by lazy {
        requireContext().getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentDistanceSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 🔙 툴바 설정
        binding.toolbarSettings.setNavigationIcon(R.drawable.ic_arrow_back)
        binding.toolbarSettings.setNavigationOnClickListener {
            findNavController().navigateUp() // 이전 프래그먼트로 이동 (SettingsFragment)
        }

        Log.d("DistanceSettings", "거리 설정 화면 표시됨")

        val distanceOptions = resources.getStringArray(R.array.distance_options)
        val currentDistance = AppSettings.getMaxDistance().takeIf { it > 0 } ?: 1

        // distanceOptions 중 몇 km인지 확인
        val selectedIndex = distanceOptions.indexOfFirst { option ->
            if (option == "전체") currentDistance == Int.MAX_VALUE
            else {
                val numeric = option.filter { it.isDigit() }.toIntOrNull()
                numeric == currentDistance
            }
        }.takeIf { it >= 0 } ?: 0

        binding.spinnerDistance.setSelection(selectedIndex)

        binding.spinnerDistance.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val selectedDistance = when (val selectedText = distanceOptions[position]) {
                    "전체" -> Int.MAX_VALUE
                    else -> selectedText.filter { it.isDigit() }.toIntOrNull() ?: 1
                }
                AppSettings.setMaxDistance(selectedDistance)
                Log.d("DistanceSettings", "거리 설정 저장됨: $selectedDistance")
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }
}
