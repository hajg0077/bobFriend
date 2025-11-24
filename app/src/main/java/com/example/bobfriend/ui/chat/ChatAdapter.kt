package com.example.bobfriend.ui.chat

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.bobfriend.R
import com.example.bobfriend.data.local.chat.ChatEntity
import com.example.bobfriend.data.local.chat.MessageStatus
import com.example.bobfriend.databinding.ItemMessageDateBinding
import com.example.bobfriend.databinding.ItemMessageMeBinding
import com.example.bobfriend.databinding.ItemMessageOtherBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class ChatItem {
    data class Message(val chat: ChatEntity) : ChatItem()
    data class DateHeader(val date: String) : ChatItem()
}

class ChatAdapter(
        private val myUserId: String
    ) : ListAdapter<ChatItem, RecyclerView.ViewHolder>(ChatItemDiffCallback()) {

    var onRetry: ((ChatEntity) -> Unit)? = null
    var onResend: ((ChatEntity) -> Unit)? = null

    private val items = mutableListOf<ChatItem>()
    private val dateFormat = SimpleDateFormat("M/d", Locale.getDefault())

    // 구분선도 존재해서 Chat으로 이름 변경
    fun addChat(chat: ChatEntity) {
        val newList = currentList.toMutableList()

        // 마지막 메시지의 날짜 가져오기
        val lastMessageItem = newList.lastOrNull { it is ChatItem.Message } as? ChatItem.Message
        val lastDate = lastMessageItem?.chat?.timestamp?.let {
            dateFormat.format(Date(it))
        }
        val currentDate = dateFormat.format(Date(chat.timestamp))

        // 날짜가 바뀌었으면 구분선 추가
        if (lastDate != currentDate) {
            newList.add(ChatItem.DateHeader(currentDate))
        }

        // 메시지 추가
        newList.add(ChatItem.Message(chat))

        // DiffUtil로 변경점 자동 감지됨
        submitList(newList)
    }


    // 구분선도 존재해서
    fun setChat(list: List<ChatItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }


    override fun getItemViewType(position: Int): Int {
        return when (val item = getItem(position)) {
            is ChatItem.DateHeader -> VIEW_TYPE_DATE
            is ChatItem.Message ->
                if (item.chat.senderId == myUserId) VIEW_TYPE_ME else VIEW_TYPE_OTHER
        }
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_ME -> {
                val binding = ItemMessageMeBinding.inflate(inflater, parent, false)
                MeViewHolder(binding)
            }
            VIEW_TYPE_OTHER -> {
                val binding = ItemMessageOtherBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                OtherViewHolder(binding)
            }
            VIEW_TYPE_DATE -> {
                val binding = ItemMessageDateBinding.inflate(LayoutInflater.from(parent.context), parent, false)
                DateViewHolder(binding)
            }
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is ChatItem.Message -> {
                when (holder) {
                    is MeViewHolder -> {
                        holder.bind(item.chat)
                        holder.itemView.findViewById<TextView>(R.id.tvStatus)?.let { statusView ->
                            if (item.chat.status == MessageStatus.FAILED) {
                                statusView.setOnClickListener {
                                    onRetry?.invoke(item.chat)
                                }
                            } else {
                                statusView.setOnClickListener(null)
                            }
                        }
                    }
                    is OtherViewHolder -> holder.bind(item.chat)
                }
            }
            is ChatItem.DateHeader -> (holder as DateViewHolder).bind(item.date)
        }

        // 애니메이션 (선택)
        holder.itemView.alpha = 0f
        holder.itemView.translationY = 20f
        holder.itemView.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(200)
            .start()
    }

    fun retryMessage(old: ChatEntity) {
        val index = items.indexOfFirst {
            it is ChatItem.Message && it.chat == old
        }

        if (index != -1) {
            val retried = old.copy(
                timestamp = System.currentTimeMillis(),
                status = MessageStatus.SENDING
            )
            items[index] = ChatItem.Message(retried)
            notifyItemChanged(index)
            onResend?.invoke(retried)
        }
    }

    inner class MeViewHolder(private val binding: ItemMessageMeBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(chat: ChatEntity) {
            binding.tvMessage.text = if (chat.isDeleted) {
                "삭제된 메시지입니다."
            } else {
                chat.message
            }


            // 텍스트 색상
            val textColor = if (chat.isDeleted) {
                R.color.chat_deleted_text
            } else {
                if (chat.senderId == myUserId) R.color.white else R.color.black
            }
            binding.tvMessage.setTextColor(ContextCompat.getColor(binding.root.context, textColor))

            // 텍스트 스타일
            binding.tvMessage.setTypeface(null,
                if (chat.isDeleted) Typeface.ITALIC else Typeface.NORMAL
            )

            // 배경 색상
            val bubbleColor = when {
                chat.isDeleted -> R.color.chat_deleted_background
                chat.senderId == myUserId -> R.color.chat_bubble_mine
                else -> R.color.chat_bubble_theirs
            }
            binding.tvMessage.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(binding.root.context, bubbleColor))

            binding.tvStatus.text = when (chat.status) {
                MessageStatus.SENDING -> "🕓"
                MessageStatus.SENT -> "✅"
                MessageStatus.FAILED -> "🔄"
            }

            binding.tvStatus.setOnClickListener {
                if (chat.status == MessageStatus.FAILED) {
                    onRetry?.invoke(chat)  // ✅ 외부에 재전송 요청만 전달
                }
            }
        }
    }

    inner class OtherViewHolder(private val binding: ItemMessageOtherBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(chat: ChatEntity) {
            binding.tvMessage.text = chat.message
        }
    }

    inner class DateViewHolder(private val binding: ItemMessageDateBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(date: String) {
            binding.tvDate.text = date
        }
    }

    companion object {
        private const val VIEW_TYPE_ME = 0
        private const val VIEW_TYPE_OTHER = 1
        private const val VIEW_TYPE_DATE = 2
    }
}