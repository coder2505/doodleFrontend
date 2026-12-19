package com.example.doodlefrontend.model

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(tableName = "past_doodles", indices = [Index("roomCode")])
data class PastDoodleEntity(
    @PrimaryKey val payloadId: Long,
    val roomCode: Long,
    val backgroundColor: String,
    val bitmapHash: String,
    val updatedByUser: String,
    val createdAt: Long?
)
