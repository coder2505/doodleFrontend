package com.example.doodlefrontend.repository

import android.content.Context
import android.util.Log
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.EditorStateReducer
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.model.UserRoomEntity
import com.example.doodlefrontend.renderer.DoodleImageCache
import com.example.doodlefrontend.services.WidgetUpdater
import com.example.doodlefrontend.utils.DoodleColorUtils
import com.example.doodlefrontend.views.widget.Widget
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val daoRoom: DAO_Room,
    private val getRoomDetails: GetRoomDetails,
    private val getWidgetTextRepo: GetWidgetTextRepo,
    private val doodleImageCache: DoodleImageCache,
    private val widget: Widget,
    private val fcmTokenRepository: FcmTokenRepository
) {
    fun observeAllRooms(): Flow<List<UserRoomEntity>> = daoRoom.observeAll()

    fun observeActiveRoom(): Flow<UserRoomEntity?> = daoRoom.observeActiveRoom()

    suspend fun getActiveRoom(): UserRoomEntity? = daoRoom.getActiveRoom()

    suspend fun insertInactiveRoom(roomCode: Long, roomName: String) {
        val existing = daoRoom.getRoomByCode(roomCode)
        val room = existing?.copy(
            roomName = roomName.ifBlank { existing.roomName }
        ) ?: UserRoomEntity(
            roomCode = roomCode,
            roomName = roomName,
            backgroundColor = DoodleColorUtils.DEFAULT_COLOR,
            elements = emptyList(),
            isActiveRoom = false
        )
        daoRoom.upsertRoom(room)
    }

    suspend fun switchActiveRoom(roomCode: Long) {
        daoRoom.setActiveRoom(roomCode)
        daoRoom.getRoomByCode(roomCode)?.let { syncWidget(it) }
    }

    suspend fun updateActiveRoomScene(
        backgroundColor: String,
        elements: List<CanvasElement>
    ): Boolean {
        val active = daoRoom.getActiveRoom() ?: return false
        val normalizedBg = EditorStateReducer.normalizeColorToHex(
            backgroundColor,
            fallback = active.backgroundColor
        )
        val textOnlyElements = elements.filter { it.type == ElementType.TEXT && it.text != null }
        daoRoom.updateRoomScene(active.roomCode, normalizedBg, textOnlyElements)
        syncWidget(
            active.copy(
                backgroundColor = normalizedBg,
                elements = textOnlyElements
            )
        )
        return true
    }

    suspend fun updateActiveRoomPayload(
        backgroundColor: String,
        bitmapHash: String?,
        modifiedByUser: String? = null
    ): Boolean {
        val active = daoRoom.getActiveRoom() ?: return false
        val normalizedBg = EditorStateReducer.normalizeColorToHex(
            backgroundColor,
            fallback = active.backgroundColor
        )
        val cleanHash = bitmapHash?.takeIf { it.isNotBlank() }
        val resolvedUser = resolveModifiedByUser(modifiedByUser, active.modifiedByUser)
        daoRoom.updateRoomPayload(active.roomCode, normalizedBg, cleanHash, resolvedUser)
        syncWidget(
            active.copy(
                backgroundColor = normalizedBg,
                bitmapHash = cleanHash,
                modifiedByUser = resolvedUser
            )
        )
        return true
    }

    suspend fun syncRoomFromServer(roomCode: Long? = null): Boolean {
        return try {
            val targetCode = roomCode ?: daoRoom.getActiveRoom()?.roomCode ?: return true
            val response = getWidgetTextRepo.getText(targetCode)
            if (!response.isSuccessful) {
                return false
            }
            val body = response.body() ?: return true
            val resolvedCode = body["roomCode"]?.toLongOrNull() ?: targetCode
            val existing = daoRoom.getRoomByCode(resolvedCode)
            val resolvedName = body["roomName"]?.takeIf { it.isNotBlank() }
                ?: existing?.roomName
                ?: "Room $resolvedCode"
            val normalizedBg = EditorStateReducer.normalizeColorToHex(
                body["backgroundColor"],
                fallback = existing?.backgroundColor ?: DoodleColorUtils.DEFAULT_COLOR
            )
            val incomingHash = body["bitmapHash"]?.takeIf { it.isNotBlank() }
            val resolvedUser = resolveModifiedByUser(body["updatedByUser"], existing?.modifiedByUser)

            if (incomingHash != null &&
                (existing?.bitmapHash != incomingHash || !doodleImageCache.isCached(resolvedName, incomingHash))
            ) {
                val cached = doodleImageCache.ensureCached(resolvedName, incomingHash)
                Log.d("RoomRepository", "syncRoomFromServer room=$resolvedCode hash=$incomingHash cached=$cached")
            }

            if (existing != null) {
                daoRoom.updateRoomPayload(resolvedCode, normalizedBg, incomingHash, resolvedUser)
                syncWidget(
                    existing.copy(
                        backgroundColor = normalizedBg,
                        bitmapHash = incomingHash,
                        modifiedByUser = resolvedUser
                    )
                )
            } else {
                val shouldActivate = daoRoom.getActiveRoom() == null
                val newRoom = UserRoomEntity(
                    roomCode = resolvedCode,
                    roomName = resolvedName,
                    backgroundColor = normalizedBg,
                    bitmapHash = incomingHash,
                    modifiedByUser = resolvedUser,
                    isActiveRoom = shouldActivate
                )
                daoRoom.upsertRoom(newRoom)
                if (shouldActivate) {
                    syncWidget(newRoom)
                }
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("RoomRepository", "Failed to sync room from server", e)
            false
        }
    }

    @JvmOverloads
    fun syncRoomFromFcmBlocking(
        roomCode: Long?,
        backgroundColor: String? = null,
        bitmapHash: String? = null,
        updatedByUser: String? = null
    ) {
        runBlocking(Dispatchers.IO) {
            val cleanHash = bitmapHash?.takeIf { it.isNotBlank() }
            if (roomCode != null && cleanHash != null) {
                val existing = daoRoom.getRoomByCode(roomCode)
                if (existing != null) {
                    val normalizedBg = EditorStateReducer.normalizeColorToHex(
                        backgroundColor,
                        fallback = existing.backgroundColor
                    )
                    val resolvedUser = resolveModifiedByUser(updatedByUser, existing.modifiedByUser)
                    if (existing.bitmapHash != cleanHash ||
                        !doodleImageCache.isCached(existing.roomName, cleanHash)
                    ) {
                        val cached = doodleImageCache.ensureCached(existing.roomName, cleanHash)
                        Log.d("RoomRepository", "FCM sync room=$roomCode hash=$cleanHash cached=$cached")
                    }
                    daoRoom.updateRoomPayload(roomCode, normalizedBg, cleanHash, resolvedUser)
                    syncWidget(
                        existing.copy(
                            backgroundColor = normalizedBg,
                            bitmapHash = cleanHash,
                            modifiedByUser = resolvedUser
                        )
                    )
                    return@runBlocking
                }
            }
            syncRoomFromServer(roomCode)
        }
    }

    suspend fun syncAllWidgetsFromRoom(targetRoomCode: Long? = null) {
        withContext(Dispatchers.IO) {
            try {
                val roomsByCode = daoRoom.getAll().associateBy { it.roomCode }
                val activeRoom = daoRoom.getActiveRoom()
                WidgetUpdater.refreshAll(
                    context = context,
                    widget = widget,
                    roomsByCode = roomsByCode,
                    activeRoom = activeRoom,
                    targetRoomCode = targetRoomCode
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("RoomRepository", "Failed to refresh widgets from Room", e)
            }
        }
    }

    suspend fun syncOnAppOpen() {
        fcmTokenRepository.syncIfNeeded()
        try {
            val response = getRoomDetails.getRoomDetails()
            if (!response.isSuccessful) return

            val rooms = response.body().orEmpty()
            var firstSyncedCode: Long? = null

            for (roomMap in rooms) {
                val code = roomMap["roomCode"]?.toLongOrNull() ?: continue
                if (firstSyncedCode == null) {
                    firstSyncedCode = code
                }
                val existing = daoRoom.getRoomByCode(code)
                val resolvedName = roomMap["roomName"]?.takeIf { it.isNotBlank() }
                    ?: existing?.roomName
                    ?: ""
                val resolvedBg = EditorStateReducer.normalizeColorToHex(
                    roomMap["backgroundColor"],
                    fallback = existing?.backgroundColor ?: DoodleColorUtils.DEFAULT_COLOR
                )
                val resolvedHash = if (roomMap.containsKey("bitmapHash")) {
                    roomMap["bitmapHash"]?.takeIf { it.isNotBlank() }
                } else {
                    existing?.bitmapHash
                }
                val resolvedUser = resolveModifiedByUser(roomMap["updatedByUser"], existing?.modifiedByUser)
                if (resolvedHash != null &&
                    (existing?.bitmapHash != resolvedHash || !doodleImageCache.isCached(resolvedName, resolvedHash))
                ) {
                    val cached = doodleImageCache.ensureCached(resolvedName, resolvedHash)
                    Log.d("RoomRepository", "syncOnAppOpen room=$code hash=$resolvedHash cached=$cached")
                }

                val updatedRows = daoRoom.updateSyncedRoom(
                    roomCode = code,
                    roomName = resolvedName,
                    backgroundColor = resolvedBg,
                    bitmapHash = resolvedHash,
                    modifiedByUser = resolvedUser
                )
                if (updatedRows == 0) {
                    daoRoom.upsertRoom(
                        UserRoomEntity(
                            roomCode = code,
                            roomName = resolvedName,
                            backgroundColor = resolvedBg,
                            bitmapHash = resolvedHash,
                            modifiedByUser = resolvedUser,
                            elements = emptyList(),
                            isActiveRoom = false
                        )
                    )
                }
            }

            if (daoRoom.getActiveRoom() == null && firstSyncedCode != null) {
                daoRoom.setActiveRoom(firstSyncedCode)
            }
            syncAllWidgetsFromRoom()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("RoomRepository", "Failed to sync room details on app open", e)
        }
    }

    private fun resolveModifiedByUser(incoming: String?, existing: String? = null): String {
        return incoming?.takeIf { it.isNotBlank() }
            ?: existing?.takeIf { it.isNotBlank() }
            ?: "user123"
    }

    private suspend fun syncWidget(room: UserRoomEntity) {
        withContext(Dispatchers.IO) {
            try {
                WidgetUpdater.updateForRoom(context, widget, room)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("RoomRepository", "Failed to sync widget", e)
            }
        }
    }
}
