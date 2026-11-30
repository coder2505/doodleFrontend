package com.example.doodlefrontend.views.widget

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import com.example.doodlefrontend.model.DoodleFont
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
    }

    companion object {

        val KEY_PAYLOAD = stringPreferencesKey("payload")
        val KEY_COLOR = stringPreferencesKey("color")
        val KEY_FONT = stringPreferencesKey("font")
        val KEY_SIZE = stringPreferencesKey("size")

    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val activeRoom = withContext(Dispatchers.IO) {
            EntryPoints.get(context.applicationContext, WidgetEntryPoint::class.java)
                .daoRoom()
                .getActiveRoom()
        }

        provideContent {
            val componentName = ComponentName(
                context.packageName,
                "com.example.doodlefrontend.MainActivity"
            )

            val prefs = currentState<Preferences>()
            val payload = activeRoom?.text ?: prefs[KEY_PAYLOAD] ?: "null"
            val color = activeRoom?.color ?: prefs[KEY_COLOR] ?: DoodleColorUtils.DEFAULT_WIDGET_COLOR
            val font = activeRoom?.font?.name ?: prefs[KEY_FONT] ?: DoodleFont.DEFAULT.name
            val size = activeRoom?.size ?: prefs[KEY_SIZE] ?: DoodleColorUtils.DEFAULT_SIZE

            Log.d("shutup", "provideGlance: $color")

            WidgetContent(
                componentName,
                text = payload,
                color = color,
                font = font,
                size = size
            )
        }
    }
}
