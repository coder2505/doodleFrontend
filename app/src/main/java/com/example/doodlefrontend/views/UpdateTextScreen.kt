package com.example.doodlefrontend.views

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.doodlefrontend.R
import com.example.doodlefrontend.Routes
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.yellow
import com.example.doodlefrontend.utils.DoodleColorUtils
import com.example.doodlefrontend.utils.ToastUtils
import com.example.doodlefrontend.utils.UriUtils
import com.example.doodlefrontend.viewmodels.UpdateTextViewModel
import com.example.doodlefrontend.views.HomeScreen.HomeScreen
import com.example.doodlefrontend.views.updatetext.BackgroundOptionsSection
import com.example.doodlefrontend.views.updatetext.Header
import com.example.doodlefrontend.views.updatetext.PreviewWidget
import com.example.doodlefrontend.views.updatetext.StickerPreviewOverlay
import com.example.doodlefrontend.views.updatetext.StickersSection
import com.example.doodlefrontend.views.updatetext.TextOptionsSection
import com.example.doodlefrontend.views.updatetext.listOfColor
import kotlinx.coroutines.flow.MutableStateFlow

@Preview
@Composable
fun UpdateScreenTextScreen(
    navController: NavController = rememberNavController(),
    updateTextViewModel: UpdateTextViewModel = hiltViewModel()
) {
    val scrollState = rememberScrollState()
    val width = LocalConfiguration.current.screenWidthDp
    val activeRoom by updateTextViewModel.activeRoom.collectAsStateWithLifecycle()
    val fontSelected =
        remember { MutableStateFlow(activeRoom?.font ?: DoodleFont.DEFAULT) }
    val colorSelected =
        remember {
            MutableStateFlow(
                activeRoom?.color?.let { DoodleColorUtils.parseColor(it, listOfColor[0].colorOption) }
                    ?: listOfColor[0].colorOption
            )
        }
    val sizeSelected =
        remember { MutableStateFlow(activeRoom?.size ?: DoodleColorUtils.DEFAULT_SIZE) }
    val textFieldState = rememberTextFieldState()
    val SnackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val isUpdating by updateTextViewModel.isUpdating.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableStateOf(UpdateTextTab.TEXT) }
    var stickers by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    var previewSticker by remember { mutableStateOf<ImageBitmap?>(null) }

    val pickStickers = rememberLauncherForActivityResult(
        PickMultipleVisualMedia(maxItems = 3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val picked = uris.mapNotNull { uri ->
                UriUtils().uriToBitmap(context, uri)?.asImageBitmap()
            }
            stickers = (stickers + picked).take(3)
        }
    }

    LaunchedEffect(activeRoom?.roomCode) {
        activeRoom?.let { room ->
            fontSelected.value = room.font
            sizeSelected.value = room.size
            colorSelected.value = DoodleColorUtils.parseColor(room.color, listOfColor[0].colorOption)
        }
    }


    LaunchedEffect(Unit) {

        updateTextViewModel.sharedFlowUpdateName.collect { events ->

            when (events) {
                is HomeScreen.Sending -> {
                    ToastUtils.show(context, "Sending doodle...")
                }

                is HomeScreen.Success -> {
                    ToastUtils.show(context, "Doodle updated!")
                    if (!navController.popBackStack(Routes.HomeScreen, inclusive = false)) {
                        navController.navigate(Routes.HomeScreen) {
                            launchSingleTop = true
                        }
                    }
                }

                is HomeScreen.ShowSnackBar -> {
                    ToastUtils.show(context, events.message, Toast.LENGTH_LONG)
                    SnackbarHostState.showSnackbar(events.message)
                }
            }


        }


    }





    DoodleFrontendTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(if (previewSticker != null) 20.dp else 0.dp),
                snackbarHost = { androidx.compose.material3.SnackbarHost(SnackbarHostState) }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 8.dp)
                        .verticalScroll(scrollState)
                ) {
                    Header(
                        updateTextViewModel = updateTextViewModel,
                        textFieldState = textFieldState,
                        color = colorSelected.collectAsState().value,
                        font = fontSelected.collectAsState().value,
                        size = sizeSelected.collectAsState().value,
                        isLoading = isUpdating
                    )
                    Spacer(Modifier.height(32.dp))
                    PreviewWidget(
                        width,
                        fontSelected,
                        colorSelected,
                        sizeSelected,
                        textFieldState
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    UpdateTextSegmentedButton(
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp, Color(0x66000000),
                                RoundedCornerShape(4.dp)
                            )
                            .background(Color(0xfffffbec))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (selectedTab) {
                                UpdateTextTab.TEXT -> TextOptionsSection(fontSelected, sizeSelected)
                                UpdateTextTab.STICKERS -> StickersSection(
                                    stickers = stickers,
                                    onAddClick = {
                                        pickStickers.launch(
                                            PickVisualMediaRequest(PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onStickerClick = { previewSticker = it },
                                    onRemoveClick = { index ->
                                        stickers = stickers.filterIndexed { i, _ -> i != index }
                                    }
                                )
                                UpdateTextTab.BACKGROUND -> BackgroundOptionsSection(colorSelected)
                            }
                        }
                    }
                }
            }

            previewSticker?.let { sticker ->
                StickerPreviewOverlay(
                    sticker = sticker,
                    onDismiss = { previewSticker = null }
                )
            }
        }
    }
}

enum class UpdateTextTab(val label: String) {
    TEXT("Text"),
    STICKERS("Stickers"),
    BACKGROUND("Background")
}

@Composable
fun UpdateTextSegmentedButton(
    selectedTab: UpdateTextTab,
    onTabSelected: (UpdateTextTab) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier.fillMaxWidth()
    ) {
        UpdateTextTab.entries.forEachIndexed { index, tab ->
            SegmentedButton(
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = UpdateTextTab.entries.size
                ),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = yellow,
                    activeContentColor = Color.Black,
                    activeBorderColor = Color.Black,
                    inactiveContainerColor = Color.White,
                    inactiveContentColor = Color.Black,
                    inactiveBorderColor = Color.Black
                ),
                icon = {},
                label = {
                    when (tab) {
                        UpdateTextTab.TEXT -> Image(
                            painter = painterResource(R.drawable.edittext),
                            contentDescription = tab.label,
                            modifier = Modifier.size(22.dp)
                        )
                        UpdateTextTab.STICKERS -> Image(
                            painter = painterResource(R.drawable.editpic),
                            contentDescription = tab.label,
                            modifier = Modifier.size(22.dp)
                        )
                        UpdateTextTab.BACKGROUND -> Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = tab.label,
                            tint = Color.Black,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun UpdateTextSegmentedButtonPreview() {
    DoodleFrontendTheme {
        var selectedTab by remember { mutableStateOf(UpdateTextTab.STICKERS) }
        UpdateTextSegmentedButton(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            modifier = Modifier.padding(8.dp)
        )
    }
}
