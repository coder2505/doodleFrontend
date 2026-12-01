package com.example.doodlefrontend.views.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.example.doodlefrontend.R
import com.example.doodlefrontend.repository.DAO_Room
import com.example.doodlefrontend.services.WidgetUpdater
import com.example.doodlefrontend.ui.theme.cursiveFont
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.ui.theme.peach
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class WidgetConfigureView : ComponentActivity() {

    @Inject
    lateinit var daoRoom: DAO_Room

    @Inject
    lateinit var widget: Widget

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }

        val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_CANCELED, resultValue)

        val glanceId =
            GlanceAppWidgetManager(this@WidgetConfigureView).getGlanceIdBy(
                appWidgetId
            )

        setContent {
            val rooms by daoRoom.observeAll().collectAsState(initial = emptyList())

            Dialog(onDismissRequest = { finish() }) {

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .padding(8.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            "Please Select The Room: ",
                            fontFamily = notcursiveFont
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        rooms.forEach { room ->

                            RoomSheetRow(
                                badgeText = room.roomCode.toString(),
                                labelText = room.roomName,
                                onClick = {

                                    Log.d("inside onclick", "onCreate: $room")

                                    WidgetUpdater.widgetInit(
                                        this@WidgetConfigureView,
                                        widget,
                                        payload = room.text,
                                        color = room.color,
                                        font = room.font.name,
                                        size = room.size,
                                        roomCode = room.roomCode,
                                        glanceId = glanceId

                                    )

                                    setResult(RESULT_OK, resultValue)
                                    finish()
                                }
                            )

                        }


                    }


                }

            }

        }

    }

//    private fun onClickRoom(appWidgetId : Int, roomId : Long){
//        lifecycleScope.launch {
//            val context = this@WidgetConfigureView
//            val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
//
//            updateAppWidgetState(context, glanceId){ preferences ->
//                preferences[Widget.ROOM_ID] = roomId
//            }
//
//
//
//
//
//        }
//    }

}


@Composable
private fun RoomSheetRow(
    badgeText: String,
    labelText: String,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .paint(
                painter = painterResource(R.drawable.editbackground),
                contentScale = ContentScale.FillBounds
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .background(peach, RoundedCornerShape(10.dp))
                .border(2.dp, Color.Black, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeText,
                color = Color.Black,
                fontFamily = notcursiveFont,
                fontSize = if (badgeText == "+") 45.sp else 25.sp
            )
        }

        Text(
            text = labelText,
            color = Color.Black,
            fontFamily = cursiveFont,
            fontSize = 20.sp,
            textAlign = TextAlign.Center
        )
    }
}