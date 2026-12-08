package com.example.doodlefrontend.model

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "user_rooms")
data class UserRoomEntity(
    @PrimaryKey val roomCode: Long,
    val roomName: String,
    @ColumnInfo(defaultValue = "#FFFFFF") val backgroundColor: String = "#FFFFFF",
    val bitmapHash: String? = null,
    @ColumnInfo(defaultValue = "user123") val modifiedByUser: String = "user123",
    val elements: List<CanvasElement> = emptyList(),
    val isActiveRoom: Boolean
)
