package com.example.doodlefrontend.views.widget

import android.os.Bundle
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.lifecycleScope
import com.example.doodlefrontend.R
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.UserRoomEntity
import com.example.doodlefrontend.repository.DAO_Room
import com.example.doodlefrontend.ui.theme.cursiveFont
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.ui.theme.peach
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class WidgetConfigureView: ComponentActivity() {

    @Inject
    lateinit var daoRoom : DAO_Room

    var rooms: List<UserRoomEntity> = listOf()

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        lifecycleScope.launch {

            rooms = daoRoom.getAll()

        }

        setContent {

            DialogPopUp(
                rooms
            )

        }

    }

}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun DialogPopUp(
    rooms : List<UserRoomEntity> = listOf(
        UserRoomEntity(
            roomCode = 804,
            roomName = "test rooom",
            text = "sweet home alabama",
            color = "red",
            font = DoodleFont.HAND_WRITTEN,
            size = "M",
            isActiveRoom = false,
        )
    )
){

    Dialog(onDismissRequest = {}) {

        Card(
            modifier = Modifier.fillMaxWidth().wrapContentHeight(),
        ) {
            Column(
                modifier = Modifier.padding(8.dp).background(color = Color(0x00000000)),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text("Please Select The Room: ", fontFamily = notcursiveFont)

                Spacer(modifier = Modifier.height(8.dp))

                rooms.forEach { room ->

                    RoomSheetRow(
                        badgeText = room.roomCode.toString(),
                        labelText = room.text,
                        onClick = {}
                    )

                }


            }


        }

    }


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