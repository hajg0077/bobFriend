package com.example.bobfriend.ui.chat.profile

import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.bobfriend.R
import de.hdodenhof.circleimageview.CircleImageView

class ProfileHistoryAdapter(
    private val imageUrls: List<String>,
    private val onClick: (String) -> Unit  // ✅ 클릭 시 URL 전달
) : RecyclerView.Adapter<ProfileHistoryAdapter.HistoryViewHolder>() {

    inner class HistoryViewHolder(val imageView: ImageView) : RecyclerView.ViewHolder(imageView)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val iv = ImageView(parent.context).apply {
            var layoutParams = ViewGroup.MarginLayoutParams(100, 100).apply {
                marginEnd = 16
            }
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        return HistoryViewHolder(iv)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val url = imageUrls[position]
        Glide.with(holder.imageView.context)
            .load(url)
            .into(holder.imageView)

        holder.imageView.setOnClickListener {
            onClick(url)  // ✅ 클릭 시 콜백
        }
    }

    override fun getItemCount(): Int = imageUrls.size
}