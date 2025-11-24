package com.example.bobfriend.ui.chat

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bobfriend.data.repository.ChatListRepository
import com.example.bobfriend.databinding.FragmentChatListBinding
import com.example.bobfriend.ui.chatList.ChatListAdapter
import com.example.bobfriend.ui.chatList.ChatListViewModel
import com.example.bobfriend.utils.AppSettings
import com.example.bobfriend.utils.LocationManager

class ChatListFragment : Fragment() {

    private var _binding: FragmentChatListBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: ChatListViewModel
    private lateinit var adapter: ChatListAdapter

    private val locationManager by lazy { LocationManager(requireActivity()) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val repository = ChatListRepository(requireContext())
        viewModel = ViewModelProvider(this, ChatListViewModelFactory(repository))
            .get(ChatListViewModel::class.java)

        adapter = ChatListAdapter(0.0, 0.0) { room ->
            // 채팅방 진입 시도
            ChatActivity.start(requireContext(), room.roomId, room.otherUserId, room.otherNickname)
        }

        binding.recyclerChatList.adapter = adapter
        binding.recyclerChatList.layoutManager = LinearLayoutManager(requireContext())

        viewModel.chatRooms.observe(viewLifecycleOwner) { rooms ->
            adapter.setRooms(rooms)
        }

        // 내 위치 기반으로 로드
        val maxDistance = AppSettings.getMaxDistance()
        locationManager.getCurrentLocation(
            onSuccess = { loc ->
                adapter.updateMyLocation(loc.latitude, loc.longitude)
                viewModel.loadNearbyChatRooms(loc.latitude, loc.longitude, maxDistance)
            },
            onFailure = {
                // 실패 시 전체 조회
                viewModel.loadChatRooms()
            }
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
