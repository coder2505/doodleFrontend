package com.example.doodlefrontend.repository

import android.util.Log
import com.example.doodlefrontend.configurations.RetrofitInstance
import com.example.doodlefrontend.model.PastDoodleEntity
import com.example.doodlefrontend.renderer.DoodleImageCache
import com.example.doodlefrontend.utils.DoodleColorUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PastDoodleRepository @Inject constructor(
    private val retrofitInstance: RetrofitInstance,
    private val pastDoodleDao: PastDoodleDao,
    private val doodleImageCache: DoodleImageCache
) {
    // Fetch and store run as one step, so an older response can't overwrite a newer one.
    private val syncMutex = Mutex()

    fun observePastDoodles(roomCode: Long): Flow<List<PastDoodleEntity>> =
        pastDoodleDao.observeForRoom(roomCode)

    /** Replaces the local list with the server's. Returns false if the server couldn't be read. */
    suspend fun sync(roomCode: Long, roomName: String): Boolean {
        return try {
            val doodles = syncMutex.withLock {
                val response = retrofitInstance.getInstance().getPastDoodles(roomCode)
                if (!response.isSuccessful) {
                    Log.w(TAG, "Past doodles sync failed room=$roomCode code=${response.code()}")
                    return false
                }
                response.body().orEmpty().mapNotNull { doodle ->
                    val hash = doodle.bitmapHash?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    PastDoodleEntity(
                        payloadId = doodle.payloadId,
                        roomCode = roomCode,
                        backgroundColor = doodle.backgroundColor ?: DoodleColorUtils.DEFAULT_COLOR,
                        bitmapHash = hash,
                        updatedByUser = doodle.updatedByUser.orEmpty(),
                        createdAt = doodle.createdAt
                    )
                }.also { pastDoodleDao.replaceForRoom(roomCode, it) }
            }
            // Download the images now so the history screen also works offline.
            coroutineScope {
                doodles.map { async { doodleImageCache.ensureCached(roomName, it.bitmapHash) } }.awaitAll()
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync past doodles", e)
            false
        }
    }

    private companion object {
        const val TAG = "PastDoodleRepository"
    }
}
