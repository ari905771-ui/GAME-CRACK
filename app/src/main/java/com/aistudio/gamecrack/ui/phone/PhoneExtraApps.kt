package com.aistudio.gamecrack.ui.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.aistudio.gamecrack.game.CityFictorUiState
import com.aistudio.gamecrack.game.EventSpec
import com.aistudio.gamecrack.game.GameCatalog
import com.aistudio.gamecrack.game.LocalFileInspectState
import com.aistudio.gamecrack.game.MessageReply
import com.aistudio.gamecrack.game.MissionSpec
import com.aistudio.gamecrack.game.NpcMessageSpec
import com.aistudio.gamecrack.game.PersonalAssetInspector
import com.aistudio.gamecrack.game.TimeOfDayPreset
import com.aistudio.gamecrack.game.WaypointTarget
import com.aistudio.gamecrack.game.WeatherPreset
import com.aistudio.gamecrack.game.accentColor
import com.aistudio.gamecrack.game.formatBc
import com.aistudio.gamecrack.game.formatIdr
import com.aistudio.gamecrack.game.formatUsd
import com.aistudio.gamecrack.ui.hud.MinimapCanvasCard
import com.aistudio.gamecrack.ui.hud.distanceToWaypointMeters

@Composable
fun GpsMapApp(
    state: CityFictorUiState,
    onSetWaypoint: (WaypointTarget?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                MinimapCanvasCard(
                    snapshot = state.minimap,
                    activeWaypoint = state.activeWaypoint,
                    widthDp = 340.dp,
                    heightDp = 210.dp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Posisi: ${state.zoneName}  •  Garis kuning menunjukkan arah tujuan GPS aktif.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pilih Tujuan GPS", style = MaterialTheme.typography.titleSmall)
                if (state.activeWaypoint != null) {
                    OutlinedButton(onClick = { onSetWaypoint(null) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("Hapus Rute", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        items(GameCatalog.waypoints, key = { it.id }) { wp ->
            val selected = state.activeWaypoint?.id == wp.id
            val dist = distanceToWaypointMeters(state.minimap, wp)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().clickable { onSetWaypoint(wp) }.testTag("gps_wp_${wp.id}")
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Navigation, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text(wp.label, style = MaterialTheme.typography.titleSmall)
                    }
                    Text("${dist}m", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun NpcMessagesApp(
    state: CityFictorUiState,
    onReplyMessage: (NpcMessageSpec, MessageReply) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(GameCatalog.npcMessages, key = { it.id }) { msg ->
            val replied = msg.id in state.repliedMessages
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, accentColor(msg.accentHex).copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(msg.senderName, style = MaterialTheme.typography.titleSmall, color = accentColor(msg.accentHex))
                            Text(msg.senderRole, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(msg.timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(msg.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    if (replied) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF2EC770), modifier = Modifier.size(14.dp))
                            Text("Sudah dibalas", style = MaterialTheme.typography.labelSmall, color = Color(0xFF2EC770))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            msg.replies.forEach { reply ->
                                OutlinedButton(
                                    onClick = { onReplyMessage(msg, reply) },
                                    modifier = Modifier.fillMaxWidth().testTag("msg_reply_${reply.id}"),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(reply.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MissionsEventsApp(
    state: CityFictorUiState,
    onClaimMission: (MissionSpec) -> Unit,
    onClaimEvent: (EventSpec) -> Unit,
    onSetWaypoint: (WaypointTarget?) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Event Aktif", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary) }
        items(GameCatalog.events, key = { it.id }) { ev ->
            val claimed = ev.id in state.claimedEvents
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, accentColor(ev.accentHex).copy(alpha = 0.55f))) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(ev.title, style = MaterialTheme.typography.titleSmall)
                        Text(ev.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${formatIdr(ev.rewardIdr)} • ${formatUsd(ev.rewardUsd)} • ${formatBc(ev.rewardBc)}", style = MaterialTheme.typography.labelSmall, color = accentColor(ev.accentHex))
                    }
                    Button(onClick = { onClaimEvent(ev) }, enabled = !claimed, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp), modifier = Modifier.testTag("claim_event_${ev.id}")) {
                        Text(if (claimed) "Diklaim" else "Klaim", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Misi Cerita (${state.completedMissions.size}/${GameCatalog.missions.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        items(GameCatalog.missions, key = { it.id }) { mission ->
            val done = mission.id in state.completedMissions
            val claimed = mission.id in state.claimedMissions
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (done && !claimed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bab ${mission.chapter} • ${mission.title}", style = MaterialTheme.typography.titleSmall)
                            Text(mission.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (done) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF2EC770), modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${mission.zoneHint} • +${formatIdr(mission.rewardIdr)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (mission.targetX != null && mission.targetZ != null && !done) {
                                OutlinedButton(
                                    onClick = { onSetWaypoint(WaypointTarget(mission.id, mission.title, mission.targetX, mission.targetZ)) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) { Text("GPS", style = MaterialTheme.typography.labelSmall) }
                            }
                            Button(
                                onClick = { onClaimMission(mission) },
                                enabled = done && !claimed,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("claim_mission_${mission.id}")
                            ) {
                                Text(when { claimed -> "Selesai"; done -> "Klaim"; else -> "Belum" }, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LegalAssetGuideApp(
    state: CityFictorUiState,
    onToggleLegalItem: (String) -> Unit,
    onPickLegalFile: () -> Unit,
    onClearInspection: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(
                        text = "City-Fictor langsung dapat dimainkan tanpa alat crack atau Unity. Halaman ini memandu penataan aset pribadi yang kamu miliki secara sah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item {
            Text("Pemeriksa Metadata Berkas Pribadi (SAF)", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onPickLegalFile,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("legal_pick_file_button")
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pilih Berkas Pribadi (PNG / WAV / OBJ / GLB)")
            }
        }

        item {
            when (val insp = state.localFileInspectState) {
                LocalFileInspectState.Idle -> {
                    Text(
                        "Tanpa izin penyimpanan luas dan tidak melakukan dekompilasi.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LocalFileInspectState.Scanning -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Membaca metadata berkas...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is LocalFileInspectState.Error -> {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(insp.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                            IconButton(onClick = onClearInspection) { Icon(Icons.Rounded.Close, contentDescription = "Tutup") }
                        }
                    }
                }
                is LocalFileInspectState.Success -> {
                    val f = insp.file
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh, border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(f.detectedFormat, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                IconButton(onClick = onClearInspection) { Icon(Icons.Rounded.Close, contentDescription = "Hapus") }
                            }
                            Text("Nama: ${f.fileName}", style = MaterialTheme.typography.bodySmall)
                            Text("Ukuran: ${PersonalAssetInspector.formatBytes(f.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                            if (!f.unityVersion.isNullOrBlank()) {
                                Text("Versi UnityFS: ${f.unityVersion}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            Text("Header: ${f.hexPreview}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item { Text("Checklist Impor Legal", style = MaterialTheme.typography.titleSmall) }
        items(GameCatalog.legalChecklist, key = { it.id }) { item ->
            val checked = item.id in state.legalChecked
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (checked) Color(0xFF2EC770).copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().clickable { onToggleLegalItem(item.id) }.testTag("legal_check_${item.id}")
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (checked) Color(0xFF2EC770) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun PhoneSettingsApp(
    state: CityFictorUiState,
    onSetTimeOfDay: (TimeOfDayPreset) -> Unit,
    onSetWeather: (WeatherPreset) -> Unit,
    onResetPlayer: () -> Unit,
    onResetProgress: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Waktu & Pencahayaan Shader 3D", style = MaterialTheme.typography.titleSmall)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeOfDayPreset.entries.forEach { preset ->
                val icon = when (preset) {
                    TimeOfDayPreset.DAY -> Icons.Rounded.LightMode
                    TimeOfDayPreset.SUNSET -> Icons.Rounded.WbTwilight
                    TimeOfDayPreset.NIGHT -> Icons.Rounded.DarkMode
                }
                FilterChip(
                    selected = state.timeOfDay == preset,
                    onClick = { onSetTimeOfDay(preset) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(preset.label) },
                    modifier = Modifier.weight(1f).testTag("shader_time_${preset.name.lowercase()}")
                )
            }
        }

        Text("Cuaca Dinamis & Efek Basah", style = MaterialTheme.typography.titleSmall)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WeatherPreset.entries.forEach { preset ->
                val icon = when (preset) {
                    WeatherPreset.SUNNY -> Icons.Rounded.WbSunny
                    WeatherPreset.CLOUDY -> Icons.Rounded.Cloud
                    WeatherPreset.RAIN -> Icons.Rounded.WaterDrop
                }
                FilterChip(
                    selected = state.weather == preset,
                    onClick = { onSetWeather(preset) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(preset.label) },
                    modifier = Modifier.weight(1f).testTag("shader_weather_${preset.name.lowercase()}")
                )
            }
        }

        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Konfigurasi CityFictorSetup", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text("• Eksterior (Desa/Kota), Kafe Desa & City Mart", style = MaterialTheme.typography.bodySmall)
                Text("• Kendaraan bisa dikendarai + Hujan & Bayangan Dinamis", style = MaterialTheme.typography.bodySmall)
                Text("• Target APK: City-Fictor.apk", style = MaterialTheme.typography.bodySmall)
            }
        }

        OutlinedButton(onClick = onResetPlayer, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_reset_pos")) {
            Text("Kembalikan Posisi Karakter & Mobil")
        }
        OutlinedButton(onClick = onResetProgress, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_reset_all")) {
            Text("Reset Seluruh Progres Game", color = MaterialTheme.colorScheme.error)
        }
    }
}
