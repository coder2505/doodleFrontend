package com.example.doodlefrontend.views.widget

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.example.doodlefrontend.model.UserRoomEntity
import com.example.doodlefrontend.renderer.DoodleImageCache
import com.example.doodlefrontend.renderer.DoodleSceneRenderer
import com.example.doodlefrontend.repository.DAO_Room
import com.example.doodlefrontend.utils.DoodleColorUtils
import dagger.hilt.EntryPoint
import dagger.hilt.EntryPoints
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class Widget @Inject constructor() : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun daoRoom(): DAO_Room
        fun doodleSceneRenderer(): DoodleSceneRenderer
        fun doodleImageCache(): DoodleImageCache
    }

    companion object {
        val ROOM_ID = longPreferencesKey("roomId")
        val KEY_ROOM_NAME = stringPreferencesKey("roomName")
        val KEY_BACKGROUND_COLOR = stringPreferencesKey("backgroundColor")
        val KEY_BITMAP_HASH = stringPreferencesKey("bitmapHash")
        val KEY_MODIFIED_BY_USER = stringPreferencesKey("modified_by_user")
        val KEY_ELEMENTS_JSON = stringPreferencesKey("elementsJson")
        val KEY_RENDER_VERSION = longPreferencesKey("renderVersion")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialPrefs = getAppWidgetState(
            context,
            PreferencesGlanceStateDefinition,
            id
        )

        val entryPoint = EntryPoints.get(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val daoRoom = entryPoint.daoRoom()
        val doodleImageCache = entryPoint.doodleImageCache()

        val boundRoomId = initialPrefs[ROOM_ID]
        val room: UserRoomEntity? = withContext(Dispatchers.IO) {
            if (boundRoomId != null) {
                daoRoom.getRoomByCode(boundRoomId)
            } else {
                daoRoom.getActiveRoom()
            }
        }

        val roomId = initialPrefs[ROOM_ID] ?: room?.roomCode ?: -1
        val resolvedRoomName = initialPrefs[KEY_ROOM_NAME] ?: room?.roomName ?: ""
        val resolvedBitmapHash = initialPrefs[KEY_BITMAP_HASH] ?: room?.bitmapHash
        val doodleBitmap = if (!resolvedBitmapHash.isNullOrBlank() && resolvedRoomName.isNotBlank()) {
            doodleImageCache.loadBitmap(
                roomName = resolvedRoomName,
                bitmapHash = resolvedBitmapHash,
                maxSidePx = DoodleSceneRenderer.MAX_SIDE_PX
            )
        } else {
            null
        }
        Log.d("DoodleWidget", "provideGlance room=$resolvedRoomName hash=$resolvedBitmapHash bitmapLoaded=${doodleBitmap != null}")

        provideContent {
            val componentName = ComponentName(
                context.packageName,
                "com.example.doodlefrontend.MainActivity"
            )

            val prefs = currentState<Preferences>()
            val backgroundColor = prefs[KEY_BACKGROUND_COLOR]
                ?: room?.backgroundColor
                ?: DoodleColorUtils.DEFAULT_WIDGET_COLOR


            WidgetContent(
                componentName = componentName,
                backgroundColorHex = backgroundColor,
                doodleBitmap = doodleBitmap,
                roomCode = roomId
            )
        }
    }
}
