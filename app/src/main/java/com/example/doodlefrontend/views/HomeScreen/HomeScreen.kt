package com.example.doodlefrontend.views.HomeScreen

import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.doodlefrontend.R
import com.example.doodlefrontend.Routes
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.getFontSize
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.cursiveFont
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.utils.DoodleColorUtils
import com.example.doodlefrontend.utils.HapticUtils
import com.example.doodlefrontend.viewmodels.GetRoomDetailsViewModel
import com.example.doodlefrontend.viewmodels.UpdateTextViewModel
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
fun HomeScreen(
    updateTextViewModel: UpdateTextViewModel = hiltViewModel(),
    getRoomDetails: GetRoomDetailsViewModel = hiltViewModel(),
    navController: NavController = rememberNavController()
) {

    val activeRoom = getRoomDetails.activeRoom.collectAsState().value
    val text = activeRoom?.text ?: ""
    val roomName = activeRoom?.roomName ?: ""
    val roomList = getRoomDetails.allRooms.collectAsState().value
    val color = DoodleColorUtils.parseColor(activeRoom?.color ?: DoodleColorUtils.DEFAULT_COLOR)
    val doodleFont = activeRoom?.font ?: DoodleFont.DEFAULT
    val fontSize = getFontSize(activeRoom?.size ?: DoodleColorUtils.DEFAULT_SIZE)
    val openSheet = remember { MutableStateFlow(false) }
    val currentView = LocalView.current

    Log.d("hi", "HomeScreen: ${color}")

    DoodleFrontendTheme {

        Scaffold(Modifier.fillMaxSize()) { padding ->


            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.clickable(
                            onClick = {
                                openSheet.value = true
                                HapticUtils.performButtonHaptic(currentView)
                            }
                        ).
                            padding(horizontal = 4.dp).
                        fillMaxWidth(0.8f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text(
                            roomName,
                            fontFamily = cursiveFont,
                            fontSize = 32.sp,
                            color = Color.Black
                        )

                        if(!openSheet.collectAsState().value){
                            Image(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "down"
                            )
                        }else {
                            Image(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = "down"
                            )
                        }


                    }
                    Spacer(Modifier.weight(1f))
                    ProfileButton(navController)
                }

                Spacer(modifier = Modifier.weight(1f))


                Text(
                    "Current Doodle",
                    fontFamily = notcursiveFont,
                    fontSize = 20.sp,
                    color = Color.Black
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.6f)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(color = color)
                        .border(
                            2.dp,
                            Color.Black,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable(
                            onClick = {
                                HapticUtils.performPreviewTapHaptic(currentView)
                                navController.navigate(Routes.UpdateTextScreen)
                            }
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = text,
                        modifier = Modifier.fillMaxWidth(),
                        style = TextStyle(
                            fontFamily = doodleFont.fontFamily,
                            color = Color.Black,
                            fontSize = fontSize,
                            textAlign = TextAlign.Center
                        ),
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 12.sp,
                            maxFontSize = fontSize
                        )
                    )
                }
                Text(
                    "User123",
                    modifier = Modifier.fillMaxWidth(),
                    fontFamily = notcursiveFont,
                    fontSize = 20.sp,
                    textAlign = TextAlign.End,
                    color = Color.Black
                )


                Spacer(modifier = Modifier.weight(1f))

                if(openSheet.collectAsState().value){
                    ModalSheet(
                        openModalSheet = openSheet,
                        roomList = roomList,
                        onRoomClick = { roomCode ->
                            getRoomDetails.selectRoom(roomCode)
                            openSheet.value = false
                        },
                        onAddRoomClick = {
                            openSheet.value = false
                            navController.navigate(Routes.JoinCreateScreen)
                        }
                    )
                }


            }

        }


    }

}

@Composable
fun ProfileButton(navController: NavController) {
    val currentView = LocalView.current

    Button(
        onClick = {
            HapticUtils.performButtonHaptic(currentView)
            navController.navigate(Routes.RoomMembersScreen)
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .height(60.dp)
            .paint(
                painter = painterResource(R.drawable.iconbutton),
            ),
    ) {
        Text(
            "m",
            color = Color.Black,
            fontFamily = cursiveFont,
            fontSize = 24.sp
        )

    }
}


sealed class HomeScreen {

    object Sending : HomeScreen()
    class ShowSnackBar(val message: String) : HomeScreen()
    object Success : HomeScreen()

}
