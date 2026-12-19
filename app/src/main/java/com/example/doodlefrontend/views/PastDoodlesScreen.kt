package com.example.doodlefrontend.views

import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.doodlefrontend.Routes
import com.example.doodlefrontend.model.PastDoodleEntity
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.cursiveFont
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.ui.theme.sand
import com.example.doodlefrontend.utils.DoodleColorUtils
import com.example.doodlefrontend.viewmodels.PastDoodlesSync
import com.example.doodlefrontend.viewmodels.PastDoodlesViewModel
import com.example.doodlefrontend.views.HomeScreen.BottomNavBar

@Composable
fun PastDoodlesScreen(
    navController: NavController,
    viewModel: PastDoodlesViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val syncState by viewModel.syncState.collectAsState()

    LaunchedEffect(Unit) { viewModel.refresh() }

    DoodleFrontendTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = { BottomNavBar(navController, Routes.PastDoodlesScreen) }
        ) { contentPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            ) {
                Text(
                    "past doodles",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    fontFamily = cursiveFont,
                    fontSize = 24.sp,
                    color = Color.Black
                )

                if (uiState.doodles.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            when (syncState) {
                                PastDoodlesSync.LOADING -> "loading..."
                                PastDoodlesSync.DONE -> "no past doodles yet"
                                PastDoodlesSync.FAILED -> "couldn't load past doodles"
                            },
                            fontFamily = notcursiveFont,
                            fontSize = 20.sp,
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(uiState.doodles, key = { it.payloadId }) { doodle ->
                            PastDoodleCard(
                                doodle = doodle,
                                roomName = uiState.roomName,
                                loadImage = viewModel::loadImage
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PastDoodleCard(
    doodle: PastDoodleEntity,
    roomName: String,
    loadImage: suspend (String, String) -> ImageBitmap?
) {
    val image by produceState<ImageBitmap?>(null, roomName, doodle.bitmapHash) {
        value = loadImage(roomName, doodle.bitmapHash)
    }
    val shape = RoundedCornerShape(16.dp)

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .background(DoodleColorUtils.parseColor(doodle.backgroundColor, Color.White))
                .border(2.dp, sand, shape)
        ) {
            image?.let {
                Image(
                    bitmap = it,
                    contentDescription = "Past doodle by ${doodle.updatedByUser}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Text(
            doodle.updatedByUser,
            modifier = Modifier.padding(top = 4.dp),
            fontFamily = notcursiveFont,
            fontSize = 16.sp,
            color = Color.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        doodle.createdAt?.let { createdAt ->
            Text(
                timeAgo(createdAt),
                fontFamily = notcursiveFont,
                fontSize = 12.sp,
                color = Color.Black.copy(alpha = 0.6f)
            )
        }
    }
}

private fun timeAgo(timeMillis: Long): String {
    val now = System.currentTimeMillis()
    if (now - timeMillis < DateUtils.MINUTE_IN_MILLIS) return "just now"
    return DateUtils.getRelativeTimeSpanString(timeMillis, now, DateUtils.MINUTE_IN_MILLIS).toString()
}
