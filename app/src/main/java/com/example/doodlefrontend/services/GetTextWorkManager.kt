package com.example.doodlefrontend.services

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.doodlefrontend.repository.RoomRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class GetTextWorkManager @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val roomRepository: RoomRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val synced = roomRepository.syncRoomFromServer()
        if (!synced) {
            roomRepository.syncAllWidgetsFromRoom()
            return Result.retry()
        }
        return Result.success()
    }
}
