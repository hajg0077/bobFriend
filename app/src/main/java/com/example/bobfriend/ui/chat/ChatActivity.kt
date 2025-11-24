package com.example.bobfriend.ui.chat

import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.bobfriend.R
import com.example.bobfriend.data.local.chat.ChatEntity
import com.example.bobfriend.data.local.chat.MessageStatus
import com.example.bobfriend.data.model.UserItem
import com.example.bobfriend.utils.FirebaseManager
import com.example.bobfriend.databinding.ActivityChatBinding
import com.example.bobfriend.data.repository.ChatRepository
import com.example.bobfriend.ui.chat.profile.ProfileHistoryAdapter
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.database
import de.hdodenhof.circleimageview.CircleImageView

class ChatActivity : AppCompatActivity() {
    private val TAG = "ChatActivity"

    private lateinit var binding: ActivityChatBinding
    private lateinit var viewModel: ChatViewModel
    private lateinit var adapter: ChatAdapter

    private lateinit var myUserId: String
    private lateinit var roomId: String
    private lateinit var otherUserId: String
    private lateinit var otherNickname: String
    private lateinit var otherProfileUrl: String

    private val passedRoomId: String? by lazy { intent.getStringExtra("roomId") }
    private val passedOtherUserId: String? by lazy { intent.getStringExtra("otherUserId") }
    private val passedOtherNickname: String? by lazy { intent.getStringExtra("otherNickname") }
    private val passedOtherProfileUrl: String? by lazy { intent.getStringExtra("otherProfileUrl") }

    companion object {
        fun start(context: Context, roomId: String, otherUserId: String, otherNickname: String) {
            val intent = Intent(context, ChatActivity::class.java).apply {
                putExtra("roomId", roomId)
                putExtra("otherUserId", otherUserId)
                putExtra("otherNickname", otherNickname)
            }
            context.startActivity(intent)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putString("roomId", roomId)
        outState.putString("otherUserId", otherUserId)
        outState.putString("otherNickname", otherNickname)
        outState.putString("otherProfileUrl", otherProfileUrl)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 로그인한 내 ID
        myUserId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        if (savedInstanceState != null) {
            // 🔁 기존 상태 복원
            roomId = savedInstanceState.getString("roomId") ?: ""
            otherUserId = savedInstanceState.getString("otherUserId") ?: ""
            otherNickname = savedInstanceState.getString("otherNickname") ?: "알 수 없음"
            otherProfileUrl = savedInstanceState.getString("otherProfileUrl") ?: ""
        } else if (passedRoomId != null && passedOtherUserId != null) {
            // 🆕 새로 채팅 시작
            roomId = passedRoomId!!
            otherUserId = passedOtherUserId!!
            otherNickname = passedOtherNickname ?: "알 수 없음"
            otherProfileUrl = passedOtherProfileUrl ?: ""
        } else {
            // ❌ 전달/복원 모두 실패 시 채팅 리스트로 이동
            val intent = Intent(this, ChatListFragment::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }

        // 메시지 수신 및 표시
        viewModel.chatItems.observe(this) { items ->
            adapter.submitList(items)
            binding.rvChat.scrollToPosition(items.size - 1)
        }

        // 메시지 로드
        viewModel.loadInitialMessages(roomId)

        initToolbar()
        initViewModel()
        initRecyclerView()
        initInputHandling()
        initMessageObservers()
        initSendButton()
        initScrollButton()
        initProfileClick()
    }

    private fun initToolbar() {
        binding.toolbar.title = otherNickname
    }

    private fun initViewModel() {
        viewModel = ViewModelProvider(this, ChatViewModelFactory(ChatRepository(this)))
            .get(ChatViewModel::class.java)
    }

    private fun initRecyclerView() {
        adapter = ChatAdapter(myUserId)
        adapter.onRetry = { adapter.retryMessage(it) }
        adapter.onResend = { viewModel.sendMessage(it) }

        binding.rvChat.adapter = adapter
        binding.rvChat.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }

        binding.rvChat.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val layoutManager = recyclerView.layoutManager as LinearLayoutManager
                if (layoutManager.findFirstVisibleItemPosition() == 0) {
                    viewModel.loadMoreMessages(roomId)
                }
            }
        })
    }

    private fun initMessageObservers() {
        viewModel.chatItems.observe(this) { items ->
            adapter.setChat(items)
            val layoutManager = binding.rvChat.layoutManager as LinearLayoutManager
            val isAtBottom = layoutManager.findLastVisibleItemPosition() >= items.size - 2

            if (isAtBottom) {
                binding.rvChat.scrollToPosition(items.size - 1)
                binding.btnScrollDown.visibility = View.GONE
            } else {
                binding.btnScrollDown.visibility = View.VISIBLE
            }
        }
    }

    private fun initSendButton() {
        binding.btnSend.isEnabled = false
        binding.etMessage.addTextChangedListener { s ->
            val hasText = !s.isNullOrBlank()
            binding.btnSend.isEnabled = hasText
            binding.btnSend.alpha = if (hasText) 1f else 0.4f
        }

        binding.btnSend.setOnClickListener {
            sendMessageFromInput()
        }
    }

    private fun initScrollButton() {
        binding.btnScrollDown.setOnClickListener {
            binding.rvChat.scrollToPosition(adapter.itemCount - 1)
        }

        binding.rvChat.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val layoutManager = recyclerView.layoutManager as LinearLayoutManager
                val last = layoutManager.findLastVisibleItemPosition()
                val total = adapter.itemCount
                if (last >= total - 2) {
                    binding.btnScrollDown.visibility = View.GONE
                }
            }
        })
    }

    /**
     * 입력된 메시지를 ChatEntity로 변환하고 전송 요청
     */
    private fun sendMessageFromInput() {
        val content = binding.etMessage.text.toString().trim()
        if (content.isNotEmpty()) {
            val msg = ChatEntity(
                roomId = roomId,
                senderId = myUserId,
                message = content,
                timestamp = System.currentTimeMillis(),
                status = MessageStatus.SENDING
            )
            viewModel.sendMessage(msg)
            adapter.addChat(msg)
            binding.rvChat.scrollToPosition(adapter.itemCount - 1)
            binding.etMessage.text.clear()
        }
    }

    /**
     * 툴바 메뉴 옵션 처리
     */
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_chat, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_delete_all -> {
                AlertDialog.Builder(this)
                    .setTitle("대화 내용 삭제")
                    .setMessage("이 방의 메시지를 모두 삭제할까요?")
                    .setPositiveButton("삭제") { _, _ ->
                        viewModel.deleteAllMessages(roomId)
                    }
                    .setNegativeButton("취소", null)
                    .show()
                true
            }
            R.id.action_exit -> {
                AlertDialog.Builder(this)
                    .setTitle("채팅방 나가기")
                    .setMessage("채팅방을 나가면 모든 메시지와 목록이 삭제됩니다.")
                    .setPositiveButton("나가기") { _, _ ->
                        viewModel.leaveChatRoom(roomId)
                        finish()
                    }
                    .setNegativeButton("취소", null)
                    .show()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showExitConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("대화방 나가기")
            .setMessage("이 대화방을 나가시겠습니까?")
            .setPositiveButton("확인") { _, _ ->
                deleteChatRoom(roomId)
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun deleteChatRoom(roomId: String) {
        Firebase.database.getReference("chats").child(roomId)
            .removeValue()
            .addOnSuccessListener {
                Toast.makeText(this, "채팅방을 나갔습니다.", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "삭제 실패: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    /**
     * 프로필 팝업 메뉴 표시
     */
    private fun showProfileMenu(anchor: View, userItem: UserItem, roomId: String) {
        val popupView = layoutInflater.inflate(R.layout.popup_user_menu, null)
        val popupWindow = PopupWindow(popupView, WRAP_CONTENT, WRAP_CONTENT, true)
        popupWindow.elevation = 12f
        popupWindow.setBackgroundDrawable(ColorDrawable())

        popupView.findViewById<LinearLayout>(R.id.btnViewProfile).setOnClickListener {
            popupWindow.dismiss()

            FirebaseManager.fetchProfileHistoryToFirebase(userItem.id) { urls ->
                val userWithHistory = userItem.copy(profileHistoryUrls = urls)
                showProfileDetailDialog(userWithHistory)
            }
        }

        popupView.findViewById<LinearLayout>(R.id.btnBlock).setOnClickListener {
            FirebaseManager.blockUser(myUserId, userItem.id) { success ->
                if (success) {
                    Toast.makeText(this, "${userItem.nickname}님을 차단했습니다.", Toast.LENGTH_SHORT).show()
                    // ✅ 메시지 및 채팅방 삭제
                    viewModel.leaveChatRoom(roomId)

                    popupWindow.dismiss()
                    finish() // 현재 채팅방 종료
                } else {
                    Toast.makeText(this, "차단 실패", Toast.LENGTH_SHORT).show()
                }
            }
        }

        popupWindow.showAsDropDown(anchor, -30, 10)
    }

    /**
     * 프로필 상세 팝업 표시
     */
    private fun showProfileDetailDialog(userItem: UserItem) {
        val view = layoutInflater.inflate(R.layout.dialog_profile_detail, null)
        val ivMain = view.findViewById<CircleImageView>(R.id.ivMainProfile)
        val tvNickname = view.findViewById<TextView>(R.id.tvProfileNickname)
        val rvHistory = view.findViewById<RecyclerView>(R.id.rvProfileHistory)

        Glide.with(this)
            .load(userItem.profileUrl)
            .placeholder(R.drawable.ic_profile_none)
            .error(R.drawable.ic_profile_none)       // 로드 실패 시 표시
            .fallback(R.drawable.ic_profile_none)    // URL이 null일 때 표시
            .into(ivMain)

        tvNickname.text = userItem.nickname

        rvHistory.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvHistory.adapter = ProfileHistoryAdapter(userItem.profileHistoryUrls) { imageUrl ->
            showZoomImageDialog(imageUrl)  // ✅ 클릭 시 확대 다이얼로그 호출
        }

        AlertDialog.Builder(this)
            .setView(view)
            .setNegativeButton("닫기", null)
            .show()

        ivMain.setOnClickListener {
            showZoomImageDialog(userItem.profileUrl)
        }
    }


    /**
     * 전체화면 이미지 확대 다이얼로그
     */
    private fun showZoomImageDialog(imageUrl: String) {
        val view = layoutInflater.inflate(R.layout.dialog_image_zoom, null)
        val ivZoom = view.findViewById<ImageView>(R.id.ivZoom)

        Glide.with(this)
            .load(imageUrl)
            .into(ivZoom)

        val dialog = AlertDialog.Builder(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
            .setView(view)
            .create()

        view.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun initInputHandling() {
        binding.btnSend.isEnabled = false

        binding.etMessage.addTextChangedListener { s ->
            val hasText = !s.isNullOrBlank()
            binding.btnSend.isEnabled = hasText
            binding.btnSend.alpha = if (hasText) 1f else 0.4f
        }

        binding.etMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessageFromInput()
                true
            } else false
        }

        binding.etMessage.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_ENTER) {
                if (event.isShiftPressed) {
                    binding.etMessage.append("\n") // 줄바꿈
                } else {
                    sendMessageFromInput()
                }
                true
            } else false
        }
    }

    /**
     * 상대방 프로필 클릭 이벤트 연결
     */
    private fun initProfileClick() {
        Glide.with(this)
            .load(otherProfileUrl)
            .error(R.drawable.ic_profile_none)       // 로드 실패 시 표시
            .fallback(R.drawable.ic_profile_none)    // URL이 null일 때 표시
            .into(binding.ivProfile)

        binding.ivProfile.setOnClickListener {
            val user = UserItem(
                id = otherUserId,
                nickname = otherNickname,
                profileUrl = otherProfileUrl,
                latitude = 0.0,
                longitude = 0.0,
                statusMessage = "",
                lastUpdated = System.currentTimeMillis(),
                profileHistoryUrls = listOf(otherProfileUrl)
            )
            showProfileMenu(it, user, roomId)
        }
    }
}