package com.aistudio.gamecrack.game

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.random.Random

data class CityFictorUiState(
    val isPlaying: Boolean = false,
    val isPhoneOpen: Boolean = false,
    val isTransitioningScene: Boolean = false,
    val currentPhoneApp: PhoneApp = PhoneApp.HOME,
    val zoneName: String = "Zona Desa",
    val sceneMode: SceneMode = SceneMode.EXTERIOR,
    val isDriving: Boolean = false,
    val activeVehicleMode: VehicleMode = VehicleMode.NONE,
    val isNearCar: Boolean = false,
    val isNearBike: Boolean = false,
    val nearestPortalLabel: String? = null,
    val nearestNpcName: String? = null,
    val activeDialogueNpc: String? = null,
    val activeDialogueText: String? = null,
    val wallet: WalletState = WalletState(),
    val transactions: List<WalletTransaction> = emptyList(),
    val markets: List<MarketAsset> = GameCatalog.initialMarketAssets,
    val holdings: Map<String, Holding> = emptyMap(),
    val ownedItems: Set<String> = setOf("skin_default", "visor_cyan", "car_cyan"),
    val equippedSkin: String = "skin_default",
    val equippedHeadgear: String = "head_none",
    val equippedVisor: String = "visor_cyan",
    val equippedCarPaint: String = "car_cyan",
    val droneEnabled: Boolean = false,
    val completedMissions: Set<String> = emptySet(),
    val claimedMissions: Set<String> = emptySet(),
    val claimedEvents: Set<String> = emptySet(),
    val readMessages: Set<String> = emptySet(),
    val repliedMessages: Set<String> = emptySet(),
    val legalChecked: Set<String> = emptySet(),
    val timeOfDay: TimeOfDayPreset = TimeOfDayPreset.DAY,
    val weather: WeatherPreset = WeatherPreset.SUNNY,
    val activeWaypoint: WaypointTarget? = GameCatalog.waypoints.firstOrNull(),
    val minimap: MinimapSnapshot = MinimapSnapshot(),
    val projectedMarkers: List<ProjectedMarker> = emptyList(),
    val browserQuery: String = "",
    val localFileInspectState: LocalFileInspectState = LocalFileInspectState.Idle,
    val isStudioOpen: Boolean = false,
    val worldConfig: CityWorldConfig = CityWorldConfig(),
    val placedObjects: List<PlacedWorldObject> = emptyList(),
    val selectedBuildType: WorldObjectType = WorldObjectType.HOUSE,
    val selectedBuildScale: Float = 1.0f,
    val selectedBuildYawDeg: Float = 0.0f,
    val selectedBuildColorHex: Long = 0xFF00D4B4,
    val blueprintCodeDraft: String = "",
    val characterProfile: CustomCharacterProfile = CustomCharacterProfile(),
    val lastAvatarDominantHex: Long? = null,
    val isSoundEnabled: Boolean = true,
    val lastAutoSaveLabel: String = "Auto-Save aktif",
    val importedExternalAssetName: String? = null,
    val importedExternalAssetSummary: String? = null,
    val toastMessage: String? = null
) {
    val unclaimedMissionsCount: Int
        get() = completedMissions.count { it !in claimedMissions }

    val unclaimedEventsCount: Int
        get() = GameCatalog.events.count { it.id !in claimedEvents }

    val unreadMessagesCount: Int
        get() = GameCatalog.npcMessages.count { it.id !in readMessages }

    val phoneBadgeCount: Int
        get() = unclaimedMissionsCount + unclaimedEventsCount + unreadMessagesCount
}

class CityFictorViewModel(application: Application) : AndroidViewModel(application) {

    val setup = CityFictorSetup()
    val audioEngine = GameAudioEngine(setup)
    private val repository = CityFictorRepository(application)
    private val assetInspector = PersonalAssetInspector(application)
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

    private val _uiState = MutableStateFlow(CityFictorUiState())
    val uiState: StateFlow<CityFictorUiState> = _uiState.asStateFlow()

    private var txSeq = 1L

    init {
        setup.onBridgeVisited = { completeMissionSilent("m_bridge") }
        setup.onPlazaVisited = { completeMissionSilent("m_plaza") }
        setup.onDriveStarted = { completeMissionSilent("m_drive") }
        setup.onSceneEntered = { mode ->
            when (mode) {
                SceneMode.INTERIOR_CAFE -> completeMissionSilent("m_cafe")
                SceneMode.INTERIOR_MART -> completeMissionSilent("m_mart")
                SceneMode.EXTERIOR -> Unit
            }
        }

        viewModelScope.launch {
            val saved = repository.load()
            val savedWorld = saved.worldBlueprintJson?.let { json ->
                CityBlueprintCodec.decode(json).getOrNull()
            }
            // First launch: load the bundled 147-object full-city blueprint.
            // A valid player-saved blueprint always takes priority over the default map.
            val bundledWorld = if (savedWorld == null) {
                runCatching {
                    getApplication<Application>().assets.open("maps/full_city_147.json")
                        .bufferedReader().use { reader ->
                            CityBlueprintCodec.decode(reader.readText()).getOrNull()
                        }
                }.getOrNull()
            } else null
            val decodedWorld = savedWorld ?: bundledWorld
            val decodedProfile = saved.characterProfileJson?.let { json ->
                CharacterProfileCodec.decode(json, saved.avatarFilePath).getOrNull()
            } ?: CustomCharacterProfile(avatarFilePath = saved.avatarFilePath)

            _uiState.update {
                it.copy(
                    wallet = saved.wallet,
                    ownedItems = saved.ownedItems,
                    equippedSkin = saved.equippedSkin,
                    equippedHeadgear = saved.equippedHeadgear,
                    equippedVisor = saved.equippedVisor,
                    equippedCarPaint = saved.equippedCarPaint,
                    completedMissions = saved.completedMissions,
                    claimedMissions = saved.claimedMissions,
                    claimedEvents = saved.claimedEvents,
                    readMessages = saved.readMessages,
                    repliedMessages = saved.repliedMessages,
                    legalChecked = saved.legalChecked,
                    droneEnabled = saved.droneEnabled,
                    timeOfDay = saved.timeOfDay,
                    weather = saved.weather,
                    holdings = saved.holdings,
                    worldConfig = decodedWorld?.first ?: CityWorldConfig(),
                    placedObjects = decodedWorld?.second ?: emptyList(),
                    characterProfile = decodedProfile,
                    isSoundEnabled = saved.soundEnabled,
                    lastAutoSaveLabel = "Data dimuat"
                )
            }
            audioEngine.isEnabled = saved.soundEnabled
            syncSetupFromState()
            setup.restorePositions(
                px = saved.savedPlayerX,
                pz = saved.savedPlayerZ,
                cx = saved.savedCarX,
                cz = saved.savedCarZ,
                bx = saved.savedBikeX,
                bz = saved.savedBikeZ
            )
            // Restore saved custom .OBJ mesh if previously imported
            ExternalAssetLoader.loadSavedObjIfPresent(getApplication())?.let { savedObj ->
                if (savedObj.meshVertices != null) {
                    setup.customObjVertices = savedObj.meshVertices
                    setup.customObjName = savedObj.fileName
                    setup.customObjVersion += 1
                    _uiState.update {
                        it.copy(
                            importedExternalAssetName = savedObj.fileName,
                            importedExternalAssetSummary = savedObj.summary
                        )
                    }
                }
            }
            audioEngine.start()
        }

        // Poll HUD & minimap state at ~8 Hz
        viewModelScope.launch {
            while (isActive) {
                delay(125L)
                _uiState.update { s ->
                    s.copy(
                        zoneName = setup.currentZoneName,
                        sceneMode = setup.sceneMode,
                        isDriving = setup.isDriving,
                        activeVehicleMode = setup.activeVehicleMode,
                        isNearCar = setup.isNearCar,
                        isNearBike = setup.isNearBike,
                        nearestPortalLabel = setup.nearestPortal?.label,
                        nearestNpcName = setup.nearestNpcName,
                        minimap = setup.snapshotMinimap()
                    )
                }
            }
        }

        // Periodic Auto-Save every 6 seconds while playing
        viewModelScope.launch {
            while (isActive) {
                delay(6_000L)
                if (_uiState.value.isPlaying) {
                    persist(silentAutoSave = true)
                }
            }
        }

        // Live OHLC candlestick market ticks every 2.2s
        viewModelScope.launch {
            while (isActive) {
                delay(2_200L)
                _uiState.update { s ->
                    val updated = s.markets.map { asset ->
                        val volatility = when (asset.id) {
                            "bc_usd" -> 0.032
                            "gld_usd" -> 0.014
                            else -> 0.020
                        }
                        val open = asset.currentPrice
                        val deltaRatio = (Random.nextDouble() - 0.485) * volatility
                        val minP = asset.basePrice * 0.55
                        val maxP = asset.basePrice * 1.85
                        val close = (open * (1.0 + deltaRatio)).coerceIn(minP, maxP)
                        val wickSpread = Random.nextDouble(0.004, 0.014)
                        val high = maxOf(open, close) * (1.0 + wickSpread)
                        val low = minOf(open, close) * (1.0 - wickSpread)
                        val nextCandle = CandlePoint(open = open, high = high, low = low, close = close)
                        asset.copy(
                            previousPrice = open,
                            currentPrice = close,
                            candles = (asset.candles.takeLast(17) + nextCandle)
                        )
                    }
                    s.copy(markets = updated)
                }
            }
        }
    }

    fun startPlaying() {
        setup.previewOrbitMode = false
        _uiState.update { it.copy(isPlaying = true) }
    }

    fun returnToTitle() {
        setup.previewOrbitMode = true
        setup.isPhoneRaised = false
        setup.SetJoystick(0f, 0f)
        setup.SetDriveControls(0f, 0f)
        _uiState.update { it.copy(isPlaying = false, isPhoneOpen = false) }
    }

    fun onMarkersUpdated(markers: List<ProjectedMarker>) {
        _uiState.update { it.copy(projectedMarkers = markers) }
    }

    fun openPhone(app: PhoneApp = PhoneApp.HOME) {
        setup.isPhoneRaised = true
        setup.buildModeActive = false
        setup.SetJoystick(0f, 0f)
        setup.SetDriveControls(0f, 0f)
        _uiState.update { it.copy(isPhoneOpen = true, isStudioOpen = false, currentPhoneApp = app) }
        if (app == PhoneApp.MESSAGES) markAllMessagesRead()
    }

    fun closePhone() {
        setup.isPhoneRaised = false
        _uiState.update { it.copy(isPhoneOpen = false) }
    }

    fun selectPhoneApp(app: PhoneApp) {
        _uiState.update { it.copy(currentPhoneApp = app) }
        if (app == PhoneApp.MESSAGES) markAllMessagesRead()
    }

    // --- Studio Kota 3D (Procedural Map Merger & Custom Builder) ---

    fun toggleStudioOpen() {
        val next = !_uiState.value.isStudioOpen
        if (next && setup.sceneMode != SceneMode.EXTERIOR) {
            showToast("Keluar ke luar ruangan dulu untuk membuka Studio Kota 3D.")
            return
        }
        setup.isPhoneRaised = false
        setup.buildModeActive = next
        _uiState.update { it.copy(isStudioOpen = next, isPhoneOpen = false) }
        if (next) {
            syncSetupFromState()
            showToast("Studio Kota 3D aktif! Geser karakter untuk memilih titik pasang.")
        }
    }

    fun openStudioFromPhone() {
        if (setup.sceneMode != SceneMode.EXTERIOR) {
            showToast("Keluar dari bangunan terlebih dahulu untuk mengedit map 3D.")
            return
        }
        setup.isPhoneRaised = false
        setup.buildModeActive = true
        _uiState.update { it.copy(isPhoneOpen = false, isStudioOpen = true) }
        syncSetupFromState()
    }

    fun closeStudio() {
        setup.buildModeActive = false
        _uiState.update { it.copy(isStudioOpen = false) }
    }

    fun selectBuildType(type: WorldObjectType) {
        _uiState.update { it.copy(selectedBuildType = type) }
        syncSetupFromState()
    }

    fun setBuildScale(scale: Float) {
        _uiState.update { it.copy(selectedBuildScale = scale.coerceIn(0.5f, 2.5f)) }
        syncSetupFromState()
    }

    fun rotateBuildGhost(deltaDeg: Float) {
        _uiState.update { s -> s.copy(selectedBuildYawDeg = (s.selectedBuildYawDeg + deltaDeg + 360f) % 360f) }
        syncSetupFromState()
    }

    fun selectBuildColor(hex: Long) {
        _uiState.update { it.copy(selectedBuildColorHex = hex) }
        syncSetupFromState()
    }

    fun updateWorldConfig(transform: (CityWorldConfig) -> CityWorldConfig) {
        _uiState.update { s -> s.copy(worldConfig = transform(s.worldConfig)) }
        syncSetupFromState()
        persist()
    }

    fun applyWorldPreset(preset: WorldPresetSpec) {
        val nextObjects = if (preset.starterObjects.isNotEmpty()) {
            preset.starterObjects.map { obj ->
                if (obj.type.isCompound && obj.parts.isEmpty()) {
                    obj.copy(parts = WorldBuilderCatalog.expandPresetParts(obj.type, obj.colorHex))
                } else obj
            }
        } else {
            emptyList()
        }
        _uiState.update {
            it.copy(
                worldConfig = preset.config,
                placedObjects = nextObjects
            )
        }
        syncSetupFromState()
        persist()
        showToast("Preset diterapkan: ${preset.title}")
    }

    fun generateSmartRandomCity() {
        val (cfg, objs) = ProceduralCityGenerator.generateSmartLayout(_uiState.value.worldConfig, count = 10)
        _uiState.update { it.copy(worldConfig = cfg, placedObjects = objs) }
        syncSetupFromState()
        persist()
        showToast("Kota baru dibuat otomatis! (${cfg.mergeMode.label}, ${cfg.cityScale}x)")
    }

    fun placeObjectAtGhost() {
        val s = _uiState.value
        if (s.placedObjects.size >= WorldBuilderCatalog.MAX_PLACED_OBJECTS) {
            showToast("Batas maksimal ${WorldBuilderCatalog.MAX_PLACED_OBJECTS} objek tercapai.")
            return
        }
        val (gx, gz) = setup.buildGhostPosition()
        val id = "obj_${System.currentTimeMillis()}_${s.placedObjects.size}"
        val parts = if (s.selectedBuildType.isCompound) {
            WorldBuilderCatalog.expandPresetParts(s.selectedBuildType, s.selectedBuildColorHex)
        } else emptyList()
        val newObj = PlacedWorldObject(
            id = id,
            type = s.selectedBuildType,
            name = "${s.selectedBuildType.label} #${s.placedObjects.size + 1}",
            x = gx,
            z = gz,
            yawDeg = s.selectedBuildYawDeg,
            scale = s.selectedBuildScale,
            colorHex = s.selectedBuildColorHex,
            parts = parts
        )
        _uiState.update { it.copy(placedObjects = it.placedObjects + newObj) }
        syncSetupFromState()
        persist()
        showToast("${newObj.type.label} dipasang di map!")
    }

    fun mergeNearbyPlacedObjects() {
        val s = _uiState.value
        val (gx, gz) = setup.buildGhostPosition()
        val merged = ProceduralCityGenerator.mergeNearbyObjects(
            objects = s.placedObjects,
            centerX = gx,
            centerZ = gz,
            radius = 12.0f,
            newId = "grp_${System.currentTimeMillis()}"
        ) ?: ProceduralCityGenerator.mergeNearbyObjects(
            objects = s.placedObjects,
            centerX = setup.playerX,
            centerZ = setup.playerZ,
            radius = 60.0f,
            newId = "grp_${System.currentTimeMillis()}"
        )
        if (merged == null) {
            showToast("Pasang minimal 2 objek dulu untuk digabung jadi 1 model.")
            return
        }
        _uiState.update { it.copy(placedObjects = merged.first) }
        syncSetupFromState()
        persist()
        showToast("Berhasil digabung: ${merged.second.name}!")
    }

    fun duplicateLastObject() {
        val s = _uiState.value
        val last = s.placedObjects.lastOrNull() ?: run {
            showToast("Belum ada objek untuk diduplikasi.")
            return
        }
        if (s.placedObjects.size >= WorldBuilderCatalog.MAX_PLACED_OBJECTS) {
            showToast("Batas maksimal objek tercapai.")
            return
        }
        val (gx, gz) = setup.buildGhostPosition()
        val copy = last.copy(
            id = "dup_${System.currentTimeMillis()}",
            name = "${last.name} (Salin)",
            x = gx,
            z = gz
        )
        _uiState.update { it.copy(placedObjects = it.placedObjects + copy) }
        syncSetupFromState()
        persist()
        showToast("Model diduplikasi di depan karakter!")
    }

    fun undoLastObject() {
        val s = _uiState.value
        if (s.placedObjects.isEmpty()) return
        val removed = s.placedObjects.last()
        _uiState.update { it.copy(placedObjects = it.placedObjects.dropLast(1)) }
        syncSetupFromState()
        persist()
        showToast("Dihapus: ${removed.name}")
    }

    fun clearPlacedObjects() {
        _uiState.update { it.copy(placedObjects = emptyList()) }
        syncSetupFromState()
        persist()
        showToast("Semua objek tambahan dibersihkan.")
    }

    fun resetWorldToDefault() {
        _uiState.update { it.copy(worldConfig = CityWorldConfig(), placedObjects = emptyList()) }
        syncSetupFromState()
        persist()
        showToast("Map dikembalikan ke pengaturan standar.")
    }

    fun updateBlueprintDraft(raw: String) {
        _uiState.update { it.copy(blueprintCodeDraft = raw) }
    }

    fun currentBlueprintJson(): String {
        val s = _uiState.value
        return CityBlueprintCodec.encode(s.worldConfig, s.placedObjects)
    }

    fun importBlueprintJson(raw: String) {
        CityBlueprintCodec.decode(raw)
            .onSuccess { (cfg, objs) ->
                _uiState.update {
                    it.copy(worldConfig = cfg, placedObjects = objs, blueprintCodeDraft = "")
                }
                syncSetupFromState()
                persist()
                showToast("Blueprint dimuat! (${objs.size} objek, ${cfg.mergeMode.label})")
            }
            .onFailure { err ->
                showToast(err.message ?: "Kode blueprint tidak valid.")
            }
    }

    fun toggleSound() {
        val next = !_uiState.value.isSoundEnabled
        audioEngine.isEnabled = next
        _uiState.update { it.copy(isSoundEnabled = next) }
        persist()
        showToast(if (next) "Suara dunia aktif (burung, sungai, motor, mobil)." else "Suara dimatikan.")
    }

    fun jumpWithSound() {
        setup.Jump()
        audioEngine.playJump()
    }

    fun enterVehicle() {
        if (setup.EnterVehicle()) {
            audioEngine.playPortal()
            showToast("Masuk mobil! Nikmati suara mesin & tombol Gas/Rem.")
        }
    }

    fun enterMotorbike() {
        if (setup.EnterMotorbike()) {
            audioEngine.playHorn(isBike = true)
            showToast("Naik motor sport! Lebih cepat & lincah di kota.")
        }
    }

    fun exitVehicle() {
        val wasBike = setup.activeVehicleMode == VehicleMode.MOTORBIKE
        setup.ExitVehicle()
        showToast(if (wasBike) "Turun dari motor." else "Keluar dari mobil.")
        persist()
    }

    fun triggerHorn() {
        val isBike = setup.activeVehicleMode == VehicleMode.MOTORBIKE
        setup.TriggerHorn()
        audioEngine.playHorn(isBike = isBike)
        showToast(if (isBike) "Tit! Tit! Klakson motor." else "Tin! Tin! Klakson mobil.")
    }

    // --- File Upload & Export: Kota (.json) ---

    fun uploadCityBlueprintFromUri(uri: Uri) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                        it.bufferedReader().readText()
                    } ?: error("Berkas kota tidak dapat dibaca.")
                }.getOrElse { "" }
            }
            if (raw.isBlank()) {
                showToast("Gagal membaca berkas kota.")
                return@launch
            }
            importBlueprintJson(raw)
        }
    }

    fun exportCityBlueprintToUri(uri: Uri) {
        viewModelScope.launch {
            val json = currentBlueprintJson()
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Gagal menyimpan")
                    true
                }.getOrDefault(false)
            }
            if (ok) {
                audioEngine.playCoin()
                showToast("Berkas kota (.json) berhasil diekspor!")
            } else {
                showToast("Gagal mengekspor berkas kota.")
            }
        }
    }

    // --- Upload & Export: Karakter (Foto Avatar + Profil .json) ---

    fun uploadCharacterPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            CharacterProfileCodec.saveAvatarAndSampleColor(getApplication(), uri)
                .onSuccess { (path, dominantHex) ->
                    _uiState.update { s ->
                        s.copy(
                            characterProfile = s.characterProfile.copy(avatarFilePath = path),
                            lastAvatarDominantHex = dominantHex
                        )
                    }
                    audioEngine.playCoin()
                    persist()
                    showToast("Foto karakter terpasang & tersimpan otomatis!")
                }
                .onFailure {
                    showToast("Foto karakter gagal dimuat.")
                }
        }
    }

    fun applyUploadedAvatarColorToJacket() {
        val hex = _uiState.value.lastAvatarDominantHex ?: return
        _uiState.update { s ->
            s.copy(characterProfile = s.characterProfile.copy(jacketHex = hex))
        }
        setup.customJacketOverride = CharacterProfileCodec.hexToFloatArray(hex)
        audioEngine.playBuild()
        persist()
        showToast("Warna jaket 3D disamakan dengan foto karaktermu!")
    }

    fun updateCharacterName(name: String) {
        val clean = name.take(28)
        _uiState.update { s ->
            s.copy(characterProfile = s.characterProfile.copy(displayName = clean))
        }
        persist(silentAutoSave = true)
    }

    fun uploadCharacterProfileFromUri(uri: Uri) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                        it.bufferedReader().readText()
                    } ?: error("Berkas karakter tidak dapat dibaca.")
                }.getOrElse { "" }
            }
            CharacterProfileCodec.decode(raw, _uiState.value.characterProfile.avatarFilePath)
                .onSuccess { profile ->
                    _uiState.update { it.copy(characterProfile = profile) }
                    setup.customJacketOverride = CharacterProfileCodec.hexToFloatArray(profile.jacketHex)
                    setup.customVisorOverride = CharacterProfileCodec.hexToFloatArray(profile.visorHex)
                    setup.customCarOverride = CharacterProfileCodec.hexToFloatArray(profile.carPaintHex)
                    setup.playerHeadgear = profile.headgear
                    audioEngine.playCoin()
                    persist()
                    showToast("Karakter '${profile.displayName}' berhasil dimuat!")
                }
                .onFailure { err ->
                    showToast(err.message ?: "Berkas karakter JSON tidak valid.")
                }
        }
    }

    fun exportCharacterProfileToUri(uri: Uri) {
        viewModelScope.launch {
            val json = CharacterProfileCodec.encode(_uiState.value.characterProfile)
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Gagal")
                    true
                }.getOrDefault(false)
            }
            if (ok) {
                audioEngine.playCoin()
                showToast("Profil karakter (.json) berhasil disimpan!")
            } else {
                showToast("Gagal mengekspor profil karakter.")
            }
        }
    }

    fun importExternalAssetUri(uri: Uri) {
        viewModelScope.launch {
            ExternalAssetLoader.inspectAndLoad(getApplication(), uri)
                .onSuccess { asset ->
                    when (asset.kind) {
                        ExternalFileKind.OBJ_MODEL -> {
                            setup.customObjVertices = asset.meshVertices
                            setup.customObjName = asset.fileName
                            setup.customObjX = (setup.playerX + 3.2f).coerceIn(-setup.mapBoundX + 3f, setup.mapBoundX - 3f)
                            setup.customObjZ = (setup.playerZ - 1.5f).coerceIn(-setup.mapBoundZ + 3f, setup.mapBoundZ - 3f)
                            setup.customObjVersion += 1
                            _uiState.update {
                                it.copy(
                                    importedExternalAssetName = asset.fileName,
                                    importedExternalAssetSummary = asset.summary
                                )
                            }
                            audioEngine.playBuild()
                            persist()
                            showToast("Model 3D '${asset.fileName}' langsung dirender di dekatmu!")
                        }
                        ExternalFileKind.GLB_MODEL -> {
                            val vertices = asset.meshVertices
                            if (vertices != null) {
                                setup.customObjVertices = vertices
                                setup.customObjName = asset.fileName
                                setup.customObjX = (setup.playerX + 3.2f).coerceIn(-setup.mapBoundX + 3f, setup.mapBoundX - 3f)
                                setup.customObjZ = (setup.playerZ - 1.5f).coerceIn(-setup.mapBoundZ + 3f, setup.mapBoundZ - 3f)
                                setup.customObjVersion += 1
                                _uiState.update {
                                    it.copy(importedExternalAssetName = asset.fileName, importedExternalAssetSummary = asset.summary)
                                }
                                audioEngine.playBuild()
                                persist()
                                showToast("Model GLB '${asset.fileName}' berhasil dimasukkan ke dunia 3D.")
                            } else {
                                showToast("GLB belum memiliki geometri yang bisa dirender.")
                            }
                        }
                        ExternalFileKind.GLTF_MODEL -> {
                            _uiState.update {
                                it.copy(importedExternalAssetName = asset.fileName, importedExternalAssetSummary = asset.summary)
                            }
                            showToast("GLTF dikenali. Untuk render otomatis, gunakan GLB mandiri atau sertakan file buffer/teksturnya.")
                        }
                        ExternalFileKind.FBX_MODEL, ExternalFileKind.ZIP_ARCHIVE -> {
                            _uiState.update {
                                it.copy(importedExternalAssetName = asset.fileName, importedExternalAssetSummary = asset.summary)
                            }
                            showToast(asset.summary)
                        }
                        ExternalFileKind.TEXTURE_IMAGE -> {
                            val path = asset.texturePath
                            val hex = asset.dominantColorHex
                            _uiState.update { s ->
                                s.copy(
                                    characterProfile = s.characterProfile.copy(avatarFilePath = path ?: s.characterProfile.avatarFilePath),
                                    lastAvatarDominantHex = hex,
                                    importedExternalAssetName = asset.fileName,
                                    importedExternalAssetSummary = asset.summary
                                )
                            }
                            audioEngine.playCoin()
                            persist()
                            showToast("Tekstur '${asset.fileName}' disimpan & siap diterapkan!")
                        }
                        ExternalFileKind.CITY_JSON -> {
                            asset.rawText?.let { importBlueprintJson(it) }
                        }
                        ExternalFileKind.CHARACTER_JSON -> {
                            asset.rawText?.let { raw ->
                                CharacterProfileCodec.decode(raw, _uiState.value.characterProfile.avatarFilePath)
                                    .onSuccess { profile ->
                                        _uiState.update { it.copy(characterProfile = profile) }
                                        setup.customJacketOverride = CharacterProfileCodec.hexToFloatArray(profile.jacketHex)
                                        setup.customVisorOverride = CharacterProfileCodec.hexToFloatArray(profile.visorHex)
                                        setup.customCarOverride = CharacterProfileCodec.hexToFloatArray(profile.carPaintHex)
                                        setup.playerHeadgear = profile.headgear
                                        audioEngine.playCoin()
                                        persist()
                                        showToast("Karakter '${profile.displayName}' dimuat!")
                                    }
                                    .onFailure { showToast("Profil karakter JSON tidak valid.") }
                            }
                        }
                        ExternalFileKind.OTHER_3D -> {
                            inspectPersonalFile(uri)
                            showToast("Berkas dikenali: ${asset.fileName}")
                        }
                    }
                }
                .onFailure { err ->
                    showToast(err.message ?: "Berkas eksternal gagal dibaca.")
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }

    fun useNearestPortal() {
        viewModelScope.launch {
            _uiState.update { it.copy(isTransitioningScene = true) }
            audioEngine.playPortal()
            delay(200L)
            val entered = setup.UseNearestPortal()
            delay(180L)
            _uiState.update { it.copy(isTransitioningScene = false) }
            if (entered != null) {
                showToast("Memasuki: ${entered.label}")
                persist()
            }
        }
    }

    fun setWaypoint(waypoint: WaypointTarget?) {
        setup.activeWaypoint = waypoint
        _uiState.update { it.copy(activeWaypoint = waypoint) }
        if (waypoint != null) {
            showToast("GPS diarahkan ke: ${waypoint.label}")
        }
    }

    fun cycleTimeOfDay() {
        val all = TimeOfDayPreset.entries
        setTimeOfDay(all[(all.indexOf(_uiState.value.timeOfDay) + 1) % all.size])
    }

    fun setTimeOfDay(preset: TimeOfDayPreset) {
        setup.timeOfDay = preset
        _uiState.update { it.copy(timeOfDay = preset) }
        persist()
        showToast("Waktu shader: ${preset.label}")
    }

    fun cycleWeather() {
        val all = WeatherPreset.entries
        setWeather(all[(all.indexOf(_uiState.value.weather) + 1) % all.size])
    }

    fun setWeather(preset: WeatherPreset) {
        setup.weather = preset
        _uiState.update { it.copy(weather = preset) }
        persist()
        showToast("Cuaca berubah: ${preset.label}")
    }

    fun resetPlayerPosition() {
        setup.ResetPlayer()
        showToast("Posisi karakter & mobil dikembalikan.")
    }

    fun interactWithNearest() {
        val npc = setup.Interact() ?: return
        _uiState.update {
            it.copy(activeDialogueNpc = "${npc.name} • ${npc.role}", activeDialogueText = npc.greeting)
        }
        if (npc.id == "npc_budi") completeMissionSilent("m_budi")
    }

    fun dismissDialogue() {
        _uiState.update { it.copy(activeDialogueNpc = null, activeDialogueText = null) }
    }

    fun dismissToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun updateBrowserQuery(query: String) {
        _uiState.update { it.copy(browserQuery = query) }
    }

    // --- NPC Messages ---

    private fun markAllMessagesRead() {
        val allIds = GameCatalog.npcMessages.map { it.id }.toSet()
        if (_uiState.value.readMessages.containsAll(allIds)) return
        _uiState.update { it.copy(readMessages = allIds) }
        persist()
    }

    fun replyToMessage(message: NpcMessageSpec, reply: MessageReply) {
        val current = _uiState.value
        if (message.id in current.repliedMessages) return
        val newCash = current.wallet.cashIdr + reply.bonusIdr
        _uiState.update {
            it.copy(
                wallet = it.wallet.copy(cashIdr = newCash),
                readMessages = it.readMessages + message.id,
                repliedMessages = it.repliedMessages + message.id,
                transactions = if (reply.bonusIdr > 0L) {
                    prependTx(it.transactions, "Bonus dari ${message.senderName}", "+${formatIdr(reply.bonusIdr)}", true)
                } else it.transactions
            )
        }
        reply.setsWaypointId?.let { wpId ->
            GameCatalog.waypoints.find { it.id == wpId }?.let { wp -> setWaypoint(wp) }
        }
        reply.triggersMissionId?.let { mId -> completeMissionSilent(mId) }
        persist()
        showToast("${message.senderName}: ${reply.responseText}")
    }

    // --- Legal Personal Asset Guide & SAF Inspector ---

    fun toggleLegalChecklist(itemId: String) {
        _uiState.update { s ->
            val next = if (itemId in s.legalChecked) s.legalChecked - itemId else s.legalChecked + itemId
            s.copy(legalChecked = next)
        }
        persist()
    }

    fun inspectPersonalFile(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(localFileInspectState = LocalFileInspectState.Scanning) }
            assetInspector.inspect(uri)
                .onSuccess { info ->
                    _uiState.update { it.copy(localFileInspectState = LocalFileInspectState.Success(info)) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            localFileInspectState = LocalFileInspectState.Error(
                                err.message ?: "Berkas tidak dapat dibaca."
                            )
                        )
                    }
                }
        }
    }

    fun clearFileInspection() {
        _uiState.update { it.copy(localFileInspectState = LocalFileInspectState.Idle) }
    }

    // --- DANA Wallet & FX ---

    fun topUpFromDana(amountIdr: Long) {
        val current = _uiState.value
        if (amountIdr <= 0L) return
        if (current.wallet.danaIdr < amountIdr) {
            showToast("Saldo DANA simulasi kurang. Tekan Isi DANA dulu.")
            return
        }
        _uiState.update {
            it.copy(
                wallet = current.wallet.copy(
                    danaIdr = current.wallet.danaIdr - amountIdr,
                    cashIdr = current.wallet.cashIdr + amountIdr
                ),
                transactions = prependTx(it.transactions, "Top Up Kas dari DANA", "+${formatIdr(amountIdr)}", true)
            )
        }
        completeMissionSilent("m_dana")
        persist()
        showToast("Top up ${formatIdr(amountIdr)} berhasil!")
    }

    fun refillDanaSimulation() {
        val bonus = 2_000_000L
        _uiState.update {
            it.copy(
                wallet = it.wallet.copy(danaIdr = it.wallet.danaIdr + bonus),
                transactions = prependTx(it.transactions, "Isi Ulang DANA (Simulasi)", "+${formatIdr(bonus)}", true)
            )
        }
        persist()
        showToast("Saldo DANA simulasi ditambah ${formatIdr(bonus)}.")
    }

    fun convertIdrToUsd(usdAmount: Double) {
        val costIdr = (usdAmount * GameCatalog.USD_TO_IDR_RATE).toLong()
        val w = _uiState.value.wallet
        if (w.cashIdr < costIdr) {
            showToast("Kas Game (Rp) kurang. Top up dari DANA dulu!")
            return
        }
        _uiState.update {
            it.copy(
                wallet = w.copy(cashIdr = w.cashIdr - costIdr, usd = w.usd + usdAmount),
                transactions = prependTx(it.transactions, "Tukar Rp → ${formatUsd(usdAmount)}", "-${formatIdr(costIdr)}", false)
            )
        }
        persist()
        showToast("Berhasil menukar ke ${formatUsd(usdAmount)}")
    }

    fun convertUsdToIdr(usdAmount: Double) {
        val w = _uiState.value.wallet
        if (w.usd < usdAmount) {
            showToast("Saldo USD ($) tidak mencukupi.")
            return
        }
        val gainIdr = (usdAmount * GameCatalog.USD_TO_IDR_RATE).toLong()
        _uiState.update {
            it.copy(
                wallet = w.copy(usd = w.usd - usdAmount, cashIdr = w.cashIdr + gainIdr),
                transactions = prependTx(it.transactions, "Tukar ${formatUsd(usdAmount)} → Rp", "+${formatIdr(gainIdr)}", true)
            )
        }
        persist()
        showToast("Berhasil menerima ${formatIdr(gainIdr)}")
    }

    fun convertUsdToBc(usdAmount: Double) {
        val bcAsset = _uiState.value.markets.firstOrNull { it.id == "bc_usd" } ?: return
        val w = _uiState.value.wallet
        if (w.usd < usdAmount) {
            showToast("Saldo USD ($) kurang untuk beli BC.")
            return
        }
        val gainedBc = usdAmount / bcAsset.currentPrice
        _uiState.update {
            it.copy(
                wallet = w.copy(usd = w.usd - usdAmount, bc = w.bc + gainedBc),
                transactions = prependTx(it.transactions, "Swap ${formatUsd(usdAmount)} → BC", "+${formatBc(gainedBc)}", true)
            )
        }
        persist()
        showToast("Swap berhasil: +${formatBc(gainedBc)}")
    }

    // --- Trading Pro ---

    fun buyMarketAsset(assetId: String, units: Double) {
        val state = _uiState.value
        val asset = state.markets.find { it.id == assetId } ?: return
        if (units <= 0.0) return
        val cost = asset.currentPrice * units
        val w = state.wallet
        val newWallet = when (asset.currency) {
            CurrencyType.USD -> {
                if (w.usd < cost) { showToast("Saldo USD ($) kurang untuk beli ${asset.symbol}."); return }
                w.copy(usd = w.usd - cost)
            }
            CurrencyType.IDR -> {
                val costLong = cost.toLong()
                if (w.cashIdr < costLong) { showToast("Kas Rp kurang untuk beli ${asset.symbol}."); return }
                w.copy(cashIdr = w.cashIdr - costLong)
            }
            CurrencyType.BC -> {
                if (w.bc < cost) { showToast("Saldo BC kurang."); return }
                w.copy(bc = w.bc - cost)
            }
        }
        val prev = state.holdings[assetId] ?: Holding()
        val totalQty = prev.quantity + units
        val newAvg = ((prev.quantity * prev.avgBuyPrice) + (units * asset.currentPrice)) / totalQty
        _uiState.update {
            it.copy(
                wallet = newWallet,
                holdings = state.holdings + (assetId to Holding(totalQty, newAvg)),
                transactions = prependTx(it.transactions, "Beli $units ${asset.symbol}", "-${formatPrice(cost, asset.currency)}", false)
            )
        }
        completeMissionSilent("m_trade")
        persist()
        showToast("Beli $units ${asset.symbol} berhasil!")
    }

    fun sellMarketAsset(assetId: String, units: Double) {
        val state = _uiState.value
        val asset = state.markets.find { it.id == assetId } ?: return
        val prev = state.holdings[assetId] ?: Holding()
        val sellQty = units.coerceAtMost(prev.quantity)
        if (sellQty <= 0.0) { showToast("Belum memiliki posisi ${asset.symbol}."); return }
        val proceeds = asset.currentPrice * sellQty
        val w = state.wallet
        val newWallet = when (asset.currency) {
            CurrencyType.USD -> w.copy(usd = w.usd + proceeds)
            CurrencyType.IDR -> w.copy(cashIdr = w.cashIdr + proceeds.toLong())
            CurrencyType.BC -> w.copy(bc = w.bc + proceeds)
        }
        val remain = max(0.0, prev.quantity - sellQty)
        val updatedHoldings = if (remain < 1e-6) state.holdings - assetId else state.holdings + (assetId to prev.copy(quantity = remain))
        _uiState.update {
            it.copy(
                wallet = newWallet,
                holdings = updatedHoldings,
                transactions = prependTx(it.transactions, "Jual ${String.format(Locale.US, "%.3f", sellQty)} ${asset.symbol}", "+${formatPrice(proceeds, asset.currency)}", true)
            )
        }
        persist()
        showToast("Jual ${asset.symbol} berhasil: +${formatPrice(proceeds, asset.currency)}")
    }

    // --- Online Shop & Full 3D Customization ---

    fun buyOrEquipShopItem(item: ShopItem) {
        val state = _uiState.value
        if (item.id in state.ownedItems) {
            equipItemOnly(item)
            return
        }
        val w = state.wallet
        val newWallet = when (item.currency) {
            CurrencyType.IDR -> {
                val p = item.price.toLong()
                if (w.cashIdr < p) { showToast("Kas Rp kurang. Top up dari DANA dulu!"); return }
                w.copy(cashIdr = w.cashIdr - p)
            }
            CurrencyType.USD -> {
                if (w.usd < item.price) { showToast("Saldo USD ($) tidak cukup."); return }
                w.copy(usd = w.usd - item.price)
            }
            CurrencyType.BC -> {
                if (w.bc < item.price) { showToast("Saldo BC tidak cukup."); return }
                w.copy(bc = w.bc - item.price)
            }
        }
        _uiState.update {
            it.copy(
                wallet = newWallet,
                ownedItems = it.ownedItems + item.id,
                transactions = prependTx(it.transactions, "Belanja: ${item.name}", "-${formatPrice(item.price, item.currency)}", false)
            )
        }
        equipItemOnly(item)
        completeMissionSilent("m_shop")
        persist()
    }

    private fun equipItemOnly(item: ShopItem) {
        _uiState.update { s ->
            when (item.category) {
                ShopCategory.FASHION -> s.copy(equippedSkin = item.id)
                ShopCategory.HEADGEAR -> s.copy(equippedHeadgear = item.id)
                ShopCategory.VISOR -> s.copy(equippedVisor = item.id)
                ShopCategory.VEHICLE -> s.copy(equippedCarPaint = item.id)
                ShopCategory.GEAR -> if (item.unlocksDrone) s.copy(droneEnabled = !s.droneEnabled) else s
                else -> s
            }
        }
        syncSetupFromState()
        persist()
        showToast("${item.name} diterapkan!")
    }

    fun resetCustomizationsToDefault() {
        _uiState.update {
            it.copy(
                equippedSkin = "skin_default",
                equippedHeadgear = "head_none",
                equippedVisor = "visor_cyan",
                equippedCarPaint = "car_cyan"
            )
        }
        syncSetupFromState()
        persist()
        showToast("Gaya karakter & mobil dikembalikan ke standar.")
    }

    // --- Missions & Events ---

    fun claimMissionReward(mission: MissionSpec) {
        val state = _uiState.value
        if (mission.id !in state.completedMissions || mission.id in state.claimedMissions) return
        val w = state.wallet
        _uiState.update {
            it.copy(
                wallet = w.copy(
                    cashIdr = w.cashIdr + mission.rewardIdr,
                    usd = w.usd + mission.rewardUsd,
                    bc = w.bc + mission.rewardBc
                ),
                claimedMissions = it.claimedMissions + mission.id,
                transactions = prependTx(it.transactions, "Hadiah Misi: ${mission.title}", "+${formatIdr(mission.rewardIdr)}", true)
            )
        }
        persist()
        showToast("Hadiah misi diklaim! +${formatIdr(mission.rewardIdr)}")
    }

    fun claimEventReward(event: EventSpec) {
        val state = _uiState.value
        if (event.id in state.claimedEvents) return
        val w = state.wallet
        _uiState.update {
            it.copy(
                wallet = w.copy(
                    cashIdr = w.cashIdr + event.rewardIdr,
                    usd = w.usd + event.rewardUsd,
                    bc = w.bc + event.rewardBc
                ),
                claimedEvents = it.claimedEvents + event.id,
                transactions = prependTx(it.transactions, "Event: ${event.title}", "+${formatIdr(event.rewardIdr)}", true)
            )
        }
        persist()
        showToast("Bonus ${event.title} diklaim!")
    }

    fun resetGameProgress() {
        viewModelScope.launch {
            repository.resetAll()
            setup.ResetPlayer()
            _uiState.value = CityFictorUiState(isPlaying = _uiState.value.isPlaying)
            syncSetupFromState()
            showToast("Progres game direset ke awal.")
        }
    }

    private fun completeMissionSilent(missionId: String) {
        val current = _uiState.value
        if (missionId in current.completedMissions) return
        val title = GameCatalog.missions.find { it.id == missionId }?.title ?: "Misi"
        _uiState.update { it.copy(completedMissions = it.completedMissions + missionId) }
        persist()
        showToast("Misi Selesai: $title! Klaim di HP → Misi.")
    }

    private fun syncSetupFromState() {
        val s = _uiState.value
        setup.playerJacketColor = GameCatalog.jacketColors[s.equippedSkin] ?: GameCatalog.jacketColors.getValue("skin_default")
        setup.playerVisorColor = GameCatalog.visorColors[s.equippedVisor] ?: GameCatalog.visorColors.getValue("visor_cyan")
        setup.carPaintColor = GameCatalog.carPaintColors[s.equippedCarPaint] ?: GameCatalog.carPaintColors.getValue("car_cyan")
        setup.playerHeadgear = GameCatalog.shopItems.find { it.id == s.equippedHeadgear }?.headgearType ?: HeadgearType.NONE
        setup.speedMultiplier = if ("gear_shoes" in s.ownedItems) 1.35f else 1.0f
        setup.hasHoverDrone = "gear_drone" in s.ownedItems && s.droneEnabled
        setup.timeOfDay = s.timeOfDay
        setup.weather = s.weather
        setup.activeWaypoint = s.activeWaypoint
        setup.worldConfig = s.worldConfig
        setup.placedObjects = s.placedObjects
        setup.buildGhostType = s.selectedBuildType
        setup.buildGhostScale = s.selectedBuildScale
        setup.buildGhostYawDeg = s.selectedBuildYawDeg
        setup.buildGhostColorHex = s.selectedBuildColorHex
    }

    private fun persist(silentAutoSave: Boolean = false) {
        val s = _uiState.value
        val blueprintJson = CityBlueprintCodec.encode(s.worldConfig, s.placedObjects)
        val charJson = CharacterProfileCodec.encode(s.characterProfile)
        val stamp = timeFormat.format(Date())
        val snapshot = SavedGameData(
            wallet = s.wallet,
            ownedItems = s.ownedItems,
            equippedSkin = s.equippedSkin,
            equippedHeadgear = s.equippedHeadgear,
            equippedVisor = s.equippedVisor,
            equippedCarPaint = s.equippedCarPaint,
            completedMissions = s.completedMissions,
            claimedMissions = s.claimedMissions,
            claimedEvents = s.claimedEvents,
            readMessages = s.readMessages,
            repliedMessages = s.repliedMessages,
            legalChecked = s.legalChecked,
            droneEnabled = s.droneEnabled,
            timeOfDay = s.timeOfDay,
            weather = s.weather,
            holdings = s.holdings,
            worldBlueprintJson = blueprintJson,
            characterProfileJson = charJson,
            avatarFilePath = s.characterProfile.avatarFilePath,
            soundEnabled = s.isSoundEnabled,
            savedPlayerX = setup.playerX,
            savedPlayerZ = setup.playerZ,
            savedCarX = setup.carX,
            savedCarZ = setup.carZ,
            savedBikeX = setup.bikeX,
            savedBikeZ = setup.bikeZ
        )
        viewModelScope.launch {
            repository.save(snapshot)
            _uiState.update { it.copy(lastAutoSaveLabel = "Tersimpan $stamp") }
        }
    }

    private fun prependTx(
        current: List<WalletTransaction>,
        title: String,
        amountText: String,
        isPositive: Boolean
    ): List<WalletTransaction> {
        val item = WalletTransaction(
            id = txSeq++,
            title = title,
            amountText = amountText,
            isPositive = isPositive,
            timestampLabel = timeFormat.format(Date())
        )
        return (listOf(item) + current).take(20)
    }

    private fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }
}
