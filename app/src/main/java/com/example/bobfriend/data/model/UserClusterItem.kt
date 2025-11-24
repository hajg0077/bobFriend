package com.example.bobfriend.data.model

import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.clustering.ClusterItem

data class UserClusterItem(
    val user: UserItem
) : ClusterItem {
    override fun getPosition(): LatLng = LatLng(user.latitude, user.longitude)
    override fun getTitle(): String = user.nickname
    override fun getSnippet(): String = user.statusMessage
}