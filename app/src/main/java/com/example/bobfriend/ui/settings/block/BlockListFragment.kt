package com.example.bobfriend.ui.settings.block

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.*
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bobfriend.R
import com.example.bobfriend.data.model.BlockedUserItem
import com.example.bobfriend.databinding.FragmentBlockListBinding
import com.example.bobfriend.utils.AppSettings
import com.google.firebase.Firebase
import com.google.firebase.database.database

class BlockListFragment : Fragment() {

    private lateinit var binding: FragmentBlockListBinding
    private val blockedUsers = mutableListOf<BlockedUserItem>()
    private lateinit var adapter: BlockedUserAdapter
    private val myUserId = AppSettings.getProfileUrl() ?: ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentBlockListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // 🔙 툴바 설정
        binding.toolbarSettings.setNavigationIcon(R.drawable.ic_arrow_back)
        binding.toolbarSettings.setNavigationOnClickListener {
            findNavController().navigateUp() // 이전 프래그먼트로 이동 (SettingsFragment)
        }

        adapter = BlockedUserAdapter(blockedUsers) { user ->
            unblockUser(user)
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        loadBlockedUsers()
    }

    private fun loadBlockedUsers() {
        val db = Firebase.database.reference
        val blockRef = db.child("blocks").child(myUserId)

        blockRef.get().addOnSuccessListener { snapshot ->
            blockedUsers.clear()

            val userIds = snapshot.children.mapNotNull { it.key }
            if (userIds.isEmpty()) {
                adapter.notifyDataSetChanged()
                return@addOnSuccessListener
            }

            var loadedCount = 0
            Log.d("BlockList", "차단된 유저 수: ${userIds.size}")
            userIds.forEach { userId ->
                db.child("users").child(userId).child("nickname")
                    .get()
                    .addOnSuccessListener { nickSnap ->
                        val nickname = nickSnap.getValue(String::class.java) ?: "알 수 없음"
                        Log.d("BlockList", "닉네임 로드 완료: $nickname")
                        blockedUsers.add(BlockedUserItem(userId, nickname))
                    }
                    .addOnFailureListener {
                        blockedUsers.add(BlockedUserItem(userId, "알 수 없음"))
                    }
                    .addOnCompleteListener {
                        loadedCount++
                        if (loadedCount == userIds.size) {
                            adapter.notifyDataSetChanged()
                        }
                    }
            }
        }
    }


    private fun unblockUser(user: BlockedUserItem) {
        if (myUserId != null) {
            Firebase.database.getReference("blocks").child(myUserId).child(user.userId)
                .removeValue()
                .addOnSuccessListener {
                    Toast.makeText(requireContext(), "차단 해제됨", Toast.LENGTH_SHORT).show()
                    blockedUsers.remove(user)
                    adapter.notifyDataSetChanged()
                }
        }
    }
}
