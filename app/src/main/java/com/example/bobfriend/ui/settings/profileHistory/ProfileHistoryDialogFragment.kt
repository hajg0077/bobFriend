package com.example.bobfriend.ui.settings.profileHistory

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import androidx.fragment.app.DialogFragment
import com.bumptech.glide.Glide
import com.example.bobfriend.R

class ProfileHistoryDialogFragment : DialogFragment() {

    companion object {
        private const val ARG_IMAGE_URL = "imageUrl"

        fun newInstance(imageUrl: String): ProfileHistoryDialogFragment {
            val fragment = ProfileHistoryDialogFragment()
            val bundle = Bundle()
            bundle.putString(ARG_IMAGE_URL, imageUrl)
            fragment.arguments = bundle
            return fragment
        }
    }

    private var imageUrl: String? = null
    private var onApplyClick: ((String) -> Unit)? = null

    fun setOnApplyClickListener(listener: (String) -> Unit): ProfileHistoryDialogFragment {
        onApplyClick = listener
        return this
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        imageUrl = arguments?.getString(ARG_IMAGE_URL)
        setStyle(STYLE_NO_TITLE, android.R.style.Theme_Material_Light_Dialog_Alert)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.dialog_profile_preview, container, false)

        val imageView = view.findViewById<ImageView>(R.id.ivPreview)
        val btnApply = view.findViewById<Button>(R.id.btnApply)
        val btnCancel = view.findViewById<Button>(R.id.btnCancel)

        // ✅ Glide 로딩에 placeholder / error 이미지 추가
        Glide.with(requireContext())
            .load(imageUrl)
            .placeholder(R.drawable.ic_profile_none)
            .error(R.drawable.ic_profile_none)
            .fallback(R.drawable.ic_profile_none)
            .into(imageView)

        btnApply.setOnClickListener {
            imageUrl?.let { onApplyClick?.invoke(it) }
            dismiss()
        }

        btnCancel.setOnClickListener {
            dismiss()
        }

        return view
    }
}
