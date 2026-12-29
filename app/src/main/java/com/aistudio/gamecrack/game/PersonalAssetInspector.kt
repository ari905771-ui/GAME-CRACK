package com.aistudio.gamecrack.game

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale

/**
 * Pemeriksa metadata berkas lokal pribadi berbasis Storage Access Framework (SAF).
 * Hanya membaca header ringan untuk identifikasi format tanpa izin penyimpanan luas
 * dan tanpa melakukan dekompilasi/ekstraksi aset pihak ketiga.
 */
class PersonalAssetInspector(private val context: Context) {

    suspend fun inspect(uri: Uri): Result<InspectedLocalFile> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = "berkas_pribadi"
            var reportedSize: Long? = null

            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx != -1 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    if (sizeIdx != -1 && !cursor.isNull(sizeIdx)) {
                        reportedSize = cursor.getLong(sizeIdx)
                    }
                }
            }

            val buf = ByteArray(256)
            val bytesRead = resolver.openInputStream(uri)?.use { stream ->
                var total = 0
                while (total < buf.size) {
                    val r = stream.read(buf, total, buf.size - total)
                    if (r == -1) break
                    total += r
                }
                total
            } ?: throw IOException("Tidak dapat membuka aliran berkas yang dipilih.")

            if (bytesRead <= 0) throw IOException("Berkas kosong.")
            val slice = buf.copyOf(bytesRead)
            val hexPreview = slice.take(24)
                .joinToString(" ") { String.format(Locale.US, "%02X", it) }

            val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            var unityVersion: String? = null
            val format = when {
                startsWithAscii(slice, "UnityFS") -> {
                    unityVersion = extractUnityFsEngineVersion(slice)
                    "Arsip UnityFS (Metadata Saja)"
                }
                bytesRead >= 4 && slice[0] == 0x67.toByte() && slice[1] == 0x6C.toByte() && slice[2] == 0x54.toByte() && slice[3] == 0x46.toByte() ->
                    "Model 3D glTF Binary (.glb)"
                bytesRead >= 4 && slice[0] == 0x89.toByte() && slice[1] == 0x50.toByte() && slice[2] == 0x4E.toByte() && slice[3] == 0x47.toByte() ->
                    "Tekstur / Gambar PNG"
                bytesRead >= 3 && slice[0] == 0xFF.toByte() && slice[1] == 0xD8.toByte() && slice[2] == 0xFF.toByte() ->
                    "Tekstur / Gambar JPEG"
                startsWithAscii(slice, "RIFF") -> "Audio WAV / WebP Container"
                startsWithAscii(slice, "OggS") -> "Audio OGG Vorbis"
                startsWithAscii(slice, "ID3") || (bytesRead >= 2 && slice[0] == 0xFF.toByte() && (slice[1].toInt() and 0xE0) == 0xE0) ->
                    "Audio MP3"
                bytesRead >= 4 && slice[0] == 0x50.toByte() && slice[1] == 0x4B.toByte() ->
                    if (ext == "apk") "Paket APK / ZIP" else "Arsip ZIP"
                ext == "obj" -> "Model 3D Wavefront OBJ"
                ext == "fbx" -> "Model 3D Autodesk FBX"
                ext == "glb" -> "Model 3D glTF Binary (.GLB)"
                ext == "gltf" -> "Model 3D glTF JSON (.GLTF)"
                ext == "zip" -> "Arsip ZIP (dapat berisi OBJ / GLB / GLTF / FBX)"
                ext == "stl" -> "Model 3D STL"
                ext == "dae" -> "Model 3D COLLADA"
                ext == "3ds" -> "Model 3D 3DS"
                else -> "Berkas Biner / Dokumen"
            }

            InspectedLocalFile(
                fileName = displayName,
                sizeBytes = reportedSize,
                detectedFormat = format,
                unityVersion = unityVersion,
                hexPreview = hexPreview
            )
        }
    }

    private fun extractUnityFsEngineVersion(bytes: ByteArray): String? {
        val startAfterSig = "UnityFS".length + 1 + 4
        if (startAfterSig >= bytes.size) return null
        val (_, afterPlayer) = readCStr(bytes, startAfterSig)
        if (afterPlayer == -1) return null
        val (engine, _) = readCStr(bytes, afterPlayer)
        return engine?.takeIf { it.isNotBlank() }
    }

    private fun readCStr(bytes: ByteArray, start: Int): Pair<String?, Int> {
        val sb = StringBuilder()
        var idx = start
        val maxEnd = (start + 64).coerceAtMost(bytes.size)
        while (idx < maxEnd) {
            val b = bytes[idx].toInt() and 0xFF
            if (b == 0) return sb.toString() to (idx + 1)
            if (b in 32..126) sb.append(b.toChar()) else return null to -1
            idx++
        }
        return null to -1
    }

    private fun startsWithAscii(bytes: ByteArray, prefix: String): Boolean {
        if (bytes.size < prefix.length) return false
        return prefix.indices.all { bytes[it] == prefix[it].code.toByte() }
    }

    companion object {
        fun formatBytes(sizeBytes: Long?): String {
            if (sizeBytes == null || sizeBytes < 0L) return "Tidak diketahui"
            if (sizeBytes < 1024L) return "$sizeBytes B"
            val kb = sizeBytes / 1024.0
            if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
            val mb = kb / 1024.0
            return String.format(Locale.US, "%.2f MB", mb)
        }
    }
}
