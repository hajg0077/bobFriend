package com.example.bobfriend.ui.settings.profileHistory

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.*
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.target.Target
import com.example.bobfriend.R
import com.example.bobfriend.databinding.ItemProfileHistoryBinding

class ProfileHistoryAdapter(
    private val onClick: (String) -> Unit
) : ListAdapter<String, ProfileHistoryAdapter.ProfileViewHolder>(DiffCallback) {

    object DiffCallback : DiffUtil.ItemCallback<String>() {
        override fun areItemsTheSame(oldItem: String, newItem: String) = oldItem == newItem
        override fun areContentsTheSame(oldItem: String, newItem: String) = oldItem == newItem
    }

    inner class ProfileViewHolder(private val binding: ItemProfileHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(url: String) {
            // 로딩 시작 시 ProgressBar 보이기
            binding.progressHistoryImage.visibility = View.VISIBLE

            Glide.with(binding.root)
                .load(url)
                .placeholder(R.drawable.ic_profile_none)
                .error(R.drawable.ic_profile_none)
                .listener(object : com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable> {
                    override fun onLoadFailed(
                        e: GlideException?,
                        model: Any?,
                        target: Target<Drawable>,
                        isFirstResource: Boolean
                    ): Boolean {
                        binding.progressHistoryImage.visibility = View.GONE
                        return false // 기본 에러 처리도 계속 진행
                    }

                    override fun onResourceReady(
                        resource: Drawable,
                        model: Any,
                        target: Target<Drawable>?,
                        dataSource: DataSource,
                        isFirstResource: Boolean
                    ): Boolean {
                        binding.progressHistoryImage.visibility = View.GONE
                        return false
                    }
                })
                .into(binding.ivHistoryImage)

            // 클릭 이벤트 연결
            binding.ivHistoryImage.setOnClickListener {
                onClick(url)
            }
        }

    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProfileViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ItemProfileHistoryBinding.inflate(inflater, parent, false)
        return ProfileViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProfileViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
}
