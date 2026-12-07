package com.example.doodlefrontend.views.HomeScreen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.R
import com.example.doodlefrontend.model.UserRoomEntity
import com.example.doodlefrontend.ui.theme.cursiveFont
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.ui.theme.peach
import com.example.doodlefrontend.utils.HapticUtils
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModalSheet(
    openModalSheet: MutableStateFlow<Boolean>,
    roomList: List<UserRoomEntity>,
    onRoomClick: (Long) -> Unit,
    onAddRoomClick: () -> Unit
) {

    ModalBottomSheet(
        onDismissRequest = {
            openModalSheet.value = false
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = peach,
        shape = RectangleShape,
        dragHandle = null
    ) {
        HorizontalDivider(
            thickness = 3.dp,
            color = Color.Black
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            roomList.forEach { room ->
                RoomSheetRow(
                    badgeText = room.roomCode.toString(),
                    labelText = room.roomName,
                    onClick = { onRoomClick(room.roomCode) }
                )
            }

            RoomSheetRow(
                badgeText = "+",
                labelText = "add a room",
                onClick = onAddRoomClick
            )
        }
    }
}

@Composable
private fun RoomSheetRow(
    badgeText: String,
    labelText: String,
    onClick: () -> Unit = {}
) {
    val currentView = LocalView.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .paint(
                painter = painterResource(R.drawable.editbackground),
                contentScale = ContentScale.FillBounds
            )
            .clickable {
                HapticUtils.performButtonHaptic(currentView)
                onClick()
            }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 40.dp)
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
            fontSize = 24.sp,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}