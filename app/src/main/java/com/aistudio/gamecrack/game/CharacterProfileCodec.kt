package com.aistudio.gamecrack.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class CustomCharacterProfile(
    val displayName: String = "Petualang Kota",
    val jacketHex: Long = 0xFF14B8AD,
    val visorHex: Long = 0xFF00EBD6,
    val carPaintHex: Long = 0xFF0FC2B8,
    val headgear: HeadgearType = HeadgearType.NONE,
    val avatarFilePath: String? = null
)

object CharacterProfileCodec {
    private const val AVATAR_FILE_NAME = "player_avatar.jpg"

    fun encode(profile: CustomCharacterProfile): String {
        return JSONObject().apply {
            put("v", 1)
            put("name", profile.displayName.take(28))
            put("jacketHex", profile.jacketHex)
            put("visorHex", profile.visorHex)
            put("carPaintHex", profile.carPaintHex)
            put("headgear", profile.headgear.name)
        }.toString()
    }

    fun decode(raw: String, existingAvatarPath: String? = null): Result<CustomCharacterProfile> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.startsWith("{") && trimmed.length <= 16_000) {
            "Format berkas karakter JSON tidak valid."
        }
        val obj = JSONObject(trimmed)
        val hg = obj.optString("headgear").let { h ->
            runCatching { HeadgearType.valueOf(h) }.getOrNull()
        } ?: HeadgearType.NONE

        CustomCharacterProfile(
            displayName = obj.optString("name", "Petualang Kota").trim().ifBlank { "Petualang Kota" }.take(28),
            jacketHex = obj.optLong("jacketHex", 0xFF14B8AD),
            visorHex = obj.optLong("visorHex", 0xFF00EBD6),
            carPaintHex = obj.optLong("carPaintHex", 0xFF0FC2B8),
            headgear = hg,
            avatarFilePath = existingAvatarPath
        )
    }

    /**
     * Menyimpan foto karakter pilihan pengguna (via Photo Picker zero-permission)
     * ke penyimpanan internal aplikasi & mengambil warna dominan untuk jaket 3D.
     */
    suspend fun saveAvatarAndSampleColor(
        context: Context,
        uri: Uri
    ): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            } ?: error("Foto tidak dapat dibuka.")

            var sample = 1
            while ((boundsOpts.outWidth / sample) > 512 || (boundsOpts.outHeight / sample) > 512) {
                sample *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Format gambar tidak didukung.")

            val scaled = Bitmap.createScaledBitmap(bmp, 256, 256, true)
            if (scaled !== bmp) bmp.recycle()

            val dominantHex = sampleDominantColorHex(scaled)
            val outFile = File(context.filesDir, AVATAR_FILE_NAME)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            }
            scaled.recycle()

            outFile.absolutePath to dominantHex
        }
    }

    private fun sampleDominantColorHex(bmp: Bitmap): Long {
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        val step = 16
        var y = 24
        while (y < bmp.height - 24) {
            var x = 24
            while (x < bmp.width - 24) {
                val px = bmp.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val lum = (r + g + b) / 3
                if (lum in 35..235) {
                    rSum += r
                    gSum += g
                    bSum += b
                    count++
                }
                x += step
            }
            y += step
        }
        if (count == 0L) return 0xFF00D4B4
        val r = (rSum / count).coerceIn(30, 245)
        val g = (gSum / count).coerceIn(30, 245)
        val b = (bSum / count).coerceIn(30, 245)
        return (0xFFL shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun hexToFloatArray(hex: Long): FloatArray = floatArrayOf(
        ((hex shr 16) and 0xFFL) / 255f,
        ((hex shr 8) and 0xFFL) / 255f,
        (hex and 0xFFL) / 255f
    )
}
