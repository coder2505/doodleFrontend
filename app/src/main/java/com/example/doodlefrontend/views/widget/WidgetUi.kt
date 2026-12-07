package com.example.doodlefrontend.views.widget

import android.content.ComponentName
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.example.doodlefrontend.repository.DAO_Room
import com.example.doodlefrontend.utils.DoodleColorUtils

@Composable
fun WidgetContent(
    componentName: ComponentName,
    backgroundColorHex: String,
    doodleBitmap: Bitmap? = null,
    roomCode : Long,
) {
    val backgroundColor = DoodleColorUtils.parseColor(backgroundColorHex, Color(0xFF800522))

    val room_id = ActionParameters.Key<Long>("room_id")

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(16.dp)
            .background(backgroundColor)
            .clickable(actionStartActivity(componentName=componentName,
                parameters = actionParametersOf(
                room_id to roomCode
            ))),
        contentAlignment = Alignment.Center
    ) {
        doodleBitmap?.let { bitmap ->
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "Doodle widget",
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}
