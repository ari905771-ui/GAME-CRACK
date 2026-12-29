package com.aistudio.gamecrack.ui.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.gamecrack.game.CityFictorUiState
import com.aistudio.gamecrack.game.CityWorldConfig
import com.aistudio.gamecrack.game.MapMergeMode
import com.aistudio.gamecrack.game.WorldBuilderCatalog
import com.aistudio.gamecrack.game.WorldObjectType
import com.aistudio.gamecrack.game.WorldPresetSpec
import java.util.Locale

@Suppress("DEPRECATION")
@Composable
fun WorldStudioSheet(
    state: CityFictorUiState,
    onClose: () -> Unit,
    onSelectType: (WorldObjectType) -> Unit,
    onSetScale: (Float) -> Unit,
    onRotateGhost: (Float) -> Unit,
    onSelectColor: (Long) -> Unit,
    onPlaceObject: () -> Unit,
    onMergeNearby: () -> Unit,
    onDuplicateLast: () -> Unit,
    onUndoLast: () -> Unit,
    onClearObjects: () -> Unit,
    onUpdateConfig: ((CityWorldConfig) -> CityWorldConfig) -> Unit,
    onApplyPreset: (WorldPresetSpec) -> Unit,
    onGenerateSmartCity: () -> Unit,
    onResetWorld: () -> Unit,
    onExportBlueprint: () -> String,
    onDraftChange: (String) -> Unit,
    onImportBlueprint: (String) -> Unit,
    onUploadCityFile: () -> Unit,
    onExportCityFile: () -> Unit,
    onImportExternal3d: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current

    Surface(
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .heightIn(max = 328.dp),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact Studio Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f))
                    .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Column {
                        Text("Studio Kota 3D", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "${state.placedObjects.size}/${WorldBuilderCatalog.MAX_PLACED_OBJECTS} objek • ${state.worldConfig.mergeMode.label} • ${String.format(Locale.US, "%.2fx", state.worldConfig.cityScale)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onUndoLast, modifier = Modifier.testTag("studio_undo_button")) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Urungkan objek terakhir", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("studio_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup Studio", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            TabRow(
                selectedTabIndex = activeTab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Objek & Gabung", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("studio_tab_objects")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Ukuran & Isi", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("studio_tab_size")
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text("Preset & Kode", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("studio_tab_presets")
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (activeTab) {
                    0 -> ObjectsAndMergeTab(
                        state = state,
                        onSelectType = onSelectType,
                        onSetScale = onSetScale,
                        onRotateGhost = onRotateGhost,
                        onSelectColor = onSelectColor,
                        onPlaceObject = onPlaceObject,
                        onMergeNearby = onMergeNearby,
                        onDuplicateLast = onDuplicateLast
                    )
                    1 -> WorldSizeAndContentTab(
                        config = state.worldConfig,
                        onUpdateConfig = onUpdateConfig
                    )
                    else -> PresetsAndBlueprintTab(
                        draft = state.blueprintCodeDraft,
                        autoSaveLabel = state.lastAutoSaveLabel,
                        importedAssetName = state.importedExternalAssetName,
                        importedAssetSummary = state.importedExternalAssetSummary,
                        onApplyPreset = onApplyPreset,
                        onGenerateSmartCity = onGenerateSmartCity,
                        onResetWorld = onResetWorld,
                        onClearObjects = onClearObjects,
                        onUploadCityFile = onUploadCityFile,
                        onExportCityFile = onExportCityFile,
                        onImportExternal3d = onImportExternal3d,
                        onCopyCode = {
                            val json = onExportBlueprint()
                            clipboard.setText(AnnotatedString(json))
                            onDraftChange(json)
                        },
                        onPasteFromClipboard = {
                            clipboard.getText()?.text?.let { onDraftChange(it) }
                        },
                        onDraftChange = onDraftChange,
                        onImportBlueprint = { onImportBlueprint(state.blueprintCodeDraft) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ObjectsAndMergeTab(
    state: CityFictorUiState,
    onSelectType: (WorldObjectType) -> Unit,
    onSetScale: (Float) -> Unit,
    onRotateGhost: (Float) -> Unit,
    onSelectColor: (Long) -> Unit,
    onPlaceObject: () -> Unit,
    onMergeNearby: () -> Unit,
    onDuplicateLast: () -> Unit
) {
    // Horizontal scrollable object palette (single + compound presets)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WorldBuilderCatalog.placeableTypes.forEach { type ->
            val selected = state.selectedBuildType == type
            Surface(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onSelectType(type) }
                    .testTag("studio_type_${type.name.lowercase()}"),
                shape = MaterialTheme.shapes.small,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                else if (type.isCompound) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary
                    else if (type.isCompound) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = type.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (type.isCompound) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // Color swatches + quick rotate
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WorldBuilderCatalog.paletteColors.forEach { (_, hex) ->
                val isSelected = state.selectedBuildColorHex == hex
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelectColor(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(hex),
                        border = BorderStroke(if (isSelected) 2.5.dp else 1.dp, if (isSelected) Color.White else Color.Black.copy(alpha = 0.4f)),
                        modifier = Modifier.size(26.dp)
                    ) {
                        if (isSelected) Box(contentAlignment = Alignment.Center) { Text("✓", style = MaterialTheme.typography.labelSmall, color = Color.Black) }
                        else Box {}
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        OutlinedButton(
            onClick = { onRotateGhost(45f) },
            modifier = Modifier.height(48.dp).testTag("studio_rotate_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("${state.selectedBuildYawDeg.toInt()}°", style = MaterialTheme.typography.labelMedium)
        }
    }

    // Object Scale slider
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text("Skala", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(46.dp))
        Slider(
            value = state.selectedBuildScale,
            onValueChange = onSetScale,
            valueRange = 0.5f..2.5f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
        )
        Text(String.format(Locale.US, "%.1fx", state.selectedBuildScale), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(40.dp))
    }

    // Action Buttons: Place / Merge Nearby / Duplicate
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(
            onClick = onPlaceObject,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
            modifier = Modifier.weight(1.2f).height(48.dp).testTag("studio_place_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Pasang", maxLines = 1)
        }
        Button(
            onClick = onMergeNearby,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
            modifier = Modifier.weight(1.2f).height(48.dp).testTag("studio_merge_button")
        ) {
            Icon(Icons.Rounded.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Gabung", maxLines = 1)
        }
        OutlinedButton(
            onClick = onDuplicateLast,
            modifier = Modifier.weight(0.8f).height(48.dp).testTag("studio_duplicate_button")
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplikasi model terakhir", modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun WorldSizeAndContentTab(
    config: CityWorldConfig,
    onUpdateConfig: ((CityWorldConfig) -> CityWorldConfig) -> Unit
) {
    // Merge Mode chips (Hybrid / Mega City / Green Village)
    Text("Mode Gabungan Wilayah", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MapMergeMode.entries.forEach { mode ->
            val selected = config.mergeMode == mode
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onUpdateConfig { it.copy(mergeMode = mode) } }
                    .testTag("studio_mode_${mode.name.lowercase()}"),
                shape = MaterialTheme.shapes.small,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(mode.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    LabeledSliderRow(
        label = "Ukuran Map",
        value = config.cityScale,
        range = 0.75f..1.80f,
        valueText = String.format(Locale.US, "%.2fx", config.cityScale),
        onChange = { v -> onUpdateConfig { it.copy(cityScale = v) } }
    )
    LabeledSliderRow(
        label = "Tinggi Gedung",
        value = config.buildingHeightScale,
        range = 0.50f..2.20f,
        valueText = String.format(Locale.US, "%.2fx", config.buildingHeightScale),
        onChange = { v -> onUpdateConfig { it.copy(buildingHeightScale = v) } }
    )
    LabeledSliderRow(
        label = "Pohon Desa",
        value = config.treeDensity,
        range = 0.30f..1.80f,
        valueText = "${(config.treeDensity * 100).toInt()}%",
        onChange = { v -> onUpdateConfig { it.copy(treeDensity = v) } }
    )
    LabeledSliderRow(
        label = "Lalu Lintas",
        value = config.trafficCount.toFloat(),
        range = 0f..8f,
        valueText = "${config.trafficCount} mobil",
        onChange = { v -> onUpdateConfig { it.copy(trafficCount = v.toInt().coerceIn(0, 8)) } }
    )
}

@Composable
private fun LabeledSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(84.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
        )
        Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(56.dp))
    }
}

@Composable
private fun PresetsAndBlueprintTab(
    draft: String,
    autoSaveLabel: String,
    importedAssetName: String?,
    importedAssetSummary: String?,
    onApplyPreset: (WorldPresetSpec) -> Unit,
    onGenerateSmartCity: () -> Unit,
    onResetWorld: () -> Unit,
    onClearObjects: () -> Unit,
    onUploadCityFile: () -> Unit,
    onExportCityFile: () -> Unit,
    onImportExternal3d: () -> Unit,
    onCopyCode: () -> Unit,
    onPasteFromClipboard: () -> Unit,
    onDraftChange: (String) -> Unit,
    onImportBlueprint: () -> Unit
) {
    Button(
        onClick = onGenerateSmartCity,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("studio_smart_generate_button")
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Bangun Kota Otomatis (Prosedural)")
    }

    // Upload / Export city JSON + external 3D asset (.OBJ/.GLB/.GLTF/Texture)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
            onClick = onUploadCityFile,
            modifier = Modifier.weight(1f).height(46.dp).testTag("studio_upload_city_button")
        ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Upload Kota", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onExportCityFile,
            modifier = Modifier.weight(1f).height(46.dp).testTag("studio_export_city_button")
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Simpan Kota", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    Button(
        onClick = onImportExternal3d,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("studio_import_external_3d_button")
    ) {
        Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Impor .OBJ / .GLB / .GLTF / Tekstur", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    if (importedAssetName != null || autoSaveLabel.isNotBlank()) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Status: $autoSaveLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (importedAssetName != null) {
                    Text(
                        text = "Model aktif: $importedAssetName",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    importedAssetSummary?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }

    // One-tap map presets
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        WorldBuilderCatalog.presets.forEach { preset ->
            Surface(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onApplyPreset(preset) }
                    .testTag("studio_preset_${preset.id}"),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text(preset.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    // Portable JSON blueprint export/import
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = onCopyCode, modifier = Modifier.weight(1f).height(44.dp)) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Salin Kode", maxLines = 1)
        }
        OutlinedButton(onClick = onPasteFromClipboard, modifier = Modifier.weight(1f).height(44.dp)) {
            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tempel", maxLines = 1)
        }
    }
    OutlinedTextField(
        value = draft,
        onValueChange = onDraftChange,
        placeholder = { Text("Tempel kode JSON blueprint kota di sini…", style = MaterialTheme.typography.labelSmall) },
        modifier = Modifier.fillMaxWidth(),
        maxLines = 2
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(
            onClick = onImportBlueprint,
            enabled = draft.isNotBlank(),
            modifier = Modifier.weight(1f).height(44.dp)
        ) { Text("Muat Blueprint") }
        OutlinedButton(onClick = onClearObjects, modifier = Modifier.height(44.dp)) {
            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Bersihkan objek", modifier = Modifier.size(17.dp))
        }
        OutlinedButton(onClick = onResetWorld, modifier = Modifier.height(44.dp)) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset map standar", modifier = Modifier.size(17.dp))
        }
    }
}
