package com.example.bobfriend.ui.map

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.request.transition.Transition
import com.bumptech.glide.request.target.CustomTarget
import com.example.bobfriend.R
import com.example.bobfriend.data.model.UserClusterItem
import com.example.bobfriend.data.model.UserItem
import com.example.bobfriend.data.repository.UserRepository
import com.example.bobfriend.databinding.FragmentMainMapBinding
import com.example.bobfriend.ui.chat.ChatActivity
import com.example.bobfriend.utils.AppSettings
import com.example.bobfriend.utils.BlockManager
import com.example.bobfriend.utils.DistanceUtils.calculateDistance
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.maps.android.clustering.ClusterManager

class MainMapFragment: Fragment(), OnMapReadyCallback {
    private val TAG = "MainMapFragment"
    private var _binding: FragmentMainMapBinding? = null
    private val binding get() = _binding!!

    private lateinit var map: GoogleMap
    private lateinit var clusterManager: ClusterManager<UserClusterItem>
    private var isMapInitialized = false
    private var isAutoTracking = true

    private var lastReloadCenter: LatLng? = null
    private val reloadThreshold = AppSettings.getMaxDistance() / 3.0 // km

    private var myMarker: Marker? = null
    private val userMarkerMap = mutableMapOf<String, Marker>()
    private var myLocationMarker: Marker? = null

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(requireContext())
    }

    private val userRepository = UserRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMainMapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val mapFragment = childFragmentManager.findFragmentById(R.id.main_map) as? SupportMapFragment
        mapFragment?.getMapAsync(this)
        Log.d(TAG, "mapFragment: $mapFragment")

        isAutoTracking = true

        binding.btnMyLocation.setOnClickListener {
            isAutoTracking = true // 사용자 의도 → 내 위치 보기
            tryLoadMyLocation()   // 위치 재요청
        }
    }

    /**
     * 지도가 준비되었을 때 호출됨
     */
    override fun onMapReady(googleMap: GoogleMap) {
        Log.i(TAG, "onMapReady init isMapInitialized : $isMapInitialized")
        if (isMapInitialized) return
        map = googleMap
        isMapInitialized = true

        clusterManager = ClusterManager(requireContext(), map)
        map.setOnMarkerClickListener(clusterManager)
        clusterManager.setOnClusterClickListener { cluster ->
            val users = cluster.items.map { it.user }
            showUserListDialog(requireContext(), users) // 사용자 리스트 팝업
            true
        }

        map.setOnMarkerClickListener { marker ->
            val user = marker.tag as? UserItem
            if (user != null) {
                showUserProfileDialog(requireContext(), user) // 프로필 팝업
            }
            true
        }

        // 👇 지도 이동 끝났을 때 콜백
        map.setOnCameraIdleListener {
            val center = map.cameraPosition.target
            Log.d(TAG, "지도 중심 이동됨: ${center.latitude}, ${center.longitude}")
            reloadUsers(center)
            clusterManager.onCameraIdle()
        }

        map.setOnCameraMoveStartedListener { reason ->
            if (reason == GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE) {
                isAutoTracking = false // 손으로 지도 움직였으면 자동 추적 OFF
            }
        }

        tryLoadMyLocation()
    }

    /**
     * 위치 권한 확인 후 내 위치 요청 및 주변 유저 불러오기
     */
    private fun tryLoadMyLocation() {
        Log.d(TAG, "📌 tryLoadMyLocation() 호출됨") // 가장 앞에 넣기
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "위치 권한이 없습니다. MainActivity에서 권한을 먼저 요청해야 합니다.")
            return
        }

        if (!::map.isInitialized) {
            Log.w(TAG, "🛑 map이 초기화되지 않았습니다.")
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            Log.d(TAG, "내 위치 가져오기: $location")
            if (location != null) {
                userRepository.saveUserLocation(location)
                updateMyLocationMarker(location)
                Log.i(TAG, "tryLoadMyLocation() fusedLocationClient Success | isAutoTracking : $isAutoTracking")

                if (isAutoTracking) {
                    val myLatLng = LatLng(location.latitude, location.longitude)
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(myLatLng, 14f))
                }

                reloadUsers(LatLng(location.latitude, location.longitude))
            } else {
                Log.e(TAG, "위치를 가져올 수 없습니다")
                // ❗ fallback: getCurrentLocation 재시도
                fusedLocationClient.getCurrentLocation(PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { freshLocation ->
                        if (freshLocation != null) {
                            val latLng = LatLng(freshLocation.latitude, freshLocation.longitude)
                            map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 14f))
                            updateMyLocationMarker(freshLocation)
                            reloadUsers(latLng)
                        } else {
                            // 마지막 fallback: 서울
                            val fallback = LatLng(37.5665, 126.9780)
                            map.moveCamera(CameraUpdateFactory.newLatLngZoom(fallback, 10f))
                        }
                    }
            }
        }.addOnFailureListener {
            Log.e(TAG, "위치 요청 실패", it)
        }
    }

    private fun updateMyLocationMarker(location: Location) {
        val latLng = LatLng(location.latitude, location.longitude)
        if (myMarker == null) {
            myMarker = map.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .title("나의 위치")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
            )
        } else {
            myMarker?.position = latLng
        }
    }

    private fun showMyLocationMarker(latLng: LatLng) {
        myLocationMarker?.remove()
        myLocationMarker = map.addMarker(
            MarkerOptions().position(latLng).title("나의 위치")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ROSE))
        )
    }

    private fun loadNearbyUsers(myLocation: Location, onResult: (List<UserItem>) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val maxDistanceKm = AppSettings.getMaxDistance()

        Log.i(TAG, "loadNearbyUsers maxDistanceKm: $maxDistanceKm")

        val ref = FirebaseDatabase.getInstance().getReference("users")
        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val userList = mutableListOf<UserItem>()

                for (child in snapshot.children) {
                    try {
                        val user = child.getValue(UserItem::class.java)
                        if (user != null) {
                            if (user.id != uid && !BlockManager.isBlockedLocally(user.id)) {
                                val distance = calculateDistance(
                                    myLocation.latitude,
                                    myLocation.longitude,
                                    user.latitude,
                                    user.longitude
                                )
                                if (distance <= maxDistanceKm) {
                                    userList.add(user)
                                }
                            }
                        } else {
                            Log.w(TAG, "UserItem 파싱 실패: ${child.key}")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "UserItem 파싱 중 예외 발생: ${child.key}", e)
                    }
                }

                Log.d(TAG, "불러온 사용자 수: ${userList.size}")
                onResult(userList)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "사용자 불러오기 실패", error.toException())
                onResult(emptyList())
            }
        })
    }

    private fun showUsersOnMap(map: GoogleMap, users: List<UserItem>, zoom: Float) {
        clusterManager.clearItems()
        val clusterItems = mutableListOf<UserClusterItem>()
        val currentUserIds = users.map { it.id }.toSet()

        // 🔥 안 보이는 유저는 제거
        val iterator = userMarkerMap.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key !in currentUserIds) {
                entry.value.remove()
                iterator.remove()
            }
        }

        // 🔁 새 유저거나 위치 바뀐 유저는 추가/업데이트
        for (user in users) {
            val pos = LatLng(user.latitude, user.longitude)
            val marker = userMarkerMap[user.id]

            if (marker == null) {
                if (user.canChat) {
                    // 👤 상태방인 경우 Glide 이미지 마커 적용
                    loadProfileIcon(requireContext(), user.profileUrl) { icon ->
                        val newMarker = map.addMarker(
                            MarkerOptions()
                                .position(pos)
                                .title(user.nickname)
                                .icon(icon)
                        )
                        newMarker?.tag = user
                        if (newMarker != null) userMarkerMap[user.id] = newMarker
                    }
                } else {
                    // ❌ 상태방이 아니면 기본 마커
                    val newMarker = map.addMarker(
                        MarkerOptions()
                            .position(pos)
                            .title(user.nickname)
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
                    )
                    newMarker?.tag = user
                    if (newMarker != null) userMarkerMap[user.id] = newMarker
                }
            } else if (marker.position != pos) {
                marker.position = pos
            }
        }

        clusterManager.addItems(clusterItems)
        clusterManager.cluster()
    }

    private fun showUserProfileDialog(context: Context, user: UserItem) {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_user_profile, null)
        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .create()

        val ivProfile = dialogView.findViewById<ImageView>(R.id.ivProfile)
        val tvNickname = dialogView.findViewById<TextView>(R.id.tvNickname)
        val tvStatus = dialogView.findViewById<TextView>(R.id.tvStatusMessage)
        val btnChat = dialogView.findViewById<Button>(R.id.btnChat)

        Glide.with(context)
            .load(user.profileUrl)
            .placeholder(R.drawable.ic_profile_none)
            .into(ivProfile)

        tvNickname.text = user.nickname
        tvStatus.text = user.statusMessage.ifEmpty { "상태메시지가 없습니다." }

        btnChat.setOnClickListener {
            dialog.dismiss()
            openChatRoom(context, user)
        }

        dialog.show()
    }

    private fun openChatRoom(context: Context, otherUser: UserItem) {
        val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        // 채팅방 ID 생성 방식: 두 UID를 정렬해서 항상 동일하게
        val roomId = listOf(currentUid, otherUser.id).sorted().joinToString("_")

        val intent = Intent(context, ChatActivity::class.java).apply {
            putExtra("roomId", roomId)
            putExtra("otherUserId", otherUser.id)
            putExtra("otherNickname", otherUser.nickname)
            putExtra("otherProfileUrl", otherUser.profileUrl)
        }

        context.startActivity(intent)
    }

    private fun reloadUsers(center: LatLng) {
        lastReloadCenter?.let {
            val dist = calculateDistance(it.latitude, it.longitude, center.latitude, center.longitude)
            if (dist < reloadThreshold) return
        }

        lastReloadCenter = center

        val location = Location("").apply {
            latitude = center.latitude
            longitude = center.longitude
        }

        val zoom = map.cameraPosition.zoom
        loadNearbyUsers(location) { users ->
            showUsersOnMap(map, users, zoom)
        }
    }

    private fun loadProfileIcon(context: Context, url: String, onResult: (BitmapDescriptor) -> Unit) {
        Glide.with(context)
            .asBitmap()
            .load(url)
            .circleCrop()
            .override(48, 48)
            .into(object : CustomTarget<Bitmap>() {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    onResult(BitmapDescriptorFactory.fromBitmap(resource))
                }

                override fun onLoadCleared(placeholder: Drawable?) {}
            })
    }

    private fun showUserListDialog(context: Context, users: List<UserItem>) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_user_list, null,false)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerUserList)
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = object : RecyclerView.Adapter<UserListViewHolder>() {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserListViewHolder {
                val itemView = LayoutInflater.from(context).inflate(R.layout.item_user_list, parent, false)
                return UserListViewHolder(itemView)
            }

            override fun getItemCount(): Int = users.size

            override fun onBindViewHolder(holder: UserListViewHolder, position: Int) {
                val user = users[position]
                holder.bind(user)
                holder.itemView.setOnClickListener {
                    showUserProfileDialog(context, user)
                }
            }
        }

        val dialog = BottomSheetDialog(context)
        dialog.setContentView(view)
        dialog.show()
    }

    class UserListViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val ivProfile = view.findViewById<ImageView>(R.id.ivProfile)
        private val tvNickname = view.findViewById<TextView>(R.id.tvNickname)

        fun bind(user: UserItem) {
            tvNickname.text = user.nickname
            Glide.with(itemView.context)
                .load(user.profileUrl)
                .placeholder(R.drawable.ic_profile_none)
                .circleCrop()
                .into(ivProfile)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}