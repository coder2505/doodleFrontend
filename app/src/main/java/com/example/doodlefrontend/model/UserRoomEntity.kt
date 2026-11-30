package com.example.doodlefrontend.model

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "user_rooms")
data class UserRoomEntity(

    @PrimaryKey val roomCode: Long,
    val roomName : String,
    val text: String,
    val color : String,
    val font : DoodleFont,
    @ColumnInfo(defaultValue = "M") val size : String,
    val isActiveRoom : Boolean

)
