package com.example.doodlefrontend.views.widget

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import com.example.doodlefrontend.model.DoodleFont
import javax.inject.Inject

class Widget @Inject constructor() : GlanceAppWidget() {

    companion object {

        val KEY_PAYLOAD = stringPreferencesKey("payload")
        val KEY_COLOR = stringPreferencesKey("color")
        val KEY_FONT = stringPreferencesKey("font")

    }


    override suspend fun provideGlance(context: Context, id: GlanceId) {


        provideContent {

            val componentName = ComponentName(
                context.packageName,
                "com.example.doodlefrontend.MainActivity"
            )

            val globalPrefs = context.getSharedPreferences(
                "global_doodle_prefs",
                Context.MODE_PRIVATE
            )
            val sharedpref: String = globalPrefs.getString("text", "null").toString()
            val sharedFont: String = globalPrefs.getString("font", DoodleFont.DEFAULT.name)
                ?: DoodleFont.DEFAULT.name

            val prefs = currentState<Preferences>()
            val payload = prefs[KEY_PAYLOAD] ?: sharedpref
            val color = prefs[KEY_COLOR] ?: "#800522"
            val font = DoodleFont.fromKeyOrNull(prefs[KEY_FONT])?.name ?: sharedFont

            Log.d("shutup", "provideGlance: $color")


            WidgetContent(
                componentName,
                text = payload,
                color = color,
                font = font
            )
        }
    }
}
