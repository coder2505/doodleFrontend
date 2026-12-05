package com.example.doodlefrontend.views.widget

import android.content.ComponentName
import android.content.Context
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
import com.example.doodlefrontend.configurations.RoomConverters
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.model.UserRoomEntity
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
    }

    companion object {
        val ROOM_ID = longPreferencesKey("roomId")
        val KEY_BACKGROUND_COLOR = stringPreferencesKey("backgroundColor")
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
        val sceneRenderer = entryPoint.doodleSceneRenderer()

        val boundRoomId = initialPrefs[ROOM_ID]
        val room: UserRoomEntity? = withContext(Dispatchers.IO) {
            if (boundRoomId != null) {
                daoRoom.getRoomByCode(boundRoomId)
            } else {
                daoRoom.getActiveRoom()
            }
        }

        provideContent {
            val componentName = ComponentName(
                context.packageName,
                "com.example.doodlefrontend.MainActivity"
            )

            val prefs = currentState<Preferences>()
            val renderVersion = prefs[KEY_RENDER_VERSION] ?: 0L
            val backgroundColor = prefs[KEY_BACKGROUND_COLOR]
                ?: room?.backgroundColor
                ?: DoodleColorUtils.DEFAULT_WIDGET_COLOR
            val elements = prefs[KEY_ELEMENTS_JSON]
                ?.let { RoomConverters.toElements(it) }
                ?: room?.elements?.filter { it.type == ElementType.TEXT }
                ?: emptyList()

            WidgetContent(
                componentName = componentName,
                backgroundColorHex = backgroundColor,
                elements = elements,
                renderVersion = renderVersion,
                sceneRenderer = sceneRenderer
            )
        }
    }
}
