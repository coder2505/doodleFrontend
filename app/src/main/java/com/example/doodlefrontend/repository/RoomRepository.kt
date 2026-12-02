package com.example.doodlefrontend.repository

import android.content.Context
import android.util.Log
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.UserRoomEntity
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
    private val widget: Widget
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
            text = "",
            color = DoodleColorUtils.DEFAULT_COLOR,
            font = DoodleFont.DEFAULT,
            size = DoodleColorUtils.DEFAULT_SIZE,
            isActiveRoom = false
        )
        daoRoom.upsertRoom(room)
    }

    suspend fun switchActiveRoom(roomCode: Long) {
        daoRoom.setActiveRoom(roomCode)
        daoRoom.getRoomByCode(roomCode)?.let { syncWidget(it) }
    }

    suspend fun updateActiveRoomContent(
        text: String,
        color: String,
        font: DoodleFont,
        size: String
    ) {
        val active = daoRoom.getActiveRoom() ?: return
        daoRoom.updateRoomContent(active.roomCode, text, color, font, size)
        syncWidget(active.copy(text = text, color = color, font = font, size = size))
    }

    suspend fun applyFcmUpdate(
        roomCode: Long?,
        text: String,
        rawColor: String?,
        rawFont: String?,
        rawSize: String?
    ) {
        val targetRoom = roomCode?.let { daoRoom.getRoomByCode(it) } ?: daoRoom.getActiveRoom()
        val resolvedFont = DoodleFont.fromKeyOrNull(rawFont)
            ?: targetRoom?.font
            ?: DoodleFont.DEFAULT
        val resolvedSize = rawSize?.takeIf { it.isNotBlank() }
            ?: targetRoom?.size
            ?: DoodleColorUtils.DEFAULT_SIZE
        val resolvedColor = DoodleColorUtils.normalizeColorHex(
            rawColor = rawColor,
            fallback = targetRoom?.color ?: DoodleColorUtils.DEFAULT_FCM_COLOR
        )

        if (targetRoom != null) {
            daoRoom.updateRoomContent(
                roomCode = targetRoom.roomCode,
                text = text,
                color = resolvedColor,
                font = resolvedFont,
                size = resolvedSize
            )
            syncWidget(
                targetRoom.copy(
                    text = text,
                    color = resolvedColor,
                    font = resolvedFont,
                    size = resolvedSize
                )
            )
        } else if (roomCode != null) {
            val shouldActivate = daoRoom.getActiveRoom() == null
            val newRoom = UserRoomEntity(
                roomCode = roomCode,
                roomName = "Room $roomCode",
                text = text,
                color = resolvedColor,
                font = resolvedFont,
                size = resolvedSize,
                isActiveRoom = shouldActivate
            )
            daoRoom.upsertRoom(newRoom)
            if (shouldActivate) {
                syncWidget(newRoom)
            }
        }
    }

    fun applyFcmUpdateBlocking(
        roomCode: Long?,
        text: String,
        rawColor: String?,
        rawFont: String?,
        rawSize: String?
    ) {
        runBlocking(Dispatchers.IO) {
            applyFcmUpdate(roomCode, text, rawColor, rawFont, rawSize)
        }
    }

    suspend fun syncOnAppOpen() {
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
                val resolvedText = roomMap["text"] ?: existing?.text ?: ""
                val resolvedColor = roomMap["color"]?.takeIf { it.isNotBlank() }
                    ?: existing?.color
                    ?: DoodleColorUtils.DEFAULT_COLOR
                val resolvedFont = DoodleFont.fromKeyOrNull(roomMap["font"])
                    ?: existing?.font
                    ?: DoodleFont.DEFAULT
                val resolvedSize = roomMap["size"]?.takeIf { it.isNotBlank() }
                    ?: existing?.size
                    ?: DoodleColorUtils.DEFAULT_SIZE

                daoRoom.upsertRoom(
                    UserRoomEntity(
                        roomCode = code,
                        roomName = resolvedName,
                        text = resolvedText,
                        color = resolvedColor,
                        font = resolvedFont,
                        size = resolvedSize,
                        isActiveRoom = existing?.isActiveRoom ?: false
                    )
                )
            }

            if (daoRoom.getActiveRoom() == null && firstSyncedCode != null) {
                daoRoom.setActiveRoom(firstSyncedCode)
            }
            daoRoom.getAll().forEach { syncWidget(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("RoomRepository", "Failed to sync room details on app open", e)
        }
    }

    suspend fun syncActiveRoomTextFromServer(): Boolean {
        return try {
            val active = daoRoom.getActiveRoom() ?: return true
            val response = getWidgetTextRepo.getText(active.roomCode)
            if (!response.isSuccessful) {
                return false
            }
            val fetchedText = response.body() ?: return true
            if (fetchedText != active.text) {
                daoRoom.updateRoomText(active.roomCode, fetchedText)
                syncWidget(active.copy(text = fetchedText))
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("RoomRepository", "Failed to sync active room text", e)
            false
        }
    }

    private suspend fun syncWidget(room: UserRoomEntity) {
        withContext(Dispatchers.IO) {
            try {
                WidgetUpdater.update(
                    context = context,
                    widget = widget,
                    payload = room.text,
                    color = room.color,
                    font = room.font.name,
                    size = room.size,
                    roomCode = room.roomCode
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("RoomRepository", "Failed to sync widget", e)
            }
        }
    }
}
