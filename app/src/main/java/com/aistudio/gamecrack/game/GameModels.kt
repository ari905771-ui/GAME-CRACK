package com.aistudio.gamecrack.game

import androidx.compose.ui.graphics.Color
import java.util.Locale
import kotlin.math.abs

enum class CurrencyType(val symbol: String, val label: String) {
    IDR("Rp", "Rupiah"),
    USD("$", "Dolar"),
    BC("BC", "BlockCoin")
}

enum class TimeOfDayPreset(val label: String) {
    DAY("Siang"),
    SUNSET("Senja"),
    NIGHT("Malam")
}

enum class WeatherPreset(val label: String) {
    SUNNY("Cerah"),
    CLOUDY("Mendung"),
    RAIN("Hujan")
}

enum class SceneMode(val label: String) {
    EXTERIOR("Luar Ruangan"),
    INTERIOR_CAFE("Kafe Desa"),
    INTERIOR_MART("City Mart")
}

enum class PhoneApp {
    HOME,
    DANA,
    TRADING,
    SHOP,
    GPS,
    MESSAGES,
    BROWSER,
    MISSIONS,
    LEGAL_GUIDE,
    SETTINGS
}

enum class ShopCategory(val label: String) {
    ALL("Semua"),
    FASHION("Jaket"),
    HEADGEAR("Kepala"),
    VISOR("Visor"),
    VEHICLE("Mobil"),
    GEAR("Gear"),
    PROPERTY("Properti")
}

enum class HeadgearType {
    NONE,
    CAP,
    HELMET,
    CROWN
}

data class WalletState(
    val danaIdr: Long = 5_000_000L,
    val cashIdr: Long = 750_000L,
    val usd: Double = 120.0,
    val bc: Double = 0.045
)

data class WalletTransaction(
    val id: Long,
    val title: String,
    val amountText: String,
    val isPositive: Boolean,
    val timestampLabel: String
)

data class CandlePoint(
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double
)

data class MarketAsset(
    val id: String,
    val symbol: String,
    val name: String,
    val currency: CurrencyType,
    val basePrice: Double,
    val currentPrice: Double,
    val previousPrice: Double,
    val candles: List<CandlePoint>,
    val colorHex: Long
) {
    val history: List<Double>
        get() = candles.map { it.close }

    val changePercent: Double
        get() = if (previousPrice <= 0.0) 0.0 else ((currentPrice - previousPrice) / previousPrice) * 100.0
}

data class Holding(
    val quantity: Double = 0.0,
    val avgBuyPrice: Double = 0.0
)

data class ShopItem(
    val id: String,
    val name: String,
    val description: String,
    val category: ShopCategory,
    val price: Double,
    val currency: CurrencyType,
    val accentHex: Long,
    val speedBoostPercent: Int = 0,
    val unlocksDrone: Boolean = false,
    val headgearType: HeadgearType? = null
)

data class MissionSpec(
    val id: String,
    val chapter: Int,
    val title: String,
    val description: String,
    val zoneHint: String,
    val targetX: Float?,
    val targetZ: Float?,
    val rewardIdr: Long,
    val rewardUsd: Double,
    val rewardBc: Double
)

data class EventSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val rewardIdr: Long,
    val rewardUsd: Double,
    val rewardBc: Double,
    val accentHex: Long
)

data class MessageReply(
    val id: String,
    val label: String,
    val responseText: String,
    val triggersMissionId: String? = null,
    val bonusIdr: Long = 0L,
    val setsWaypointId: String? = null
)

data class NpcMessageSpec(
    val id: String,
    val senderName: String,
    val senderRole: String,
    val accentHex: Long,
    val body: String,
    val timeLabel: String,
    val replies: List<MessageReply>
)

data class BrowserResult(
    val title: String,
    val domain: String,
    val snippet: String,
    val queryTag: String
)

data class LegalChecklistItem(
    val id: String,
    val title: String,
    val description: String
)

data class InspectedLocalFile(
    val fileName: String,
    val sizeBytes: Long?,
    val detectedFormat: String,
    val unityVersion: String?,
    val hexPreview: String
)

sealed interface LocalFileInspectState {
    data object Idle : LocalFileInspectState
    data object Scanning : LocalFileInspectState
    data class Success(val file: InspectedLocalFile) : LocalFileInspectState
    data class Error(val message: String) : LocalFileInspectState
}

data class WaypointTarget(
    val id: String,
    val label: String,
    val x: Float,
    val z: Float,
    val sceneHint: SceneMode = SceneMode.EXTERIOR
)

data class ProjectedMarker(
    val id: String,
    val label: String,
    val badge: String,
    val screenX: Float,
    val screenY: Float,
    val distance: Float,
    val isHighlighted: Boolean
)

data class NpcDefinition(
    val id: String,
    val name: String,
    val role: String,
    val scene: SceneMode,
    val homeX: Float,
    val homeZ: Float,
    val patrolRadius: Float,
    val jacketColor: FloatArray,
    val greeting: String
)

data class DoorPortal(
    val id: String,
    val label: String,
    val fromScene: SceneMode,
    val toScene: SceneMode,
    val x: Float,
    val z: Float
)

data class MinimapSnapshot(
    val playerX: Float = -8.0f,
    val playerZ: Float = 0.0f,
    val playerYawDeg: Float = 90.0f,
    val carX: Float = 6.2f,
    val carZ: Float = 3.2f,
    val carYawDeg: Float = 180.0f,
    val isDriving: Boolean = false,
    val sceneMode: SceneMode = SceneMode.EXTERIOR,
    val npcPositions: List<Triple<String, Float, Float>> = emptyList(),
    val mapHalfWidth: Float = 26.0f,
    val mapHalfDepth: Float = 22.0f,
    val mergeMode: MapMergeMode = MapMergeMode.HYBRID,
    val placedObjectDots: List<Triple<Float, Float, Long>> = emptyList()
)

object GameCatalog {
    val jacketColors: Map<String, FloatArray> = mapOf(
        "skin_default" to floatArrayOf(0.08f, 0.72f, 0.68f),
        "skin_sunset" to floatArrayOf(0.95f, 0.56f, 0.14f),
        "skin_emerald" to floatArrayOf(0.18f, 0.78f, 0.44f),
        "skin_violet" to floatArrayOf(0.58f, 0.36f, 0.94f),
        "skin_crimson" to floatArrayOf(0.92f, 0.28f, 0.32f)
    )

    val visorColors: Map<String, FloatArray> = mapOf(
        "visor_cyan" to floatArrayOf(0.0f, 0.92f, 0.84f),
        "visor_amber" to floatArrayOf(1.0f, 0.72f, 0.18f),
        "visor_rose" to floatArrayOf(0.98f, 0.34f, 0.62f),
        "visor_blue" to floatArrayOf(0.32f, 0.70f, 1.0f)
    )

    val carPaintColors: Map<String, FloatArray> = mapOf(
        "car_cyan" to floatArrayOf(0.06f, 0.76f, 0.72f),
        "car_red" to floatArrayOf(0.92f, 0.24f, 0.26f),
        "car_gold" to floatArrayOf(0.96f, 0.72f, 0.16f),
        "car_violet" to floatArrayOf(0.54f, 0.34f, 0.94f)
    )

    val shopItems: List<ShopItem> = listOf(
        // Fashion / Jackets
        ShopItem(
            id = "skin_sunset",
            name = "Jaket Sunset Amber",
            description = "Shader satin jingga keemasan untuk karakter di desa & kota.",
            category = ShopCategory.FASHION,
            price = 250_000.0,
            currency = CurrencyType.IDR,
            accentHex = 0xFFF5A623
        ),
        ShopItem(
            id = "skin_emerald",
            name = "Jaket Emerald Desa",
            description = "Gaya santai bernuansa hijau alam dengan kilau halus.",
            category = ShopCategory.FASHION,
            price = 180_000.0,
            currency = CurrencyType.IDR,
            accentHex = 0xFF2EC770
        ),
        ShopItem(
            id = "skin_violet",
            name = "Jaket Neon Kota",
            description = "Palet ungu futuristik cocok untuk suasana senja & malam.",
            category = ShopCategory.FASHION,
            price = 35.0,
            currency = CurrencyType.USD,
            accentHex = 0xFF9C66F5
        ),
        ShopItem(
            id = "skin_crimson",
            name = "Jaket Crimson Racer",
            description = "Warna merah balap untuk berkendara di jalan utama kota.",
            category = ShopCategory.FASHION,
            price = 320_000.0,
            currency = CurrencyType.IDR,
            accentHex = 0xFFEB4752
        ),
        // Headgear
        ShopItem(
            id = "head_cap",
            name = "Topi Kurir Desa",
            description = "Topi kasual bergaya modern yang langsung terpasang di kepala 3D.",
            category = ShopCategory.HEADGEAR,
            price = 120_000.0,
            currency = CurrencyType.IDR,
            accentHex = 0xFF00D4B4,
            headgearType = HeadgearType.CAP
        ),
        ShopItem(
            id = "head_helmet",
            name = "Helm Cyber Rider",
            description = "Helm full-face mulus untuk mengendarai mobil pribadi.",
            category = ShopCategory.HEADGEAR,
            price = 28.0,
            currency = CurrencyType.USD,
            accentHex = 0xFF69B4FF,
            headgearType = HeadgearType.HELMET
        ),
        ShopItem(
            id = "head_crown",
            name = "Mahkota Sultan Kota",
            description = "Aksesori emas eksklusif bagi trader sukses City-Fictor.",
            category = ShopCategory.HEADGEAR,
            price = 0.015,
            currency = CurrencyType.BC,
            accentHex = 0xFFF5A623,
            headgearType = HeadgearType.CROWN
        ),
        // Visor colors
        ShopItem(
            id = "visor_amber",
            name = "Visor Emas Senja",
            description = "Ubah cahaya visor karakter menjadi amber hangat.",
            category = ShopCategory.VISOR,
            price = 90_000.0,
            currency = CurrencyType.IDR,
            accentHex = 0xFFF5A623
        ),
        ShopItem(
            id = "visor_rose",
            name = "Visor Neon Rose",
            description = "Cahaya visor merah muda yang menonjol di cuaca hujan & malam.",
            category = ShopCategory.VISOR,
            price = 15.0,
            currency = CurrencyType.USD,
            accentHex = 0xFFFA579E
        ),
        ShopItem(
            id = "visor_blue",
            name = "Visor Electric Blue",
            description = "Sinar visor biru elektrik untuk nuansa futuristik kota.",
            category = ShopCategory.VISOR,
            price = 110_000.0,
            currency = CurrencyType.IDR,
            accentHex = 0xFF52B2FF
        ),
        // Vehicle paint colors
        ShopItem(
            id = "car_red",
            name = "Cat Mobil Racing Red",
            description = "Langsung mengecat ulang mobil pribadi yang bisa dikendarai.",
            category = ShopCategory.VEHICLE,
            price = 220_000.0,
            currency = CurrencyType.IDR,
            accentHex = 0xFFEB3D42
        ),
        ShopItem(
            id = "car_gold",
            name = "Cat Mobil Solar Gold",
            description = "Lapisan metalik emas yang memantulkan cahaya hujan & senja.",
            category = ShopCategory.VEHICLE,
            price = 40.0,
            currency = CurrencyType.USD,
            accentHex = 0xFFF5B829
        ),
        ShopItem(
            id = "car_violet",
            name = "Cat Mobil Midnight Violet",
            description = "Warna ungu malam eksklusif untuk mobil City-Fictor.",
            category = ShopCategory.VEHICLE,
            price = 0.012,
            currency = CurrencyType.BC,
            accentHex = 0xFF8A57F0
        ),
        // Gear
        ShopItem(
            id = "gear_shoes",
            name = "Sepatu Turbo Dash",
            description = "Meningkatkan kecepatan lari karakter +35% di seluruh map.",
            category = ShopCategory.GEAR,
            price = 450_000.0,
            currency = CurrencyType.IDR,
            accentHex = 0xFF00D4B4,
            speedBoostPercent = 35
        ),
        ShopItem(
            id = "gear_drone",
            name = "Mini Hover Drone",
            description = "Drone bercahaya yang mengorbit karakter 3D secara real-time.",
            category = ShopCategory.GEAR,
            price = 0.02,
            currency = CurrencyType.BC,
            accentHex = 0xFF56CCF2,
            unlocksDrone = true
        ),
        // Properties
        ShopItem(
            id = "prop_villa",
            name = "Sertifikat Rumah Desa",
            description = "Aset properti koleksi di Zona Desa dengan bonus event.",
            category = ShopCategory.PROPERTY,
            price = 1_200_000.0,
            currency = CurrencyType.IDR,
            accentHex = 0xFFE67E22
        ),
        ShopItem(
            id = "prop_tower",
            name = "Unit Menara Kota",
            description = "Apartemen panorama di pusat distrik City-Fictor.",
            category = ShopCategory.PROPERTY,
            price = 150.0,
            currency = CurrencyType.USD,
            accentHex = 0xFF69B4FF
        )
    )

    private fun seedCandles(values: List<Double>): List<CandlePoint> {
        val result = ArrayList<CandlePoint>(values.size)
        var prev = values.firstOrNull() ?: 1.0
        values.forEach { close ->
            val high = maxOf(prev, close) * 1.012
            val low = minOf(prev, close) * 0.988
            result.add(CandlePoint(open = prev, high = high, low = low, close = close))
            prev = close
        }
        return result
    }

    val initialMarketAssets: List<MarketAsset> = listOf(
        MarketAsset(
            id = "bc_usd",
            symbol = "BC/USD",
            name = "BlockCoin",
            currency = CurrencyType.USD,
            basePrice = 2400.0,
            currentPrice = 2420.0,
            previousPrice = 2380.0,
            candles = seedCandles(listOf(2280.0, 2310.0, 2295.0, 2340.0, 2365.0, 2350.0, 2390.0, 2410.0, 2380.0, 2420.0)),
            colorHex = 0xFF00D4B4
        ),
        MarketAsset(
            id = "cfr_rp",
            symbol = "CFR/RP",
            name = "City-Fictor Realty",
            currency = CurrencyType.IDR,
            basePrice = 125_000.0,
            currentPrice = 128_500.0,
            previousPrice = 126_000.0,
            candles = seedCandles(listOf(118_000.0, 120_500.0, 122_000.0, 121_000.0, 124_500.0, 125_000.0, 127_000.0, 126_000.0, 128_500.0)),
            colorHex = 0xFF69B4FF
        ),
        MarketAsset(
            id = "vlg_rp",
            symbol = "VLG/RP",
            name = "Agri Desa Index",
            currency = CurrencyType.IDR,
            basePrice = 64_000.0,
            currentPrice = 65_200.0,
            previousPrice = 64_800.0,
            candles = seedCandles(listOf(61_000.0, 62_400.0, 62_000.0, 63_100.0, 64_000.0, 63_700.0, 64_600.0, 64_800.0, 65_200.0)),
            colorHex = 0xFF2EC770
        ),
        MarketAsset(
            id = "gld_usd",
            symbol = "GLD/USD",
            name = "Emas Virtual",
            currency = CurrencyType.USD,
            basePrice = 85.0,
            currentPrice = 86.4,
            previousPrice = 85.8,
            candles = seedCandles(listOf(82.0, 82.8, 83.2, 83.0, 84.1, 84.9, 85.3, 85.8, 86.4)),
            colorHex = 0xFFF5A623
        )
    )

    val missions: List<MissionSpec> = listOf(
        MissionSpec(
            id = "m_budi",
            chapter = 1,
            title = "Sapa Pak Budi di Desa",
            description = "Dekati Pak Budi di alun-alun desa lalu tekan tombol Aksi.",
            zoneHint = "Zona Desa",
            targetX = -11.5f,
            targetZ = 3.5f,
            rewardIdr = 200_000L,
            rewardUsd = 15.0,
            rewardBc = 0.008
        ),
        MissionSpec(
            id = "m_cafe",
            chapter = 1,
            title = "Masuk ke Kafe Desa",
            description = "Temukan pintu bercahaya Kafe Desa, masuk, lalu sapa Mbak Wulan.",
            zoneHint = "Kafe Desa",
            targetX = -13.4f,
            targetZ = 6.2f,
            rewardIdr = 180_000L,
            rewardUsd = 12.0,
            rewardBc = 0.006
        ),
        MissionSpec(
            id = "m_bridge",
            chapter = 1,
            title = "Seberangi Jembatan Desa–Kota",
            description = "Berjalan atau menyetir melewati jembatan kayu menuju Zona Kota.",
            zoneHint = "Tengah Map",
            targetX = 0.0f,
            targetZ = 0.0f,
            rewardIdr = 150_000L,
            rewardUsd = 10.0,
            rewardBc = 0.005
        ),
        MissionSpec(
            id = "m_drive",
            chapter = 2,
            title = "Uji Coba Mobil Pribadi",
            description = "Dekati mobil pribadi dekat jalan utama lalu tekan Masuk Mobil.",
            zoneHint = "Jalan Kota",
            targetX = 6.2f,
            targetZ = 3.2f,
            rewardIdr = 240_000L,
            rewardUsd = 20.0,
            rewardBc = 0.009
        ),
        MissionSpec(
            id = "m_mart",
            chapter = 2,
            title = "Kunjungi City Mart Showroom",
            description = "Masuk ke gedung City Mart di Zona Kota dan temui Bima.",
            zoneHint = "City Mart",
            targetX = 14.2f,
            targetZ = -10.2f,
            rewardIdr = 260_000L,
            rewardUsd = 22.0,
            rewardBc = 0.011
        ),
        MissionSpec(
            id = "m_plaza",
            chapter = 2,
            title = "Kunjungi Monumen Kota",
            description = "Tiba di Monumen Kristal yang berputar di pusat Plaza Kota.",
            zoneHint = "Plaza Kota",
            targetX = 17.2f,
            targetZ = 0.0f,
            rewardIdr = 250_000L,
            rewardUsd = 20.0,
            rewardBc = 0.01
        ),
        MissionSpec(
            id = "m_dana",
            chapter = 3,
            title = "Top Up Pertama dari DANA",
            description = "Buka HP → aplikasi DANA dan lakukan top up saldo kas ke game.",
            zoneHint = "HP → DANA",
            targetX = null,
            targetZ = null,
            rewardIdr = 100_000L,
            rewardUsd = 12.0,
            rewardBc = 0.005
        ),
        MissionSpec(
            id = "m_trade",
            chapter = 3,
            title = "Buka Posisi Trading Pro",
            description = "Buka HP → Trading lalu beli aset (BC, CFR, VLG, atau GLD).",
            zoneHint = "HP → Trading",
            targetX = null,
            targetZ = null,
            rewardIdr = 180_000L,
            rewardUsd = 18.0,
            rewardBc = 0.012
        ),
        MissionSpec(
            id = "m_shop",
            chapter = 3,
            title = "Kustomisasi Karakter 3D",
            description = "Beli jaket, topi/helm, visor, warna mobil, atau Hover Drone di Toko.",
            zoneHint = "HP → Belanja",
            targetX = null,
            targetZ = null,
            rewardIdr = 220_000L,
            rewardUsd = 25.0,
            rewardBc = 0.015
        )
    )

    val events: List<EventSpec> = listOf(
        EventSpec(
            id = "ev_festival",
            title = "Festival Pasar Desa",
            subtitle = "Bonus kedatangan & hadiah tunai untuk eksplorasi awal.",
            badge = "AKTIF",
            rewardIdr = 350_000L,
            rewardUsd = 25.0,
            rewardBc = 0.015,
            accentHex = 0xFF2EC770
        ),
        EventSpec(
            id = "ev_bullrun",
            title = "Event Bull Run BC",
            subtitle = "Klaim stimulus investor virtual untuk mencoba bursa candlestick.",
            badge = "HOT",
            rewardIdr = 200_000L,
            rewardUsd = 50.0,
            rewardBc = 0.025,
            accentHex = 0xFF00D4B4
        ),
        EventSpec(
            id = "ev_rain_city",
            title = "Malam Hujan Neon",
            subtitle = "Uji shader hujan & aspal basah di kota lalu klaim bonusnya!",
            badge = "BARU",
            rewardIdr = 280_000L,
            rewardUsd = 30.0,
            rewardBc = 0.012,
            accentHex = 0xFF69B4FF
        ),
        EventSpec(
            id = "ev_sunset",
            title = "Sunset Rush Kota",
            subtitle = "Ubah suasana ke Senja/Malam & nikmati lampu kota menyala.",
            badge = "BONUS",
            rewardIdr = 300_000L,
            rewardUsd = 30.0,
            rewardBc = 0.01,
            accentHex = 0xFFF5A623
        )
    )

    val npcMessages: List<NpcMessageSpec> = listOf(
        NpcMessageSpec(
            id = "msg_budi_welcome",
            senderName = "Pak Budi",
            senderRole = "Pedagang Desa",
            accentHex = 0xFFEB8726,
            body = "Selamat datang di City-Fictor! Cuaca hari ini cerah. Mampir ke alun-alun desa atau Kafe Desa dulu yuk!",
            timeLabel = "08:15",
            replies = listOf(
                MessageReply(
                    id = "rep_budi_go",
                    label = "Siap, arahkan ke Kafe Desa!",
                    responseText = "Mantap! GPS kamu sudah saya arahkan ke pintu Kafe Desa.",
                    setsWaypointId = "wp_cafe",
                    bonusIdr = 50_000L
                ),
                MessageReply(
                    id = "rep_budi_bridge",
                    label = "Langsung ke Jembatan Kota",
                    responseText = "Hati-hati di jembatan! Di sana kamu juga bisa mencoba mobil pribadi.",
                    setsWaypointId = "wp_bridge"
                )
            )
        ),
        NpcMessageSpec(
            id = "msg_raka_trade",
            senderName = "Raka",
            senderRole = "Trader BC",
            accentHex = 0xFF3E8FF0,
            body = "Bro, grafik candlestick BC/USD baru aja breakout! Cek tab Trading Pro di HP sebelum ketinggalan.",
            timeLabel = "09:40",
            replies = listOf(
                MessageReply(
                    id = "rep_raka_thanks",
                    label = "Oke, saya pantau sekarang",
                    responseText = "Sip, ini bonus modal kecil untuk latihan analisa PnL!",
                    bonusIdr = 75_000L
                )
            )
        ),
        NpcMessageSpec(
            id = "msg_sari_mart",
            senderName = "Sari",
            senderRole = "Barista & Guide",
            accentHex = 0xFFE6577A,
            body = "Pintu City Mart Showroom di Kota sekarang sudah bisa dimasuki! Mobil pribadimu juga terparkir dekat jalan utama.",
            timeLabel = "11:05",
            replies = listOf(
                MessageReply(
                    id = "rep_sari_car",
                    label = "Arahkan GPS ke Mobil!",
                    responseText = "Koordinat mobil pribadi sudah aktif di minimap GPS kamu.",
                    setsWaypointId = "wp_car"
                ),
                MessageReply(
                    id = "rep_sari_mart",
                    label = "Arahkan ke City Mart",
                    responseText = "Sampai ketemu di dalam Showroom!",
                    setsWaypointId = "wp_mart"
                )
            )
        ),
        NpcMessageSpec(
            id = "msg_dina_weather",
            senderName = "Dina",
            senderRole = "Kurir Jembatan",
            accentHex = 0xFF38C785,
            body = "Coba aktifkan cuaca Hujan di menu Shader atau tombol cuaca HUD — pantulan aspal kota kelihatan halus banget!",
            timeLabel = "14:20",
            replies = listOf(
                MessageReply(
                    id = "rep_dina_nice",
                    label = "Keren, terima kasih infonya!",
                    responseText = "Nikmati suasananya! Bonus ongkir kurir sudah saya kirim.",
                    bonusIdr = 60_000L
                )
            )
        )
    )

    val waypoints: List<WaypointTarget> = listOf(
        WaypointTarget("wp_budi", "Pak Budi (Desa)", -11.5f, 3.5f, SceneMode.EXTERIOR),
        WaypointTarget("wp_cafe", "Pintu Kafe Desa", -13.4f, 6.2f, SceneMode.EXTERIOR),
        WaypointTarget("wp_bridge", "Jembatan Desa–Kota", 0.0f, 0.0f, SceneMode.EXTERIOR),
        WaypointTarget("wp_car", "Mobil Pribadi", 6.2f, 3.2f, SceneMode.EXTERIOR),
        WaypointTarget("wp_mart", "City Mart Showroom", 14.2f, -10.2f, SceneMode.EXTERIOR),
        WaypointTarget("wp_plaza", "Monumen Plaza Kota", 17.2f, 0.0f, SceneMode.EXTERIOR)
    )

    val npcs: List<NpcDefinition> = listOf(
        NpcDefinition(
            id = "npc_budi",
            name = "Pak Budi",
            role = "Pedagang Desa",
            scene = SceneMode.EXTERIOR,
            homeX = -11.5f,
            homeZ = 3.5f,
            patrolRadius = 2.4f,
            jacketColor = floatArrayOf(0.86f, 0.48f, 0.16f),
            greeting = "Halo! Pasar desa sedang ramai. Coba masuk Kafe Desa atau seberangi jembatan ke kota!"
        ),
        NpcDefinition(
            id = "npc_sari",
            name = "Sari",
            role = "Barista Kota",
            scene = SceneMode.EXTERIOR,
            homeX = 11.5f,
            homeZ = -4.5f,
            patrolRadius = 2.5f,
            jacketColor = floatArrayOf(0.90f, 0.34f, 0.48f),
            greeting = "Selamat datang di City-Fictor! Masuk ke City Mart untuk lihat showroom."
        ),
        NpcDefinition(
            id = "npc_raka",
            name = "Raka",
            role = "Trader BC",
            scene = SceneMode.EXTERIOR,
            homeX = 15.5f,
            homeZ = 4.2f,
            patrolRadius = 2.0f,
            jacketColor = floatArrayOf(0.24f, 0.56f, 0.94f),
            greeting = "Grafik candlestick BC/USD aktif banget! Cek aplikasi Trading Pro di HP."
        ),
        NpcDefinition(
            id = "npc_dina",
            name = "Dina",
            role = "Kurir Jembatan",
            scene = SceneMode.EXTERIOR,
            homeX = 0.0f,
            homeZ = 1.6f,
            patrolRadius = 3.8f,
            jacketColor = floatArrayOf(0.22f, 0.78f, 0.52f),
            greeting = "Jembatan ini menghubungkan desa & kota. Bisa dilewati jalan kaki maupun mobil!"
        ),
        NpcDefinition(
            id = "npc_wulan",
            name = "Mbak Wulan",
            role = "Pemilik Kafe Desa",
            scene = SceneMode.INTERIOR_CAFE,
            homeX = 0.0f,
            homeZ = -3.4f,
            patrolRadius = 0.6f,
            jacketColor = floatArrayOf(0.94f, 0.62f, 0.24f),
            greeting = "Selamat datang di Kafe Desa! Nyaman kan di dalam? Istirahat sebentar sebelum lanjut ke kota."
        ),
        NpcDefinition(
            id = "npc_bima",
            name = "Bima",
            role = "Manajer City Mart",
            scene = SceneMode.INTERIOR_MART,
            homeX = 0.0f,
            homeZ = -3.4f,
            patrolRadius = 0.8f,
            jacketColor = floatArrayOf(0.08f, 0.78f, 0.72f),
            greeting = "Halo! Semua jaket, helm, visor, dan cat mobil bisa langsung kamu beli dari HP → Belanja."
        )
    )

    val portals: List<DoorPortal> = listOf(
        DoorPortal(
            id = "door_cafe_enter",
            label = "Masuk Kafe Desa",
            fromScene = SceneMode.EXTERIOR,
            toScene = SceneMode.INTERIOR_CAFE,
            x = -13.4f,
            z = 6.2f
        ),
        DoorPortal(
            id = "door_mart_enter",
            label = "Masuk City Mart",
            fromScene = SceneMode.EXTERIOR,
            toScene = SceneMode.INTERIOR_MART,
            x = 14.2f,
            z = -10.2f
        ),
        DoorPortal(
            id = "door_cafe_exit",
            label = "Keluar ke Desa",
            fromScene = SceneMode.INTERIOR_CAFE,
            toScene = SceneMode.EXTERIOR,
            x = 0.0f,
            z = 4.6f
        ),
        DoorPortal(
            id = "door_mart_exit",
            label = "Keluar ke Kota",
            fromScene = SceneMode.INTERIOR_MART,
            toScene = SceneMode.EXTERIOR,
            x = 0.0f,
            z = 4.6f
        )
    )

    val legalChecklist: List<LegalChecklistItem> = listOf(
        LegalChecklistItem(
            id = "leg_own",
            title = "Pastikan Hak & Lisensi Aset",
            description = "Gunakan hanya model, tekstur, suara, atau proyek yang kamu buat sendiri atau memiliki lisensi sah (CC0 / berbayar)."
        ),
        LegalChecklistItem(
            id = "leg_inspect",
            title = "Periksa Format Berkas Lokal",
            description = "Gunakan tombol Pemeriksa Berkas di bawah untuk mengecek nama, ukuran, dan header berkas tanpa izin penyimpanan luas."
        ),
        LegalChecklistItem(
            id = "leg_organize",
            title = "Kelompokkan per Kategori",
            description = "Pisahkan aset pribadimu menjadi folder Art/Characters, Art/Environment, Textures, Audio, Materials, dan Scripts."
        ),
        LegalChecklistItem(
            id = "leg_no_rip",
            title = "Hindari Dekompilasi Game Pihak Lain",
            description = "Jangan menggunakan APK pihak ketiga atau alat crack untuk mengekstrak kode sumber/aset berhak cipta tanpa izin."
        )
    )

    val browserDirectory: List<BrowserResult> = listOf(
        BrowserResult(
            title = "Panduan Trading Candlestick BC/USD & PnL",
            domain = "edukasi.city-fictor.local",
            snippet = "Gunakan tombol Garis / Candle di app Trading Pro untuk memantau harga pembukaan, tertinggi, terendah, dan penutupan.",
            queryTag = "trading bc kripto dolar candlestick"
        ),
        BrowserResult(
            title = "Peta Desa, Kafe, Jembatan, Mobil & City Mart",
            domain = "map.city-fictor.local",
            snippet = "Gunakan aplikasi GPS di HP untuk mengarahkan panah kompas menuju Kafe Desa, mobil pribadi, City Mart, atau Monumen Kota.",
            queryTag = "map desa kota jembatan kafe mart mobil gps"
        ),
        BrowserResult(
            title = "Cara Top Up DANA & Tukar Mata Uang Game",
            domain = "wallet.city-fictor.local",
            snippet = "Tambahkan Kas Game (Rp) dari DANA simulasi lalu tukar ke USD ($) atau BlockCoin (BC) kapan saja.",
            queryTag = "dana top up uang rp dolar saldo"
        ),
        BrowserResult(
            title = "Panduan Impor Aset Pribadi yang Legal",
            domain = "legal.city-fictor.local",
            snippet = "Buka app Aset Legal di HP untuk memeriksa metadata berkas lokal pribadimu (PNG, WAV, OBJ, GLB, atau UnityFS milik sendiri).",
            queryTag = "aset legal unity impor pribadi tekstur audio"
        )
    )

    const val USD_TO_IDR_RATE = 15_800.0
}

fun formatIdr(amount: Long): String {
    val neg = amount < 0
    val absStr = abs(amount).toString()
    val grouped = absStr.reversed().chunked(3).joinToString(".").reversed()
    return if (neg) "-Rp $grouped" else "Rp $grouped"
}

fun formatIdrCompact(amount: Long): String = when {
    abs(amount) >= 1_000_000L -> String.format(Locale.US, "Rp %.2fjt", amount / 1_000_000.0)
    abs(amount) >= 1_000L -> String.format(Locale.US, "Rp %.0frb", amount / 1_000.0)
    else -> "Rp $amount"
}

fun formatUsd(amount: Double): String = String.format(Locale.US, "$%.2f", amount)

fun formatBc(amount: Double): String = String.format(Locale.US, "%.4f BC", amount)

fun formatPrice(price: Double, currency: CurrencyType): String = when (currency) {
    CurrencyType.IDR -> formatIdr(price.toLong())
    CurrencyType.USD -> formatUsd(price)
    CurrencyType.BC -> formatBc(price)
}

fun accentColor(hex: Long): Color = Color(hex)
