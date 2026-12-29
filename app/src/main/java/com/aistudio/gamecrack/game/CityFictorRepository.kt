package com.aistudio.gamecrack.game

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.cityFictorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "city_fictor_save"
)

data class SavedGameData(
    val wallet: WalletState = WalletState(),
    val ownedItems: Set<String> = setOf("skin_default", "visor_cyan", "car_cyan"),
    val equippedSkin: String = "skin_default",
    val equippedHeadgear: String = "head_none",
    val equippedVisor: String = "visor_cyan",
    val equippedCarPaint: String = "car_cyan",
    val completedMissions: Set<String> = emptySet(),
    val claimedMissions: Set<String> = emptySet(),
    val claimedEvents: Set<String> = emptySet(),
    val readMessages: Set<String> = emptySet(),
    val repliedMessages: Set<String> = emptySet(),
    val legalChecked: Set<String> = emptySet(),
    val droneEnabled: Boolean = false,
    val timeOfDay: TimeOfDayPreset = TimeOfDayPreset.DAY,
    val weather: WeatherPreset = WeatherPreset.SUNNY,
    val holdings: Map<String, Holding> = emptyMap(),
    val worldBlueprintJson: String? = null,
    val characterProfileJson: String? = null,
    val avatarFilePath: String? = null,
    val soundEnabled: Boolean = true,
    val savedPlayerX: Float = -8.0f,
    val savedPlayerZ: Float = 0.0f,
    val savedCarX: Float = 6.2f,
    val savedCarZ: Float = 3.2f,
    val savedBikeX: Float = -5.6f,
    val savedBikeZ: Float = -2.4f
)

class CityFictorRepository(private val context: Context) {

    private val kDana = longPreferencesKey("dana_idr")
    private val kCash = longPreferencesKey("cash_idr")
    private val kUsd = doublePreferencesKey("wallet_usd")
    private val kBc = doublePreferencesKey("wallet_bc")
    private val kOwned = stringSetPreferencesKey("owned_items")
    private val kEquippedSkin = stringPreferencesKey("equipped_skin")
    private val kEquippedHeadgear = stringPreferencesKey("equipped_headgear")
    private val kEquippedVisor = stringPreferencesKey("equipped_visor")
    private val kEquippedCarPaint = stringPreferencesKey("equipped_car_paint")
    private val kCompletedMissions = stringSetPreferencesKey("completed_missions")
    private val kClaimedMissions = stringSetPreferencesKey("claimed_missions")
    private val kClaimedEvents = stringSetPreferencesKey("claimed_events")
    private val kReadMessages = stringSetPreferencesKey("read_messages")
    private val kRepliedMessages = stringSetPreferencesKey("replied_messages")
    private val kLegalChecked = stringSetPreferencesKey("legal_checked")
    private val kDroneEnabled = booleanPreferencesKey("drone_enabled")
    private val kTimeOfDay = stringPreferencesKey("time_of_day")
    private val kWeather = stringPreferencesKey("weather_preset")
    private val kWorldBlueprint = stringPreferencesKey("world_blueprint_json")
    private val kCharProfile = stringPreferencesKey("character_profile_json")
    private val kAvatarPath = stringPreferencesKey("avatar_file_path")
    private val kSoundEnabled = booleanPreferencesKey("sound_enabled")
    private val kPlayerX = floatPreferencesKey("saved_player_x")
    private val kPlayerZ = floatPreferencesKey("saved_player_z")
    private val kCarX = floatPreferencesKey("saved_car_x")
    private val kCarZ = floatPreferencesKey("saved_car_z")
    private val kBikeX = floatPreferencesKey("saved_bike_x")
    private val kBikeZ = floatPreferencesKey("saved_bike_z")

    private fun holdQtyKey(assetId: String) = doublePreferencesKey("hold_qty_$assetId")
    private fun holdAvgKey(assetId: String) = doublePreferencesKey("hold_avg_$assetId")

    suspend fun load(): SavedGameData {
        val prefs = context.cityFictorDataStore.data.first()
        val tod = prefs[kTimeOfDay]?.let { raw ->
            runCatching { TimeOfDayPreset.valueOf(raw) }.getOrNull()
        } ?: TimeOfDayPreset.DAY
        val weather = prefs[kWeather]?.let { raw ->
            runCatching { WeatherPreset.valueOf(raw) }.getOrNull()
        } ?: WeatherPreset.SUNNY

        val holdings = buildMap {
            GameCatalog.initialMarketAssets.forEach { asset ->
                val qty = prefs[holdQtyKey(asset.id)] ?: 0.0
                val avg = prefs[holdAvgKey(asset.id)] ?: 0.0
                if (qty > 0.0) put(asset.id, Holding(qty, avg))
            }
        }

        return SavedGameData(
            wallet = WalletState(
                danaIdr = prefs[kDana] ?: 5_000_000L,
                cashIdr = prefs[kCash] ?: 750_000L,
                usd = prefs[kUsd] ?: 120.0,
                bc = prefs[kBc] ?: 0.045
            ),
            ownedItems = prefs[kOwned] ?: setOf("skin_default", "visor_cyan", "car_cyan"),
            equippedSkin = prefs[kEquippedSkin] ?: "skin_default",
            equippedHeadgear = prefs[kEquippedHeadgear] ?: "head_none",
            equippedVisor = prefs[kEquippedVisor] ?: "visor_cyan",
            equippedCarPaint = prefs[kEquippedCarPaint] ?: "car_cyan",
            completedMissions = prefs[kCompletedMissions] ?: emptySet(),
            claimedMissions = prefs[kClaimedMissions] ?: emptySet(),
            claimedEvents = prefs[kClaimedEvents] ?: emptySet(),
            readMessages = prefs[kReadMessages] ?: emptySet(),
            repliedMessages = prefs[kRepliedMessages] ?: emptySet(),
            legalChecked = prefs[kLegalChecked] ?: emptySet(),
            droneEnabled = prefs[kDroneEnabled] ?: false,
            timeOfDay = tod,
            weather = weather,
            holdings = holdings,
            worldBlueprintJson = prefs[kWorldBlueprint],
            characterProfileJson = prefs[kCharProfile],
            avatarFilePath = prefs[kAvatarPath],
            soundEnabled = prefs[kSoundEnabled] ?: true,
            savedPlayerX = prefs[kPlayerX] ?: -8.0f,
            savedPlayerZ = prefs[kPlayerZ] ?: 0.0f,
            savedCarX = prefs[kCarX] ?: 6.2f,
            savedCarZ = prefs[kCarZ] ?: 3.2f,
            savedBikeX = prefs[kBikeX] ?: -5.6f,
            savedBikeZ = prefs[kBikeZ] ?: -2.4f
        )
    }

    suspend fun save(data: SavedGameData) {
        context.cityFictorDataStore.edit { prefs ->
            prefs[kDana] = data.wallet.danaIdr
            prefs[kCash] = data.wallet.cashIdr
            prefs[kUsd] = data.wallet.usd
            prefs[kBc] = data.wallet.bc
            prefs[kOwned] = data.ownedItems
            prefs[kEquippedSkin] = data.equippedSkin
            prefs[kEquippedHeadgear] = data.equippedHeadgear
            prefs[kEquippedVisor] = data.equippedVisor
            prefs[kEquippedCarPaint] = data.equippedCarPaint
            prefs[kCompletedMissions] = data.completedMissions
            prefs[kClaimedMissions] = data.claimedMissions
            prefs[kClaimedEvents] = data.claimedEvents
            prefs[kReadMessages] = data.readMessages
            prefs[kRepliedMessages] = data.repliedMessages
            prefs[kLegalChecked] = data.legalChecked
            prefs[kDroneEnabled] = data.droneEnabled
            prefs[kTimeOfDay] = data.timeOfDay.name
            prefs[kWeather] = data.weather.name
            if (data.worldBlueprintJson != null) {
                prefs[kWorldBlueprint] = data.worldBlueprintJson
            } else {
                prefs.remove(kWorldBlueprint)
            }
            if (data.characterProfileJson != null) {
                prefs[kCharProfile] = data.characterProfileJson
            } else {
                prefs.remove(kCharProfile)
            }
            if (data.avatarFilePath != null) {
                prefs[kAvatarPath] = data.avatarFilePath
            } else {
                prefs.remove(kAvatarPath)
            }
            prefs[kSoundEnabled] = data.soundEnabled
            prefs[kPlayerX] = data.savedPlayerX
            prefs[kPlayerZ] = data.savedPlayerZ
            prefs[kCarX] = data.savedCarX
            prefs[kCarZ] = data.savedCarZ
            prefs[kBikeX] = data.savedBikeX
            prefs[kBikeZ] = data.savedBikeZ
            GameCatalog.initialMarketAssets.forEach { asset ->
                val h = data.holdings[asset.id]
                if (h != null && h.quantity > 0.0) {
                    prefs[holdQtyKey(asset.id)] = h.quantity
                    prefs[holdAvgKey(asset.id)] = h.avgBuyPrice
                } else {
                    prefs.remove(holdQtyKey(asset.id))
                    prefs.remove(holdAvgKey(asset.id))
                }
            }
        }
    }

    suspend fun resetAll() {
        context.cityFictorDataStore.edit { prefs -> prefs.clear() }
    }
}
