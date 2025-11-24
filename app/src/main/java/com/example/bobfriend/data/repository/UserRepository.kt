package com.example.bobfriend.data.repository

import android.location.Location
import android.util.Log
import com.example.bobfriend.data.model.UserItem
import com.example.bobfriend.utils.AppSettings
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class UserRepository {


    /**
     * 현재 로그인한 사용자의 위치 및 프로필 정보를 Firebase에 저장한다.
     * @param location 현재 위치 정보 (위도, 경도)
     */
    fun saveUserLocation(location: Location) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val ref = FirebaseDatabase.getInstance().getReference("users").child(uid)

        val updates = mapOf(
            "latitude" to location.latitude,
            "longitude" to location.longitude
        )
        ref.updateChildren(updates)
    }
}