package com.example.doodlefrontend.views.HomeScreen

import android.util.Log
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.doodlefrontend.R
import com.example.doodlefrontend.Routes
import com.example.doodlefrontend.repository.DAO_Room
import com.example.doodlefrontend.repository.RoomRepository
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.cursiveFont
import com.example.doodlefrontend.ui.theme.sand
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.ui.theme.peach
import com.example.doodlefrontend.utils.DoodleColorUtils
import com.example.doodlefrontend.utils.HapticUtils
import com.example.doodlefrontend.viewmodels.GetRoomDetailsViewModel
import com.example.doodlefrontend.viewmodels.UpdateTextViewModel
import kotlinx.coroutines.flow.MutableStateFlow

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
fun HomeScreen(
    roomId: Long = -1L,
    updateTextViewModel: UpdateTextViewModel = hiltViewModel(),
    getRoomDetails: GetRoomDetailsViewModel = hiltViewModel(),
    navController: NavController = rememberNavController(),
) {

    val activeRoom = getRoomDetails.activeRoom.collectAsState().value
    val roomName = activeRoom?.roomName ?: ""
    val roomList = getRoomDetails.allRooms.collectAsState().value
    val backgroundColorHex =
        activeRoom?.backgroundColor ?: DoodleColorUtils.DEFAULT_COLOR
    val bitmapHash = activeRoom?.bitmapHash
    val modifiedByUser = activeRoom?.modifiedByUser?.takeIf { it.isNotBlank() } ?: "user123"
    val doodleBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = roomName,
        key2 = bitmapHash
    ) {
        value = updateTextViewModel.loadDoodleImageBitmap(roomName, bitmapHash)
    }
    val openSheet = remember { MutableStateFlow(false) }
    val currentView = LocalView.current

    Log.d("hi", "HomeScreen: $backgroundColorHex")


    var handledWidgetRoom by rememberSaveable(roomId) { mutableStateOf(false) }
    LaunchedEffect(roomId) {
        if (roomId != -1L && !handledWidgetRoom) {
            handledWidgetRoom = true
            getRoomDetails.selectRoom(roomCode = roomId)
        }
    }

    DoodleFrontendTheme {

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = { BottomNavBar(navController, Routes.HomeScreen) }
        ) { padding ->


            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clickable(
                                onClick = {
                                    openSheet.value = true
                                    HapticUtils.performButtonHaptic(currentView)
                                }
                            )
                            .padding(horizontal = 4.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text(
                            roomName,
                            modifier = Modifier.weight(1f, fill = false),
                            fontFamily = cursiveFont,
                            fontSize = 24.sp,
                            color = Color.Black
                        )

                        if (!openSheet.collectAsState().value) {
                            Image(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "down"
                            )
                        } else {
                            Image(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = "down"
                            )
                        }


                    }
                }

                Spacer(modifier = Modifier.weight(1f))


                Text(
                    "Current Doodle",
                    fontFamily = notcursiveFont,
                    fontSize = 20.sp,
                    color = Color.Black
                )
                val canvasShape = RoundedCornerShape(16.dp)
                val backgroundColor =
                    DoodleColorUtils.parseColor(backgroundColorHex, Color.White)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .aspectRatio(1f)
                        .clip(canvasShape)
                        .background(backgroundColor, canvasShape)
                        .border(
                            width = 2.dp,
                            color = Color.Black,
                            shape = canvasShape
                        )
                        .clickable {
                            HapticUtils.performPreviewTapHaptic(currentView)
                            navController.navigate(Routes.UpdateTextScreen)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    doodleBitmap?.let { bitmap ->
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Current doodle",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Text(
                    modifiedByUser,
                    modifier = Modifier.fillMaxWidth(),
                    fontFamily = notcursiveFont,
                    fontSize = 20.sp,
                    textAlign = TextAlign.End,
                    color = Color.Black
                )


                Spacer(modifier = Modifier.weight(1f))

                if (openSheet.collectAsState().value) {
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
fun BottomNavBar(navController: NavController, currentRoute: String) {
    fun openTab(route: String) = navController.navigate(route) {
        popUpTo(Routes.HomeScreen)
        launchSingleTop = true
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(peach)
            .navigationBarsPadding()
            .height(48.dp)
    ) {
        BottomNavButton(
            icon = R.drawable.homedoodle,
            description = "Home",
            selected = currentRoute == Routes.HomeScreen,
            onClick = { navController.popBackStack(Routes.HomeScreen, inclusive = false) },
            modifier = Modifier.weight(1f)
        )
        BottomNavButton(
            icon = R.drawable.historydoodle,
            description = "Past doodles",
            selected = currentRoute == Routes.PastDoodlesScreen,
            onClick = { openTab(Routes.PastDoodlesScreen) },
            modifier = Modifier.weight(1f)
        )
        BottomNavButton(
            icon = R.drawable.profiledoodle,
            description = "Profile",
            selected = currentRoute == Routes.RoomMembersScreen,
            onClick = { openTab(Routes.RoomMembersScreen) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BottomNavButton(
    @DrawableRes icon: Int,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentView = LocalView.current

    Box(
        modifier = modifier
            .height(48.dp)
            .selectable(selected = selected, role = Role.Tab) {
                if (!selected) {
                    HapticUtils.performButtonHaptic(currentView)
                    onClick()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = description,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape),
            // Multiply colours the JPG's light grey background: a sand circle
            // when selected, otherwise peach so it blends into the bar.
            colorFilter = ColorFilter.tint(
                if (selected) sand else peach,
                BlendMode.Multiply
            )
        )
    }
}


sealed class HomeScreen {

    object Sending : HomeScreen()
    class ShowSnackBar(val message: String) : HomeScreen()
    object Success : HomeScreen()

}
