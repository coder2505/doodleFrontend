package com.example.doodlefrontend.repository

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.example.doodlefrontend.model.PastDoodleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PastDoodleDao {

    @Query("SELECT * FROM past_doodles WHERE roomCode = :roomCode ORDER BY payloadId DESC")
    fun observeForRoom(roomCode: Long): Flow<List<PastDoodleEntity>>

    @Query("DELETE FROM past_doodles WHERE roomCode = :roomCode")
    suspend fun clearRoom(roomCode: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(doodles: List<PastDoodleEntity>)

    @Transaction
    suspend fun replaceForRoom(roomCode: Long, doodles: List<PastDoodleEntity>) {
        clearRoom(roomCode)
        insertAll(doodles)
    }
}
