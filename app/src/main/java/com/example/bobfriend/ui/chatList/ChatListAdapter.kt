package com.example.bobfriend.ui.chatList


import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.bobfriend.data.local.chatList.ChatRoomEntity
import com.example.bobfriend.databinding.ItemChatRoomBinding
import com.example.bobfriend.utils.DistanceUtils
import java.text.SimpleDateFormat
import java.util.*

class ChatListAdapter(
    private var myLat: Double,
    private var myLng: Double,
    private val onClick: (ChatRoomEntity) -> Unit
) : RecyclerView.Adapter<ChatListAdapter.ChatRoomViewHolder>() {

    private val rooms = mutableListOf<ChatRoomEntity>()

    fun setRooms(list: List<ChatRoomEntity>) {
        rooms.clear()
        rooms.addAll(list)
        notifyDataSetChanged()
    }

    fun updateMyLocation(lat: Double, lng: Double) {
        myLat = lat
        myLng = lng
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatRoomViewHolder {
        val binding = ItemChatRoomBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ChatRoomViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChatRoomViewHolder, position: Int) {
        holder.bind(rooms[position])
    }

    override fun getItemCount(): Int = rooms.size

    inner class ChatRoomViewHolder(private val binding: ItemChatRoomBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(room: ChatRoomEntity) {
            binding.tvNickname.text = room.otherNickname
            binding.tvLastMessage.text = room.lastMessage

            // 시간 포맷팅
            val formattedTime = SimpleDateFormat("a h:mm", Locale.getDefault())
                .format(Date(room.lastTimestamp))
            binding.tvLastTime.text = formattedTime

            // 거리 계산
            val distance = DistanceUtils.calculateDistance(myLat, myLng, room.otherLat, room.otherLng)
            binding.tvDistance.text = "📍 %.2f km".format(distance)

            // 클릭 시 채팅방 열기
            binding.root.setOnClickListener {
                onClick(room)
            }
        }
    }
}