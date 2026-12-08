package com.example.doodlefrontend.services

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.example.doodlefrontend.configurations.RoomConverters
import com.example.doodlefrontend.model.UserRoomEntity
import com.example.doodlefrontend.views.widget.Widget

object WidgetUpdater {

    suspend fun widgetInit(
        context: Context,
        widget: Widget,
        room: UserRoomEntity,
        glanceId: GlanceId
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[Widget.ROOM_ID] = room.roomCode
            writeScene(prefs, room)
        }
        widget.update(context, glanceId)
    }

    suspend fun updateForRoom(
        context: Context,
        widget: Widget,
        room: UserRoomEntity
    ) {
        val manager = GlanceAppWidgetManager(context)
        for (glanceId in manager.getGlanceIds(widget.javaClass)) {
            val appPrefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
            val boundRoom = appPrefs[Widget.ROOM_ID]
            if (boundRoom == room.roomCode || (room.isActiveRoom && boundRoom == null)) {
                updateAppWidgetState(context, glanceId) { prefs -> writeScene(prefs, room) }
                widget.update(context, glanceId)
            }
        }
    }

    suspend fun refreshAll(
        context: Context,
        widget: Widget,
        roomsByCode: Map<Long, UserRoomEntity>,
        activeRoom: UserRoomEntity?,
        targetRoomCode: Long? = null
    ) {
        val manager = GlanceAppWidgetManager(context)
        for (glanceId in manager.getGlanceIds(widget.javaClass)) {
            val appPrefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
            val boundRoom = appPrefs[Widget.ROOM_ID]
            if (targetRoomCode != null &&
                boundRoom != targetRoomCode &&
                !(boundRoom == null && activeRoom?.roomCode == targetRoomCode)
            ) {
                continue
            }
            val room = if (boundRoom != null) roomsByCode[boundRoom] else activeRoom
            updateAppWidgetState(context, glanceId) { prefs ->
                if (room != null) {
                    writeScene(prefs, room)
                } else {
                    prefs[Widget.KEY_RENDER_VERSION] = nextRenderVersion(prefs)
                }
            }
            widget.update(context, glanceId)
        }
    }

    private fun writeScene(prefs: MutablePreferences, room: UserRoomEntity) {
        prefs[Widget.KEY_ROOM_NAME] = room.roomName
        prefs[Widget.KEY_BACKGROUND_COLOR] = room.backgroundColor
        if (!room.bitmapHash.isNullOrBlank()) {
            prefs[Widget.KEY_BITMAP_HASH] = room.bitmapHash
        } else {
            prefs.remove(Widget.KEY_BITMAP_HASH)
        }
        prefs[Widget.KEY_MODIFIED_BY_USER] = room.modifiedByUser.ifBlank { "user123" }
        prefs[Widget.KEY_ELEMENTS_JSON] = RoomConverters.fromElements(room.elements)
        prefs[Widget.KEY_RENDER_VERSION] = nextRenderVersion(prefs)
    }

    private fun nextRenderVersion(prefs: Preferences): Long =
        maxOf(System.currentTimeMillis(), (prefs[Widget.KEY_RENDER_VERSION] ?: 0L) + 1L)
}
