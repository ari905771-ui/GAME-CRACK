package com.aistudio.gamecrack.ui.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DoorFront
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aistudio.gamecrack.R
import com.aistudio.gamecrack.game.CityFictorUiState
import com.aistudio.gamecrack.game.PhoneApp
import com.aistudio.gamecrack.game.TimeOfDayPreset
import com.aistudio.gamecrack.game.VehicleMode
import com.aistudio.gamecrack.game.WeatherPreset
import com.aistudio.gamecrack.game.formatBc
import com.aistudio.gamecrack.game.formatIdrCompact
import com.aistudio.gamecrack.game.formatUsd
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun GameHudOverlay(
    state: CityFictorUiState,
    onSetJoystick: (Float, Float) -> Unit,
    onSetDriveControls: (Float, Float) -> Unit,
    onJump: () -> Unit,
    onEnterVehicle: () -> Unit,
    onEnterMotorbike: () -> Unit,
    onExitVehicle: () -> Unit,
    onHorn: () -> Unit,
    onUsePortal: () -> Unit,
    onInteract: () -> Unit,
    onDismissDialogue: () -> Unit,
    onOrbitCamera: (Float, Float) -> Unit,
    onOpenPhone: (PhoneApp) -> Unit,
    onToggleStudio: () -> Unit,
    onToggleSound: () -> Unit,
    onCycleTimeOfDay: () -> Unit,
    onCycleWeather: () -> Unit,
    onResetPosition: () -> Unit,
    onReturnTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(state.isPhoneOpen) {
                if (!state.isPhoneOpen) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onOrbitCamera(-dragAmount.x * 0.24f, dragAmount.y * 0.16f)
                    }
                }
            }
    ) {
        val density = LocalDensity.current
        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }

        // Projected 3D labels above NPCs, portals, and personal car
        if (!state.isPhoneOpen) {
            state.projectedMarkers.forEach { marker ->
                if (marker.distance < 34f && marker.screenY in 0.10f..0.86f) {
                    val px = (marker.screenX * maxWpx).roundToInt() - 48
                    val py = (marker.screenY * maxHpx).roundToInt() - 28
                    Surface(
                        modifier = Modifier.offset { IntOffset(px, py) },
                        shape = MaterialTheme.shapes.small,
                        color = if (marker.isHighlighted) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (marker.isHighlighted) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = marker.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (marker.isHighlighted) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = marker.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Safe HUD Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Top bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        HudIconCircle(onClick = onReturnTitle, tag = "hud_home_button") {
                            Icon(Icons.Rounded.Home, contentDescription = stringResource(R.string.action_back), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
                        }
                        HudProfileCard(zoneName = state.zoneName, cashLabel = formatIdrCompact(state.wallet.cashIdr))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            HudPill(text = state.zoneName, accent = true)
                            HudPill(text = formatIdrCompact(state.wallet.cashIdr))
                            HudPill(text = formatUsd(state.wallet.usd))
                            HudPill(text = formatBc(state.wallet.bc))
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Sound toggle (ambient river, birds, rain, motorbike, car)
                        HudIconCircle(onClick = onToggleSound, tag = "hud_sound_toggle") {
                            Icon(
                                imageVector = if (state.isSoundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = if (state.isSoundEnabled) "Matikan suara" else "Aktifkan suara",
                                tint = if (state.isSoundEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        // Weather toggle
                        HudIconCircle(onClick = onCycleWeather, tag = "hud_weather_toggle") {
                            val wIcon = when (state.weather) {
                                WeatherPreset.SUNNY -> Icons.Rounded.WbSunny
                                WeatherPreset.CLOUDY -> Icons.Rounded.Cloud
                                WeatherPreset.RAIN -> Icons.Rounded.WaterDrop
                            }
                            val wTint = if (state.weather == WeatherPreset.RAIN) Color(0xFF69B4FF) else MaterialTheme.colorScheme.primary
                            Icon(wIcon, contentDescription = "Ubah cuaca", tint = wTint, modifier = Modifier.size(18.dp))
                        }
                        // Time-of-day toggle
                        HudIconCircle(onClick = onCycleTimeOfDay, tag = "hud_time_toggle") {
                            val icon = when (state.timeOfDay) {
                                TimeOfDayPreset.DAY -> Icons.Rounded.LightMode
                                TimeOfDayPreset.SUNSET -> Icons.Rounded.WbTwilight
                                TimeOfDayPreset.NIGHT -> Icons.Rounded.DarkMode
                            }
                            Icon(icon, contentDescription = stringResource(R.string.cd_time_toggle), tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        }
                        HudIconCircle(onClick = onResetPosition, tag = "hud_reset_player") {
                            Icon(Icons.Rounded.MyLocation, contentDescription = stringResource(R.string.cd_reset_player), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                        // Studio Kota 3D button
                        Surface(
                            shape = CircleShape,
                            color = if (state.isStudioOpen) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.96f)
                            else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.80f),
                            border = BorderStroke(
                                1.2.dp,
                                if (state.isStudioOpen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                            )
                        ) {
                            IconButton(onClick = onToggleStudio, modifier = Modifier.testTag("hud_studio_toggle")) {
                                Icon(
                                    Icons.Rounded.Layers,
                                    contentDescription = "Studio Kota 3D",
                                    tint = if (state.isStudioOpen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        // HP button
                        Box {
                            Surface(
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.large)
                                    .clickable { onOpenPhone(PhoneApp.HOME) }
                                    .testTag("hud_open_phone_button"),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.Smartphone, contentDescription = stringResource(R.string.cd_open_phone), tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(19.dp))
                                    Text(stringResource(R.string.action_phone), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            if (state.phoneBadgeCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-4).dp)
                                        .size(20.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("${state.phoneBadgeCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact GPS Minimap + Waypoint pill
                if (!state.isPhoneOpen) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MinimapCanvasCard(
                            snapshot = state.minimap,
                            activeWaypoint = state.activeWaypoint,
                            widthDp = 104.dp,
                            heightDp = 82.dp,
                            modifier = Modifier.testTag("hud_minimap_card"),
                            onClick = { onOpenPhone(PhoneApp.GPS) }
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            state.activeWaypoint?.let { wp ->
                                val distM = distanceToWaypointMeters(state.minimap, wp)
                                Surface(
                                    modifier = Modifier
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { onOpenPhone(PhoneApp.GPS) },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Navigation, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "${wp.label} • ${distM}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("hud_autosave_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = state.lastAutoSaveLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // NPC Dialogue Overlay
            AnimatedVisibility(
                visible = state.activeDialogueText != null && !state.isPhoneOpen,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 132.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(0.92f)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.activeDialogueNpc.orEmpty(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            Text(state.activeDialogueText.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 2.dp))
                        }
                        IconButton(onClick = onDismissDialogue, modifier = Modifier.testTag("dismiss_dialogue_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Bottom Touch Controls (hidden when Phone or Studio Kota sheet is open)
            if (!state.isPhoneOpen && !state.isStudioOpen) {
                if (state.isDriving) {
                    DrivingControlsBar(
                        isMotorbike = state.activeVehicleMode == VehicleMode.MOTORBIKE,
                        onSetDriveControls = onSetDriveControls,
                        onHorn = onHorn,
                        onExitVehicle = onExitVehicle,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    )
                } else {
                    VirtualJoystick(
                        onMove = onSetJoystick,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 6.dp, bottom = 8.dp)
                            .testTag("virtual_joystick")
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 6.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.nearestPortalLabel != null) {
                            ContextualActionPill(
                                label = state.nearestPortalLabel,
                                icon = Icons.Rounded.DoorFront,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                                borderColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                tag = "hud_portal_button",
                                onClick = onUsePortal
                            )
                        }
                        if (state.isNearBike) {
                            ContextualActionPill(
                                label = "Naik Motor",
                                icon = Icons.Rounded.TwoWheeler,
                                containerColor = Color(0xFFB5421B).copy(alpha = 0.95f),
                                borderColor = Color(0xFFFFB07A),
                                contentColor = Color.White,
                                tag = "hud_enter_bike_button",
                                onClick = onEnterMotorbike
                            )
                        }
                        if (state.isNearCar) {
                            ContextualActionPill(
                                label = "Masuk Mobil",
                                icon = Icons.Rounded.DirectionsCar,
                                containerColor = Color(0xFF0E4D8B).copy(alpha = 0.95f),
                                borderColor = Color(0xFF56CCF2),
                                contentColor = Color.White,
                                tag = "hud_enter_car_button",
                                onClick = onEnterVehicle
                            )
                        }
                        if (state.nearestNpcName != null) {
                            ContextualActionPill(
                                label = "${stringResource(R.string.action_interact)} • ${state.nearestNpcName}",
                                icon = Icons.Rounded.ChatBubbleOutline,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.95f),
                                borderColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                tag = "hud_interact_button",
                                onClick = onInteract
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onJump)
                                .testTag("hud_jump_button"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = stringResource(R.string.cd_jump), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(26.dp))
                                Text(stringResource(R.string.action_jump), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudProfileCard(zoneName: String, cashLabel: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = Color(0xEDEB453F),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.72f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(zoneName.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("LV. 1", style = MaterialTheme.typography.labelSmall, color = Color.White)
                Text(cashLabel, style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
    }
}

@Composable
private fun DrivingControlsBar(
    isMotorbike: Boolean,
    onSetDriveControls: (Float, Float) -> Unit,
    onHorn: () -> Unit,
    onExitVehicle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var steer by remember { mutableFloatStateOf(0f) }
    var throttle by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        onDispose { onSetDriveControls(0f, 0f) }
    }

    fun push() = onSetDriveControls(steer, throttle)

    Row(
        modifier = modifier.padding(bottom = 8.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Steering buttons
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HoldControlButton(
                label = "Kiri",
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                activeColor = MaterialTheme.colorScheme.primary,
                tag = "drive_steer_left",
                onPressChange = { pressed ->
                    steer = if (pressed) -1f else if (steer < 0f) 0f else steer
                    push()
                }
            )
            HoldControlButton(
                label = "Kanan",
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                activeColor = MaterialTheme.colorScheme.primary,
                tag = "drive_steer_right",
                onPressChange = { pressed ->
                    steer = if (pressed) 1f else if (steer > 0f) 0f else steer
                    push()
                }
            )
        }

        // Right column: Exit + Horn + Gas/Brake
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContextualActionPill(
                    label = "Klakson",
                    icon = Icons.Rounded.NotificationsActive,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                    borderColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    tag = "drive_horn_button",
                    onClick = onHorn
                )
                ContextualActionPill(
                    label = if (isMotorbike) "Turun" else "Keluar",
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f),
                    borderColor = MaterialTheme.colorScheme.outline,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tag = "drive_exit_button",
                    onClick = onExitVehicle
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HoldControlButton(
                    label = "Rem",
                    icon = null,
                    activeColor = Color(0xFFD94B4B),
                    tag = "drive_brake_button",
                    onPressChange = { pressed ->
                        throttle = if (pressed) -0.85f else if (throttle < 0f) 0f else throttle
                        push()
                    }
                )
                HoldControlButton(
                    label = "Gas",
                    icon = null,
                    activeColor = Color(0xFF1FA66B),
                    tag = "drive_gas_button",
                    onPressChange = { pressed ->
                        throttle = if (pressed) 1f else if (throttle > 0f) 0f else throttle
                        push()
                    }
                )
            }
        }
    }
}

@Composable
private fun HoldControlButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    activeColor: Color,
    tag: String,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShapeButton,
        color = if (pressed) activeColor else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
        border = BorderStroke(1.5.dp, activeColor),
        modifier = Modifier
            .size(width = 72.dp, height = 62.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPressChange(true)
                        tryAwaitRelease()
                        pressed = false
                        onPressChange(false)
                    }
                )
            }
            .testTag(tag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = label, tint = if (pressed) Color.White else activeColor, modifier = Modifier.size(28.dp))
            } else {
                Text(label, style = MaterialTheme.typography.titleSmall, color = if (pressed) Color.White else activeColor)
            }
        }
    }
}

private val RoundedCornerShapeButton = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)

@Composable
private fun ContextualActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    borderColor: Color,
    contentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = contentColor)
        }
    }
}

@Composable
private fun HudIconCircle(
    onClick: () -> Unit,
    tag: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        IconButton(onClick = onClick, modifier = Modifier.testTag(tag), content = content)
    }
}

@Composable
private fun HudPill(text: String, accent: Boolean = false) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (accent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
        else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, if (accent) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (accent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val outerSize = 128.dp
    val knobSize = 54.dp
    val maxRadiusPx = with(LocalDensity.current) { ((outerSize - knobSize) / 2).toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(outerSize)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f),
                        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)
                    )
                )
            )
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val delta = start - center
                        val len = sqrt(delta.x * delta.x + delta.y * delta.y)
                        val clamped = if (len > maxRadiusPx) delta * (maxRadiusPx / len) else delta
                        knobOffset = clamped
                        onMove(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val candidate = knobOffset + dragAmount
                        val len = sqrt(candidate.x * candidate.x + candidate.y * candidate.y)
                        val clamped = if (len > maxRadiusPx) candidate * (maxRadiusPx / len) else candidate
                        knobOffset = clamped
                        onMove(clamped.x / maxRadiusPx, clamped.y / maxRadiusPx)
                    },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(2.dp),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        ) {}
        Surface(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(knobSize),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.onPrimaryContainer)
        ) {}
    }
}
