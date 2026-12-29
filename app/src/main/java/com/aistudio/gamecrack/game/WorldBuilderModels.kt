package com.aistudio.gamecrack.game

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class MapMergeMode(val label: String, val shortHint: String) {
    HYBRID("Desa + Kota", "Gabungan desa barat & kota timur"),
    MEGA_CITY("Kota Penuh", "Gabung seluruh map jadi megakota"),
    GREEN_VILLAGE("Desa Asri", "Gabung seluruh map jadi desa hijau")
}

enum class WorldObjectType(
    val label: String,
    val badge: String,
    val isSolid: Boolean,
    val baseRadius: Float,
    val isCompound: Boolean = false
) {
    HOUSE("Rumah", "RMH", true, 2.2f),
    TOWER("Gedung", "GDG", true, 2.4f),
    TREE("Pohon", "PHN", false, 0.9f),
    LAMP("Lampu", "LMP", false, 0.5f),
    CRYSTAL("Kristal", "KRS", true, 1.3f),
    STALL("Kios", "KIO", true, 1.4f),
    FOUNTAIN("Air Mancur", "AIR", true, 1.8f),
    BENCH("Bangku", "BGK", false, 0.9f),
    COMBO_PLAZA("Paket Kios+", "PK1", true, 2.4f, true),
    COMBO_BLOCK("Paket Blok+", "PK2", true, 3.2f, true),
    COMBO_GARDEN("Paket Taman+", "PK3", true, 2.8f, true),
    MERGED_GROUP("Grup Gabung", "GRP", true, 2.6f, true)
}

data class CompoundPart(
    val type: WorldObjectType,
    val offsetX: Float,
    val offsetZ: Float,
    val yawDeg: Float = 0f,
    val scale: Float = 1f,
    val colorHex: Long = 0xFF00D4B4
)

data class PlacedWorldObject(
    val id: String,
    val type: WorldObjectType,
    val name: String,
    val x: Float,
    val z: Float,
    val yawDeg: Float = 0f,
    val scale: Float = 1.0f,
    val colorHex: Long = 0xFF00D4B4,
    val parts: List<CompoundPart> = emptyList()
)

data class CityWorldConfig(
    val cityScale: Float = 1.0f,          // 0.75x - 1.80x
    val buildingHeightScale: Float = 1.0f, // 0.50x - 2.20x
    val treeDensity: Float = 1.0f,         // 0.30x - 1.80x
    val trafficCount: Int = 4,             // 0 - 8 cars
    val showBridge: Boolean = true,
    val mergeMode: MapMergeMode = MapMergeMode.HYBRID
)

data class WorldPresetSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val config: CityWorldConfig,
    val starterObjects: List<PlacedWorldObject> = emptyList()
)

object WorldBuilderCatalog {
    const val MAX_PLACED_OBJECTS = 180

    val paletteColors: List<Pair<String, Long>> = listOf(
        "Cyan" to 0xFF00D4B4,
        "Amber" to 0xFFF5A623,
        "Biru" to 0xFF3E8FF0,
        "Emerald" to 0xFF2EC770,
        "Merah" to 0xFFEB4752,
        "Ungu" to 0xFF9C66F5
    )

    val placeableTypes: List<WorldObjectType> = listOf(
        WorldObjectType.HOUSE,
        WorldObjectType.TOWER,
        WorldObjectType.TREE,
        WorldObjectType.LAMP,
        WorldObjectType.CRYSTAL,
        WorldObjectType.STALL,
        WorldObjectType.FOUNTAIN,
        WorldObjectType.BENCH,
        WorldObjectType.COMBO_PLAZA,
        WorldObjectType.COMBO_BLOCK,
        WorldObjectType.COMBO_GARDEN
    )

    val presets: List<WorldPresetSpec> = listOf(
        WorldPresetSpec(
            id = "preset_default",
            title = "Standar Hybrid",
            subtitle = "Ukuran 1.0x • Desa + Kota seimbang",
            config = CityWorldConfig(
                cityScale = 1.0f,
                buildingHeightScale = 1.0f,
                treeDensity = 1.0f,
                trafficCount = 4,
                mergeMode = MapMergeMode.HYBRID
            )
        ),
        WorldPresetSpec(
            id = "preset_mega_city",
            title = "Megakota Cyber",
            subtitle = "Ukuran 1.55x • Gedung tinggi • 8 mobil",
            config = CityWorldConfig(
                cityScale = 1.55f,
                buildingHeightScale = 1.85f,
                treeDensity = 0.6f,
                trafficCount = 8,
                mergeMode = MapMergeMode.MEGA_CITY
            ),
            starterObjects = listOf(
                PlacedWorldObject("pm_1", WorldObjectType.TOWER, "Menara Barat", -11.5f, -12.0f, 0f, 1.15f, 0xFF00D4B4),
                PlacedWorldObject("pm_2", WorldObjectType.TOWER, "Menara Timur", 24.0f, -11.5f, 90f, 1.25f, 0xFF3E8FF0),
                PlacedWorldObject("pm_3", WorldObjectType.COMBO_PLAZA, "Plaza Barat", -16.0f, 4.0f, 0f, 1.0f, 0xFF9C66F5),
                PlacedWorldObject("pm_4", WorldObjectType.CRYSTAL, "Kristal Cyber", -7.5f, 11.5f, 0f, 1.2f, 0xFF00D4B4)
            )
        ),
        WorldPresetSpec(
            id = "preset_green_village",
            title = "Desa Hutan Asri",
            subtitle = "Ukuran 1.25x • Pohon rimbun • Tenang",
            config = CityWorldConfig(
                cityScale = 1.25f,
                buildingHeightScale = 0.65f,
                treeDensity = 1.7f,
                trafficCount = 1,
                mergeMode = MapMergeMode.GREEN_VILLAGE
            ),
            starterObjects = listOf(
                PlacedWorldObject("pv_1", WorldObjectType.COMBO_GARDEN, "Taman Selatan", -11.0f, 14.0f, 0f, 1.1f, 0xFF2EC770),
                PlacedWorldObject("pv_2", WorldObjectType.HOUSE, "Vila Timur", 14.5f, 14.0f, 180f, 1.0f, 0xFFF5A623),
                PlacedWorldObject("pv_3", WorldObjectType.COMBO_PLAZA, "Pasar Taman", 6.5f, -13.0f, 0f, 0.95f, 0xFF2EC770)
            )
        ),
        WorldPresetSpec(
            id = "preset_compact",
            title = "Kota Mini Cepat",
            subtitle = "Ukuran 0.80x • Ringkas & ringan",
            config = CityWorldConfig(
                cityScale = 0.80f,
                buildingHeightScale = 0.9f,
                treeDensity = 0.8f,
                trafficCount = 3,
                mergeMode = MapMergeMode.HYBRID
            )
        )
    )

    fun expandPresetParts(type: WorldObjectType, colorHex: Long): List<CompoundPart> = when (type) {
        WorldObjectType.COMBO_PLAZA -> listOf(
            CompoundPart(WorldObjectType.STALL, 0f, 0f, 0f, 1.0f, colorHex),
            CompoundPart(WorldObjectType.LAMP, -1.7f, 0.9f, 0f, 0.95f, 0xFFF5A623),
            CompoundPart(WorldObjectType.TREE, 1.9f, -0.7f, 0f, 0.8f, 0xFF2EC770),
            CompoundPart(WorldObjectType.BENCH, 0f, 1.8f, 0f, 0.9f, colorHex)
        )
        WorldObjectType.COMBO_BLOCK -> listOf(
            CompoundPart(WorldObjectType.TOWER, -1.6f, -0.4f, 0f, 0.85f, colorHex),
            CompoundPart(WorldObjectType.HOUSE, 1.8f, 0.6f, 90f, 0.78f, 0xFFF5A623),
            CompoundPart(WorldObjectType.TREE, 0.2f, -1.8f, 0f, 0.72f, 0xFF2EC770),
            CompoundPart(WorldObjectType.LAMP, 1.8f, -1.8f, 0f, 0.9f, colorHex)
        )
        WorldObjectType.COMBO_GARDEN -> listOf(
            CompoundPart(WorldObjectType.FOUNTAIN, 0f, 0f, 0f, 0.95f, colorHex),
            CompoundPart(WorldObjectType.TREE, -2.2f, -1.1f, 0f, 0.82f, 0xFF2EC770),
            CompoundPart(WorldObjectType.TREE, 2.2f, 1.0f, 0f, 0.76f, 0xFF2EC770),
            CompoundPart(WorldObjectType.LAMP, -2.0f, 1.5f, 0f, 0.9f, 0xFFF5A623),
            CompoundPart(WorldObjectType.BENCH, 2.0f, -1.5f, 180f, 0.85f, colorHex)
        )
        else -> emptyList()
    }
}

object ProceduralCityGenerator {

    fun generateSmartLayout(
        currentConfig: CityWorldConfig,
        count: Int = 10,
        seed: Long = System.currentTimeMillis()
    ): Pair<CityWorldConfig, List<PlacedWorldObject>> {
        val rng = Random(seed)
        val modes = MapMergeMode.entries
        val nextScale = ((rng.nextFloat() * 0.7f) + 0.95f).coerceIn(0.85f, 1.65f)
        val nextHeight = ((rng.nextFloat() * 1.15f) + 0.75f).coerceIn(0.6f, 2.0f)
        val nextTrees = ((rng.nextFloat() * 1.1f) + 0.6f).coerceIn(0.4f, 1.7f)
        val nextMode = modes[rng.nextInt(modes.size)]
        val nextTraffic = rng.nextInt(2, 9)

        val config = currentConfig.copy(
            cityScale = (nextScale * 100).toInt() / 100f,
            buildingHeightScale = (nextHeight * 100).toInt() / 100f,
            treeDensity = (nextTrees * 100).toInt() / 100f,
            trafficCount = nextTraffic,
            mergeMode = nextMode
        )

        val maxX = 22.0f * config.cityScale
        val maxZ = 18.5f * config.cityScale
        val pool = listOf(
            WorldObjectType.HOUSE,
            WorldObjectType.TOWER,
            WorldObjectType.COMBO_PLAZA,
            WorldObjectType.COMBO_GARDEN,
            WorldObjectType.COMBO_BLOCK,
            WorldObjectType.CRYSTAL,
            WorldObjectType.TREE,
            WorldObjectType.STALL,
            WorldObjectType.FOUNTAIN
        )
        val palette = WorldBuilderCatalog.paletteColors.map { it.second }
        val placed = ArrayList<PlacedWorldObject>()

        var attempts = 0
        while (placed.size < count && attempts < count * 12) {
            attempts++
            val x = (rng.nextFloat() * 2f - 1f) * maxX
            val z = (rng.nextFloat() * 2f - 1f) * maxZ

            // Avoid river, bridge lane, main city road, and spawn zone
            if (abs(x) < 4.5f) continue
            if (abs(z) < 3.6f) continue
            if (x in 5.8f..13.2f) continue
            if (sqrt((x + 8f) * (x + 8f) + z * z) < 5.0f) continue

            // Avoid overlapping existing generated objects
            if (placed.any { sqrt((it.x - x) * (it.x - x) + (it.z - z) * (it.z - z)) < 5.2f }) continue

            val type = when {
                nextMode == MapMergeMode.MEGA_CITY && rng.nextFloat() < 0.45f -> WorldObjectType.TOWER
                nextMode == MapMergeMode.GREEN_VILLAGE && rng.nextFloat() < 0.45f -> {
                    if (rng.nextBoolean()) WorldObjectType.HOUSE else WorldObjectType.COMBO_GARDEN
                }
                else -> pool[rng.nextInt(pool.size)]
            }
            val color = palette[rng.nextInt(palette.size)]
            val yaw = listOf(0f, 90f, 180f, 270f)[rng.nextInt(4)]
            val scale = (0.85f + rng.nextFloat() * 0.45f)
            placed.add(
                PlacedWorldObject(
                    id = "gen_${seed}_${placed.size}",
                    type = type,
                    name = "${type.label} ${placed.size + 1}",
                    x = x,
                    z = z,
                    yawDeg = yaw,
                    scale = (scale * 100).toInt() / 100f,
                    colorHex = color,
                    parts = WorldBuilderCatalog.expandPresetParts(type, color)
                )
            )
        }
        return config to placed
    }

    /**
     * Gabung 2–4 objek terdekat di sekitar titik (cx, cz) menjadi 1 grup model gabungan.
     */
    fun mergeNearbyObjects(
        objects: List<PlacedWorldObject>,
        centerX: Float,
        centerZ: Float,
        radius: Float = 9.0f,
        newId: String
    ): Pair<List<PlacedWorldObject>, PlacedWorldObject>? {
        val candidates = objects
            .map { obj -> obj to sqrt((obj.x - centerX) * (obj.x - centerX) + (obj.z - centerZ) * (obj.z - centerZ)) }
            .filter { it.second <= radius }
            .sortedBy { it.second }
            .take(4)
            .map { it.first }

        if (candidates.size < 2) return null

        val avgX = candidates.map { it.x }.average().toFloat()
        val avgZ = candidates.map { it.z }.average().toFloat()
        val mergedParts = ArrayList<CompoundPart>()

        candidates.forEach { obj ->
            if (obj.parts.isNotEmpty()) {
                val rad = (obj.yawDeg * PI / 180.0).toFloat()
                val cosY = cos(rad)
                val sinY = sin(rad)
                obj.parts.forEach { part ->
                    val rx = (part.offsetX * cosY - part.offsetZ * sinY) * obj.scale
                    val rz = (part.offsetX * sinY + part.offsetZ * cosY) * obj.scale
                    mergedParts.add(
                        part.copy(
                            offsetX = (obj.x - avgX) + rx,
                            offsetZ = (obj.z - avgZ) + rz,
                            yawDeg = (obj.yawDeg + part.yawDeg) % 360f,
                            scale = (part.scale * obj.scale).coerceIn(0.4f, 2.6f)
                        )
                    )
                }
            } else {
                mergedParts.add(
                    CompoundPart(
                        type = obj.type,
                        offsetX = obj.x - avgX,
                        offsetZ = obj.z - avgZ,
                        yawDeg = obj.yawDeg,
                        scale = obj.scale,
                        colorHex = obj.colorHex
                    )
                )
            }
        }

        val cappedParts = mergedParts.take(12)
        val merged = PlacedWorldObject(
            id = newId,
            type = WorldObjectType.MERGED_GROUP,
            name = "Gabung (${cappedParts.size} model)",
            x = avgX,
            z = avgZ,
            yawDeg = 0f,
            scale = 1.0f,
            colorHex = candidates.first().colorHex,
            parts = cappedParts
        )
        val removeIds = candidates.map { it.id }.toSet()
        val remaining = objects.filterNot { it.id in removeIds } + merged
        return remaining to merged
    }
}

object CityBlueprintCodec {
    fun encode(config: CityWorldConfig, objects: List<PlacedWorldObject>): String {
        val root = JSONObject()
        root.put("v", 1)
        val cfgObj = JSONObject().apply {
            put("cityScale", config.cityScale.toDouble())
            put("buildingHeightScale", config.buildingHeightScale.toDouble())
            put("treeDensity", config.treeDensity.toDouble())
            put("trafficCount", config.trafficCount)
            put("showBridge", config.showBridge)
            put("mergeMode", config.mergeMode.name)
        }
        root.put("config", cfgObj)

        val arr = JSONArray()
        objects.take(WorldBuilderCatalog.MAX_PLACED_OBJECTS).forEach { obj ->
            val jo = JSONObject().apply {
                put("id", obj.id)
                put("type", obj.type.name)
                put("name", obj.name.take(36))
                put("x", obj.x.toDouble())
                put("z", obj.z.toDouble())
                put("yaw", obj.yawDeg.toDouble())
                put("scale", obj.scale.toDouble())
                put("color", obj.colorHex)
                if (obj.parts.isNotEmpty()) {
                    val pArr = JSONArray()
                    obj.parts.take(12).forEach { p ->
                        pArr.put(JSONObject().apply {
                            put("type", p.type.name)
                            put("ox", p.offsetX.toDouble())
                            put("oz", p.offsetZ.toDouble())
                            put("yaw", p.yawDeg.toDouble())
                            put("scale", p.scale.toDouble())
                            put("color", p.colorHex)
                        })
                    }
                    put("parts", pArr)
                }
            }
            arr.put(jo)
        }
        root.put("objects", arr)
        return root.toString()
    }

    fun decode(raw: String): Result<Pair<CityWorldConfig, List<PlacedWorldObject>>> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.startsWith("{") && trimmed.length <= 256_000) {
            "Format kode blueprint JSON tidak valid."
        }
        val root = JSONObject(trimmed)
        val cfgObj = root.optJSONObject("config")
        val mode = cfgObj?.optString("mergeMode")?.let { m ->
            runCatching { MapMergeMode.valueOf(m) }.getOrNull()
        } ?: MapMergeMode.HYBRID

        val config = CityWorldConfig(
            cityScale = (cfgObj?.optDouble("cityScale", 1.0) ?: 1.0).toFloat().coerceIn(0.75f, 1.80f),
            buildingHeightScale = (cfgObj?.optDouble("buildingHeightScale", 1.0) ?: 1.0).toFloat().coerceIn(0.50f, 2.20f),
            treeDensity = (cfgObj?.optDouble("treeDensity", 1.0) ?: 1.0).toFloat().coerceIn(0.30f, 1.80f),
            trafficCount = (cfgObj?.optInt("trafficCount", 4) ?: 4).coerceIn(0, 8),
            showBridge = cfgObj?.optBoolean("showBridge", true) ?: true,
            mergeMode = mode
        )

        val arr = root.optJSONArray("objects") ?: JSONArray()
        val objects = ArrayList<PlacedWorldObject>()
        val limit = arr.length().coerceAtMost(WorldBuilderCatalog.MAX_PLACED_OBJECTS)
        for (i in 0 until limit) {
            val jo = arr.optJSONObject(i) ?: continue
            val type = runCatching { WorldObjectType.valueOf(jo.getString("type")) }.getOrNull() ?: continue
            val parts = ArrayList<CompoundPart>()
            val pArr = jo.optJSONArray("parts")
            if (pArr != null) {
                val pLimit = pArr.length().coerceAtMost(12)
                for (j in 0 until pLimit) {
                    val po = pArr.optJSONObject(j) ?: continue
                    val pType = runCatching { WorldObjectType.valueOf(po.getString("type")) }.getOrNull() ?: continue
                    parts.add(
                        CompoundPart(
                            type = pType,
                            offsetX = po.optDouble("ox", 0.0).toFloat().coerceIn(-16f, 16f),
                            offsetZ = po.optDouble("oz", 0.0).toFloat().coerceIn(-16f, 16f),
                            yawDeg = po.optDouble("yaw", 0.0).toFloat() % 360f,
                            scale = po.optDouble("scale", 1.0).toFloat().coerceIn(0.4f, 2.6f),
                            colorHex = po.optLong("color", 0xFF00D4B4)
                        )
                    )
                }
            }
            val color = jo.optLong("color", 0xFF00D4B4)
            objects.add(
                PlacedWorldObject(
                    id = jo.optString("id", "imp_$i").take(40),
                    type = type,
                    name = jo.optString("name", type.label).take(36),
                    x = jo.optDouble("x", 0.0).toFloat().coerceIn(-45f, 45f),
                    z = jo.optDouble("z", 0.0).toFloat().coerceIn(-40f, 40f),
                    yawDeg = jo.optDouble("yaw", 0.0).toFloat() % 360f,
                    scale = jo.optDouble("scale", 1.0).toFloat().coerceIn(0.5f, 2.5f),
                    colorHex = color,
                    parts = if (parts.isEmpty() && type.isCompound && type != WorldObjectType.MERGED_GROUP) {
                        WorldBuilderCatalog.expandPresetParts(type, color)
                    } else parts
                )
            )
        }
        config to objects
    }
}
