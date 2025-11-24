package com.example.bobfriend.ui.settings.block

import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.example.bobfriend.R
import com.example.bobfriend.data.model.BlockedUserItem

class BlockedUserAdapter(
    private val items: List<BlockedUserItem>,
    private val onUnblock: (BlockedUserItem) -> Unit
) : RecyclerView.Adapter<BlockedUserAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val tvNickname = view.findViewById<TextView>(R.id.tvNickname)
        private val btnUnblock = view.findViewById<Button>(R.id.btnUnblock)

        fun bind(user: BlockedUserItem) {
            tvNickname.text = user.nickname
            btnUnblock.setOnClickListener {
                onUnblock(user)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_blocked_user, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = items.size
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }
}
