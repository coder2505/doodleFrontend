package com.example.doodlefrontend.services

import android.content.Context
import android.util.Log
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.example.doodlefrontend.views.widget.Widget
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking

object WidgetUpdater {


    fun widgetInit(
        context: Context,
        widget: Widget,
        payload: String,
        color: String,
        font: String,
        size: String,
        roomCode: Long,
        glanceId: GlanceId
    ) {

        runBlocking {

            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[Widget.ROOM_ID] = roomCode
                prefs[Widget.KEY_PAYLOAD] = payload
                prefs[Widget.KEY_COLOR] = color
                prefs[Widget.KEY_FONT] = font
                prefs[Widget.KEY_SIZE] = size
            }
            widget.update(context, glanceId)
        }


    }


    @JvmStatic
    fun update(
        context: Context,
        widget: Widget,
        payload: String,
        color: String,
        font: String,
        size: String,
        roomCode: Long
    ) {
        runBlocking {

            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(widget.javaClass)

            Log.d("inside", glanceIds[0].toString())
            Log.d("inside", "color: ${color}")
            Log.d("inside", "roomText: $payload")


            val list = glanceIds.asFlow().filter { glanceId ->

                val appPrefs = getAppWidgetState(
                    context = context,
                    definition = PreferencesGlanceStateDefinition,
                    glanceId = glanceId
                )

                appPrefs[Widget.ROOM_ID] == roomCode

            }.toList()

            list.forEach { glanceId ->
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[Widget.KEY_PAYLOAD] = payload
                    prefs[Widget.KEY_COLOR] = color
                    prefs[Widget.KEY_FONT] = font
                    prefs[Widget.KEY_SIZE] = size
                }
                widget.update(context, glanceId)
            }


        }
    }
}