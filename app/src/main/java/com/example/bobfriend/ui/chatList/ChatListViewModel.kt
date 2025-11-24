package com.example.bobfriend.ui.chatList

import android.util.Log
import androidx.lifecycle.*
import com.example.bobfriend.data.local.chatList.ChatRoomEntity
import com.example.bobfriend.data.repository.ChatListRepository
import com.example.bobfriend.utils.DistanceUtils
import kotlinx.coroutines.launch

class ChatListViewModel(private val repository: ChatListRepository) : ViewModel() {

    private val _chatRooms = MutableLiveData<List<ChatRoomEntity>>()
    val chatRooms: LiveData<List<ChatRoomEntity>> = _chatRooms

    fun loadChatRooms() {
        viewModelScope.launch {
            val rooms = repository.getAllRooms()
            Log.d("ChatListViewModel", "로딩된 채팅방 수: ${rooms.size}")
            _chatRooms.postValue(rooms)
        }
    }


    fun loadChatRoomsSortedByDistance(myLat: Double, myLng: Double) {
        viewModelScope.launch {
            val original = repository.getAllRooms()

            val sorted = original.sortedBy { room ->
                DistanceUtils.calculateDistance(myLat, myLng, room.otherLat, room.otherLng)
            }

            _chatRooms.value = sorted
        }
    }

    fun loadNearbyChatRooms(myLat: Double, myLng: Double, maxDistanceKm: Int) {
        viewModelScope.launch {
            val allRooms = repository.getAllRooms()

            val nearbyRooms = allRooms
                .filter {
                    val distance = DistanceUtils.calculateDistance(myLat, myLng, it.otherLat, it.otherLng)
                    distance <= maxDistanceKm
                }
                .sortedBy {
                    DistanceUtils.calculateDistance(myLat, myLng, it.otherLat, it.otherLng)
                }

            _chatRooms.value = nearbyRooms
        }
    }
}