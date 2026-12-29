package com.aistudio.gamecrack.ui

import android.content.Intent
import android.net.Uri
import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.gamecrack.R
import com.aistudio.gamecrack.game.CityFictorViewModel
import com.aistudio.gamecrack.game.PhoneApp
import com.aistudio.gamecrack.game.gl.CityFictorRenderer
import com.aistudio.gamecrack.ui.hud.GameHudOverlay
import com.aistudio.gamecrack.ui.phone.InGamePhoneOverlay
import com.aistudio.gamecrack.ui.studio.WorldStudioSheet
import kotlinx.coroutines.delay

@Composable
fun CityFictorApp(
    externalUri: Uri? = null,
    onExternalUriConsumed: () -> Unit = {},
    viewModel: CityFictorViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val legalFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importExternalAssetUri(uri)
    }

    val uploadCityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.uploadCityBlueprintFromUri(uri)
    }

    val exportCityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportCityBlueprintToUri(uri)
    }

    val uploadCharJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.uploadCharacterProfileFromUri(uri)
    }

    val exportCharJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportCharacterProfileToUri(uri)
    }

    val uploadCharPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.uploadCharacterPhotoFromUri(uri)
    }

    val uploadExternal3dLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importExternalAssetUri(uri)
    }

    LaunchedEffect(externalUri) {
        if (externalUri != null) {
            viewModel.importExternalAssetUri(externalUri)
            onExternalUriConsumed()
        }
    }

    val glSurfaceView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(
                CityFictorRenderer(
                    setup = viewModel.setup,
                    onMarkersUpdated = viewModel::onMarkersUpdated
                )
            )
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glSurfaceView.onResume()
                    viewModel.audioEngine.isAppResumed = true
                }
                Lifecycle.Event.ON_PAUSE -> {
                    glSurfaceView.onPause()
                    viewModel.audioEngine.isAppResumed = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2_600L)
            viewModel.dismissToast()
        }
    }

    val openChromeSearch: (String) -> Unit = { query ->
        val encoded = Uri.encode(query.trim())
        val targetUri = "https://www.google.com/search?q=$encoded".toUri()
        val chromeIntent = Intent(Intent.ACTION_VIEW, targetUri).apply { setPackage("com.android.chrome") }
        val fallbackIntent = Intent(Intent.ACTION_VIEW, targetUri)
        runCatching { context.startActivity(chromeIntent) }
            .onFailure { runCatching { context.startActivity(fallbackIntent) } }
    }

    BackHandler(enabled = state.isPhoneOpen || state.isStudioOpen || state.isPlaying) {
        when {
            state.isPhoneOpen && state.currentPhoneApp != PhoneApp.HOME -> viewModel.selectPhoneApp(PhoneApp.HOME)
            state.isPhoneOpen -> viewModel.closePhone()
            state.isStudioOpen -> viewModel.closeStudio()
            state.isPlaying -> viewModel.returnToTitle()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { glSurfaceView }, modifier = Modifier.fillMaxSize())

        // Title Screen overlaid on live 3D City & Village world
        AnimatedVisibility(visible = !state.isPlaying, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.22f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.50f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.90f)
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    Text(
                        text = "CityFictorSetup • Smooth 3D & Cuaca Dinamis",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall, color = Color.White, textAlign = TextAlign.Center)
                    Text(stringResource(R.string.title_tagline), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FeatureBadge("Mobil & Motor")
                        FeatureBadge("Studio & .OBJ")
                        FeatureBadge("Auto-Save")
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = viewModel::startPlaying,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                        modifier = Modifier.height(56.dp).width(210.dp).testTag("title_play_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.play_button), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }

        // Playable HUD Layer
        if (state.isPlaying) {
            GameHudOverlay(
                state = state,
                onSetJoystick = viewModel.setup::SetJoystick,
                onSetDriveControls = viewModel.setup::SetDriveControls,
                onJump = viewModel::jumpWithSound,
                onEnterVehicle = viewModel::enterVehicle,
                onEnterMotorbike = viewModel::enterMotorbike,
                onExitVehicle = viewModel::exitVehicle,
                onHorn = viewModel::triggerHorn,
                onUsePortal = viewModel::useNearestPortal,
                onInteract = viewModel::interactWithNearest,
                onDismissDialogue = viewModel::dismissDialogue,
                onOrbitCamera = viewModel.setup::AddCameraOrbit,
                onOpenPhone = viewModel::openPhone,
                onToggleStudio = viewModel::toggleStudioOpen,
                onToggleSound = viewModel::toggleSound,
                onCycleTimeOfDay = viewModel::cycleTimeOfDay,
                onCycleWeather = viewModel::cycleWeather,
                onResetPosition = viewModel::resetPlayerPosition,
                onReturnTitle = viewModel::returnToTitle
            )
        }

        // Live floating Studio Kota 3D sheet (keeps 3D world visible above!)
        AnimatedVisibility(
            visible = state.isPlaying && state.isStudioOpen && !state.isPhoneOpen,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            WorldStudioSheet(
                state = state,
                onClose = viewModel::closeStudio,
                onSelectType = viewModel::selectBuildType,
                onSetScale = viewModel::setBuildScale,
                onRotateGhost = viewModel::rotateBuildGhost,
                onSelectColor = viewModel::selectBuildColor,
                onPlaceObject = viewModel::placeObjectAtGhost,
                onMergeNearby = viewModel::mergeNearbyPlacedObjects,
                onDuplicateLast = viewModel::duplicateLastObject,
                onUndoLast = viewModel::undoLastObject,
                onClearObjects = viewModel::clearPlacedObjects,
                onUpdateConfig = viewModel::updateWorldConfig,
                onApplyPreset = viewModel::applyWorldPreset,
                onGenerateSmartCity = viewModel::generateSmartRandomCity,
                onResetWorld = viewModel::resetWorldToDefault,
                onExportBlueprint = viewModel::currentBlueprintJson,
                onDraftChange = viewModel::updateBlueprintDraft,
                onImportBlueprint = viewModel::importBlueprintJson,
                onUploadCityFile = { uploadCityLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                onExportCityFile = { exportCityLauncher.launch("city-fictor-kota.json") },
                onImportExternal3d = { uploadExternal3dLauncher.launch(arrayOf("*/*")) }
            )
        }

        // Floating 9-app Smartphone Overlay
        AnimatedVisibility(visible = state.isPlaying && state.isPhoneOpen, enter = fadeIn(), exit = fadeOut()) {
            InGamePhoneOverlay(
                state = state,
                onClosePhone = viewModel::closePhone,
                onSelectApp = viewModel::selectPhoneApp,
                onTopUpDana = viewModel::topUpFromDana,
                onRefillDana = viewModel::refillDanaSimulation,
                onConvertIdrToUsd = viewModel::convertIdrToUsd,
                onConvertUsdToIdr = viewModel::convertUsdToIdr,
                onConvertUsdToBc = viewModel::convertUsdToBc,
                onBuyAsset = viewModel::buyMarketAsset,
                onSellAsset = viewModel::sellMarketAsset,
                onBuyOrEquipItem = viewModel::buyOrEquipShopItem,
                onResetCustomizations = viewModel::resetCustomizationsToDefault,
                onUploadCharacterPhoto = {
                    uploadCharPhotoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onApplyAvatarColorToJacket = viewModel::applyUploadedAvatarColorToJacket,
                onCharacterNameChange = viewModel::updateCharacterName,
                onUploadCharacterJson = { uploadCharJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                onExportCharacterJson = { exportCharJsonLauncher.launch("city-fictor-karakter.json") },
                onSetWaypoint = viewModel::setWaypoint,
                onReplyMessage = viewModel::replyToMessage,
                onQueryChange = viewModel::updateBrowserQuery,
                onOpenChromeSearch = openChromeSearch,
                onClaimMission = viewModel::claimMissionReward,
                onClaimEvent = viewModel::claimEventReward,
                onToggleLegalItem = viewModel::toggleLegalChecklist,
                onPickLegalFile = { legalFilePicker.launch(arrayOf("*/*")) },
                onClearLegalInspection = viewModel::clearFileInspection,
                onSetTimeOfDay = viewModel::setTimeOfDay,
                onSetWeather = viewModel::setWeather,
                onResetPlayer = viewModel::resetPlayerPosition,
                onResetProgress = viewModel::resetGameProgress,
                onOpenStudio = viewModel::openStudioFromPhone
            )
        }

        // Smooth fade curtain for entering/exiting building interiors
        AnimatedVisibility(visible = state.isTransitioningScene, enter = fadeIn(), exit = fadeOut()) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.92f)))
        }

        // Floating Toast Notification
        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 64.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Text(
                    text = state.toastMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun FeatureBadge(text: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}
