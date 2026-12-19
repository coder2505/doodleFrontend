package com.example.doodlefrontend.views

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.doodlefrontend.Routes
import com.example.doodlefrontend.utils.ToastUtils
import com.example.doodlefrontend.viewmodels.UpdateTextViewModel
import com.example.doodlefrontend.views.HomeScreen.HomeScreen
import com.example.doodlefrontend.views.updatetext.UpdateTextEditorActions
import com.example.doodlefrontend.views.updatetext.UpdateTextEditorContent

@Composable
fun UpdateScreenTextScreen(
    navController: NavController = rememberNavController(),
    updateTextViewModel: UpdateTextViewModel = hiltViewModel()
) {
    val uiState by updateTextViewModel.editorState.collectAsStateWithLifecycle()
    val isImportingSticker by updateTextViewModel.isImportingSticker.collectAsStateWithLifecycle()
    val isUpdating by updateTextViewModel.isUpdating.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val pickSticker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) {
            updateTextViewModel.importSticker(uri)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val isChangingConfig = (context as? Activity)?.isChangingConfigurations == true
            if (!isChangingConfig) {
                updateTextViewModel.discardUnsavedEdits()
            }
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
                    snackbarHostState.showSnackbar(events.message)
                }
            }
        }
    }

    val actions = remember(updateTextViewModel, pickSticker) {
        UpdateTextEditorActions(
            onDoneClick = updateTextViewModel::saveScene,
            onElementPointerDown = updateTextViewModel::setActiveElement,
            onTransformActive = updateTextViewModel::transformActive,
            onGestureEnd = updateTextViewModel::finishGesture,
            onAddTextAt = updateTextViewModel::addTextElement,
            onEditTextClick = updateTextViewModel::startEditingText,
            onEditingContentChange = updateTextViewModel::updateEditingTextContent,
            onEditingFontSelected = updateTextViewModel::updateEditingTextFont,
            onEditingSizeSelected = updateTextViewModel::updateEditingTextSize,
            onEditingColorSelected = updateTextViewModel::updateEditingTextColor,
            onFinishEditingText = updateTextViewModel::finishEditingText,
            onOpenDoodleAt = updateTextViewModel::openDoodle,
            onEditDoodleClick = updateTextViewModel::startEditingDoodle,
            onAddDoodleStroke = updateTextViewModel::addDoodleStroke,
            onEraseDoodle = updateTextViewModel::replaceDoodleStrokes,
            onUndoDoodleStroke = updateTextViewModel::undoDoodleStroke,
            onClearDoodleStrokes = updateTextViewModel::clearDoodleStrokes,
            onFinishEditingDoodle = updateTextViewModel::finishEditingDoodle,
            onAddStickerClick = {
                pickSticker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
            },
            onRemoveTraySticker = updateTextViewModel::removeTraySticker,
            onSelectTraySticker = updateTextViewModel::selectTraySticker,
            onTrayStickerFrameSelected = updateTextViewModel::updateTrayStickerFrame,
            onTrayStickerBorderColorSelected = updateTextViewModel::updateTrayStickerBorderColor,
            onTrayStickerCropChanged = updateTextViewModel::updateTrayStickerCrop,
            onUpdateEditingSticker = updateTextViewModel::updateEditingSticker,
            onFinishEditingSticker = updateTextViewModel::finishEditingSticker,
            onDeleteEditingSticker = updateTextViewModel::deleteEditingSticker,
            onDropStickerOnCanvas = updateTextViewModel::dropStickerOnCanvas,
            onBackgroundColorSelected = updateTextViewModel::setBackgroundColor,
            getCachedStickerBitmap = updateTextViewModel::getCachedStickerBitmap,
            loadStickerBitmap = updateTextViewModel::loadStickerBitmap
        )
    }

    UpdateTextEditorContent(
        uiState = uiState,
        isImportingSticker = isImportingSticker,
        isUpdating = isUpdating,
        snackbarHostState = snackbarHostState,
        actions = actions
    )
}
