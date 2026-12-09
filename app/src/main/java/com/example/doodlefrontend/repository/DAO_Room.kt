package com.example.doodlefrontend.repository

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.UserRoomEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DAO_Room {

    @Query("SELECT * FROM user_rooms")
    suspend fun getAll(): List<UserRoomEntity>

    @Query("SELECT * FROM user_rooms")
    fun observeAll(): Flow<List<UserRoomEntity>>

    @Query("SELECT * FROM user_rooms WHERE isActiveRoom = 1 LIMIT 1")
    suspend fun getActiveRoom(): UserRoomEntity?

    @Query("SELECT * FROM user_rooms WHERE isActiveRoom = 1 LIMIT 1")
    fun observeActiveRoom(): Flow<UserRoomEntity?>

    @Query("SELECT * FROM user_rooms WHERE roomCode = :roomCode LIMIT 1")
    suspend fun getRoomByCode(roomCode: Long): UserRoomEntity?

    @Insert
    suspend fun addRoom(vararg userRoomEntity: UserRoomEntity)

    @Upsert
    suspend fun upsertRoom(room: UserRoomEntity)

    @Query("UPDATE user_rooms SET isActiveRoom = 0 WHERE isActiveRoom = 1")
    suspend fun clearActiveRoom()

    @Query("UPDATE user_rooms SET isActiveRoom = 1 WHERE roomCode = :roomCode")
    suspend fun markRoomActive(roomCode: Long): Int

    @Transaction
    suspend fun setActiveRoom(roomCode: Long) {
        clearActiveRoom()
        markRoomActive(roomCode)
    }

    @Query(
        "UPDATE user_rooms SET backgroundColor = :backgroundColor, elements = :elements " +
            "WHERE roomCode = :roomCode"
    )
    suspend fun updateRoomScene(
        roomCode: Long,
        backgroundColor: String,
        elements: List<CanvasElement>
    ): Int

    @Query(
        "UPDATE user_rooms SET backgroundColor = :backgroundColor, bitmapHash = :bitmapHash, " +
            "modifiedByUser = :modifiedByUser WHERE roomCode = :roomCode"
    )
    suspend fun updateRoomPayload(
        roomCode: Long,
        backgroundColor: String,
        bitmapHash: String?,
        modifiedByUser: String
    ): Int

    @Query(
        "UPDATE user_rooms SET roomName = :roomName, backgroundColor = :backgroundColor, " +
            "bitmapHash = :bitmapHash, modifiedByUser = :modifiedByUser WHERE roomCode = :roomCode"
    )
    suspend fun updateSyncedRoom(
        roomCode: Long,
        roomName: String,
        backgroundColor: String,
        bitmapHash: String?,
        modifiedByUser: String
    ): Int

    @Query("UPDATE user_rooms SET roomName = :roomName WHERE roomCode = :roomCode")
    suspend fun updateRoomName(roomCode: Long, roomName: String): Int
}
