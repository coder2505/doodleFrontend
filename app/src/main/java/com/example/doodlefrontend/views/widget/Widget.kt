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
import com.example.doodlefrontend.utils.SharedPrefManager
import javax.inject.Inject

class Widget @Inject constructor() : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    companion object {

        val KEY_PAYLOAD = stringPreferencesKey("payload")
        val KEY_COLOR = stringPreferencesKey("color")
        val KEY_FONT = stringPreferencesKey("font")
        val KEY_SIZE = stringPreferencesKey("size")

    }


    override suspend fun provideGlance(context: Context, id: GlanceId) {


        provideContent {

            SharedPrefManager.init(context)

            val componentName = ComponentName(
                context.packageName,
                "com.example.doodlefrontend.MainActivity"
            )


            val prefs = currentState<Preferences>()
            val payload = prefs[KEY_PAYLOAD] ?: SharedPrefManager.getText("null")

            val color = prefs[KEY_COLOR] ?: "#800522"
            val font = prefs[KEY_FONT] ?: SharedPrefManager.getFont()
            val size = prefs[KEY_SIZE] ?: SharedPrefManager.getSize()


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
