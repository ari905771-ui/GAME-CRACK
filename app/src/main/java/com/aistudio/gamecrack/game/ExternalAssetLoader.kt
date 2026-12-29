package com.aistudio.gamecrack.game

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream
import kotlin.math.sqrt

enum class ExternalFileKind(val label: String) {
    OBJ_MODEL("Model 3D (.OBJ)"),
    GLB_MODEL("Model 3D (.GLB)"),
    GLTF_MODEL("Model 3D (.GLTF)"),
    FBX_MODEL("Model 3D (.FBX)"),
    ZIP_PACKAGE("Paket Model (.ZIP)"),
    FBX_MODEL("Model 3D (.FBX)"),
    ZIP_ARCHIVE("Arsip ZIP / Paket Model 3D"),
    TEXTURE_IMAGE("Tekstur Gambar"),
    CITY_JSON("Blueprint Kota (.JSON)"),
    CHARACTER_JSON("Profil Karakter (.JSON)"),
    OTHER_3D("Berkas Aset / Lainnya")
}

data class ImportedExternalAsset(
    val fileName: String,
    val kind: ExternalFileKind,
    val summary: String,
    val vertexCount: Int = 0,
    val triangleCount: Int = 0,
    val meshVertices: FloatArray? = null,
    val texturePath: String? = null,
    val dominantColorHex: Long? = null,
    val rawText: String? = null
)

object ExternalAssetLoader {
    private const val MAX_OBJ_BYTES = 8 * 1024 * 1024 // 8 MB safety limit
    private const val MAX_TRIANGLES = 12_000          // keeps 60 FPS on mobile GLES2
    private const val SAVED_OBJ_NAME = "imported_custom.obj"

    suspend fun inspectAndLoad(context: Context, uri: Uri): Result<ImportedExternalAsset> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveFileName(context, uri)
            val lower = fileName.lowercase()
            val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()

            when {
                lower.endsWith(".obj") || mime.contains("obj") -> loadObj(context, uri, fileName)
                lower.endsWith(".glb") || mime.contains("gltf-binary") -> loadGlbInfo(context, uri, fileName)
                lower.endsWith(".gltf") || mime.contains("gltf+json") -> loadGltfInfo(context, uri, fileName)
                lower.endsWith(".fbx") -> loadFbxInfo(context, uri, fileName)
                lower.endsWith(".zip") || mime.contains("zip") -> inspectZip(context, uri, fileName)
                lower.endsWith(".fbx") -> ImportedExternalAsset(fileName, ExternalFileKind.FBX_MODEL, "File FBX dikenali. Konversi ke GLB/GLTF atau OBJ diperlukan sebelum dirender.")
                lower.endsWith(".zip") || mime.contains("zip") -> inspectZip(context, uri, fileName)
                mime.startsWith("image/") || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") -> {
                    val (path, hex) = CharacterProfileCodec.saveAvatarAndSampleColor(context, uri).getOrThrow()
                    ImportedExternalAsset(
                        fileName = fileName,
                        kind = ExternalFileKind.TEXTURE_IMAGE,
                        summary = "Tekstur tersimpan & warna dominan diekstrak.",
                        texturePath = path,
                        dominantColorHex = hex
                    )
                }
                lower.endsWith(".json") || mime.contains("json") -> {
                    val raw = context.contentResolver.openInputStream(uri)?.use {
                        it.bufferedReader().readText()
                    }.orEmpty().take(64_000)
                    val isChar = raw.contains("\"jacketHex\"") || raw.contains("\"headgear\"")
                    val kind = if (isChar) ExternalFileKind.CHARACTER_JSON else ExternalFileKind.CITY_JSON
                    ImportedExternalAsset(
                        fileName = fileName,
                        kind = kind,
                        summary = if (isChar) "Profil karakter JSON siap diterapkan." else "Blueprint kota JSON siap dimuat.",
                        rawText = raw
                    )
                }
                else -> ImportedExternalAsset(
                    fileName = fileName,
                    kind = ExternalFileKind.OTHER_3D,
                    summary = "Berkas terdeteksi (${mime.ifBlank { "biner" }}). Gunakan pemeriksa header di Aset Legal."
                )
            }
        }
    }

    fun loadSavedObjIfPresent(context: Context): ImportedExternalAsset? {
        val f = File(context.filesDir, SAVED_OBJ_NAME)
        if (!f.exists() || f.length() == 0L || f.length() > MAX_OBJ_BYTES) return null
        return runCatching {
            val text = f.readText(Charsets.UTF_8)
            parseObjText(f.name, text)
        }.getOrNull()
    }

    private fun loadObj(context: Context, uri: Uri, fileName: String): ImportedExternalAsset {
        val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
            val buf = stream.readBytes()
            if (buf.size > MAX_OBJ_BYTES) error("Berkas .OBJ terlalu besar (maks 8 MB).")
            buf
        } ?: error("Tidak dapat membaca berkas .OBJ.")

        val text = bytes.toString(Charsets.UTF_8)
        val parsed = parseObjText(fileName, text)
        // Save copy locally so the custom 3D model persists across restarts
        runCatching {
            FileOutputStream(File(context.filesDir, SAVED_OBJ_NAME)).use { it.write(bytes) }
        }
        return parsed
    }

    /**
     * Real Wavefront .OBJ parser -> normalized centered interleaved FloatArray (px, py, pz, nx, ny, nz)
     */
    private fun parseObjText(fileName: String, text: String): ImportedExternalAsset {
        val positions = ArrayList<FloatArray>(512)
        val normals = ArrayList<FloatArray>(512)
        val outVerts = ArrayList<Float>(1024)
        var triCount = 0

        text.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith('#')) return@forEach
            when {
                line.startsWith("v ") -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 4) {
                        val x = parts[1].toFloatOrNull() ?: return@forEach
                        val y = parts[2].toFloatOrNull() ?: return@forEach
                        val z = parts[3].toFloatOrNull() ?: return@forEach
                        positions.add(floatArrayOf(x, y, z))
                    }
                }
                line.startsWith("vn ") -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 4) {
                        val x = parts[1].toFloatOrNull() ?: return@forEach
                        val y = parts[2].toFloatOrNull() ?: return@forEach
                        val z = parts[3].toFloatOrNull() ?: return@forEach
                        normals.add(floatArrayOf(x, y, z))
                    }
                }
                line.startsWith("f ") && triCount < MAX_TRIANGLES -> {
                    val parts = line.split(Regex("\\s+")).drop(1)
                    if (parts.size < 3) return@forEach
                    val indices = parts.mapNotNull { token ->
                        val split = token.split('/')
                        val vIdxRaw = split[0].toIntOrNull() ?: return@mapNotNull null
                        val vIdx = if (vIdxRaw > 0) vIdxRaw - 1 else positions.size + vIdxRaw
                        if (vIdx !in positions.indices) return@mapNotNull null
                        val nIdx = split.getOrNull(2)?.toIntOrNull()?.let { nRaw ->
                            val ni = if (nRaw > 0) nRaw - 1 else normals.size + nRaw
                            if (ni in normals.indices) ni else -1
                        } ?: -1
                        vIdx to nIdx
                    }
                    // Fan triangulation for tris, quads, ngons
                    for (i in 1 until indices.size - 1) {
                        if (triCount >= MAX_TRIANGLES) break
                        val a = positions[indices[0].first]
                        val b = positions[indices[i].first]
                        val c = positions[indices[i + 1].first]
                        val flatN = computeFaceNormal(a, b, c)
                        val na = if (indices[0].second >= 0) normals[indices[0].second] else flatN
                        val nb = if (indices[i].second >= 0) normals[indices[i].second] else flatN
                        val nc = if (indices[i + 1].second >= 0) normals[indices[i + 1].second] else flatN
                        outVerts.add(a[0]); outVerts.add(a[1]); outVerts.add(a[2])
                        outVerts.add(na[0]); outVerts.add(na[1]); outVerts.add(na[2])
                        outVerts.add(b[0]); outVerts.add(b[1]); outVerts.add(b[2])
                        outVerts.add(nb[0]); outVerts.add(nb[1]); outVerts.add(nb[2])
                        outVerts.add(c[0]); outVerts.add(c[1]); outVerts.add(c[2])
                        outVerts.add(nc[0]); outVerts.add(nc[1]); outVerts.add(nc[2])
                        triCount++
                    }
                }
            }
        }

        require(triCount > 0) { "Berkas .OBJ tidak memiliki geometri segitiga yang valid." }

        // Normalize bounding box: centered on X/Z, grounded on Y=0, max dimension = 4.2m
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (i in outVerts.indices step 6) {
            val x = outVerts[i]; val y = outVerts[i + 1]; val z = outVerts[i + 2]
            if (x < minX) minX = x; if (x > maxX) maxX = x
            if (y < minY) minY = y; if (y > maxY) maxY = y
            if (z < minZ) minZ = z; if (z > maxZ) maxZ = z
        }
        val cx = (minX + maxX) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val span = maxOf(maxX - minX, maxY - minY, maxZ - minZ, 0.001f)
        val normScale = 4.2f / span
        val arr = FloatArray(outVerts.size)
        for (i in outVerts.indices step 6) {
            arr[i] = (outVerts[i] - cx) * normScale
            arr[i + 1] = (outVerts[i + 1] - minY) * normScale
            arr[i + 2] = (outVerts[i + 2] - cz) * normScale
            arr[i + 3] = outVerts[i + 3]
            arr[i + 4] = outVerts[i + 4]
            arr[i + 5] = outVerts[i + 5]
        }

        return ImportedExternalAsset(
            fileName = fileName,
            kind = ExternalFileKind.OBJ_MODEL,
            summary = "Model 3D .OBJ dirender langsung! ($triCount segitiga, ${triCount * 3} vertex)",
            vertexCount = triCount * 3,
            triangleCount = triCount,
            meshVertices = arr
        )
    }

    private fun inspectZip(context: Context, uri: Uri, fileName: String): ImportedExternalAsset {
        val entries = ArrayList<String>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            java.util.zip.ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null && entries.size < 500) {
                    if (!entry.isDirectory) entries.add(entry.name)
                    entry = zip.nextEntry
                }
            }
        } ?: error("Tidak dapat membuka arsip ZIP.")
        val models = entries.filter { name ->
            val n = name.lowercase()
            n.endsWith(".obj") || n.endsWith(".glb") || n.endsWith(".gltf") ||
                n.endsWith(".fbx") || n.endsWith(".stl") || n.endsWith(".dae") || n.endsWith(".3ds")
        }
        val detail = if (models.isEmpty()) "Tidak ditemukan file model 3D yang dikenal di dalam ZIP."
            else "Model ditemukan: " + models.take(8).joinToString(", ") +
                if (models.size > 8) " dan ${models.size - 8} lainnya." else "."
        return ImportedExternalAsset(fileName, ExternalFileKind.ZIP_ARCHIVE,
            "ZIP dikenali (${entries.size} file). $detail Ekstrak model lalu impor format yang didukung.")
    }

    private fun loadGlbInfo(context: Context, uri: Uri, fileName: String): ImportedExternalAsset {
        val header = ByteArray(20)
        val read = context.contentResolver.openInputStream(uri)?.use { stream ->
            val hRead = stream.read(header)
            if (hRead < 20) error("Header GLB terlalu pendek.")
            val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val magic = bb.int // "glTF" = 0x46546C67
            val version = bb.int
            val totalLen = bb.int
            val chunkLen = bb.int
            val chunkType = bb.int // "JSON" = 0x4E4F534A
            val isGlb = magic == 0x46546C67
            val jsonSnippet = if (isGlb && chunkType == 0x4E4F534A && chunkLen in 2..200_000) {
                val jBytes = ByteArray(chunkLen)
                var got = 0
                while (got < chunkLen) {
                    val r = stream.read(jBytes, got, chunkLen - got)
                    if (r <= 0) break
                    got += r
                }
                jBytes.decodeToString(0, got)
            } else null

            val stats = jsonSnippet?.let { parseGltfStats(it) } ?: "versi $version, ${totalLen / 1024} KB"
            return ImportedExternalAsset(
                fileName = fileName,
                kind = ExternalFileKind.GLB_MODEL,
                summary = if (isGlb) "GLB dikenali: $stats" else "Berkas biner tidak diawali header glTF."
            )
        }
        return ImportedExternalAsset(fileName, ExternalFileKind.GLB_MODEL, "GLB dibaca ($read).")
    }

    private fun loadGltfInfo(context: Context, uri: Uri, fileName: String): ImportedExternalAsset {
        val raw = context.contentResolver.openInputStream(uri)?.use {
            it.bufferedReader().readText().take(200_000)
        }.orEmpty()
        val stats = parseGltfStats(raw)
        return ImportedExternalAsset(
            fileName = fileName,
            kind = ExternalFileKind.GLTF_MODEL,
            summary = "GLTF dikenali: $stats"
        )
    }

    private fun loadFbxInfo(context: Context, uri: Uri, fileName: String): ImportedExternalAsset {
        val header = context.contentResolver.openInputStream(uri)?.use { stream ->
            val bytes = ByteArray(23)
            val count = stream.read(bytes)
            bytes.decodeToString(0, count.coerceAtLeast(0))
        }.orEmpty()
        val valid = header.startsWith("Kaydara FBX Binary") || header.startsWith("; FBX")
        return ImportedExternalAsset(fileName, ExternalFileKind.FBX_MODEL,
            if (valid) "Format FBX dikenali. Impor geometri FBX langsung belum tersedia pada renderer ini."
            else "Ekstensi FBX terdeteksi, tetapi header file tidak cocok.")
    }

    private fun inspectZip(context: Context, uri: Uri, fileName: String): ImportedExternalAsset {
        val names = mutableListOf<String>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null && names.size < 2000) {
                    if (!entry.isDirectory) names.add(entry.name)
                    entry = zip.nextEntry
                }
            }
        } ?: error("Tidak dapat membuka arsip ZIP.")
        val models = names.filter {
            val n = it.lowercase()
            n.endsWith(".obj") || n.endsWith(".glb") || n.endsWith(".gltf") || n.endsWith(".fbx")
        }
        val preview = models.take(8).joinToString(", ")
        val summary = if (models.isEmpty())
            "ZIP terbaca (${names.size} file), tetapi tidak ditemukan OBJ/GLB/GLTF/FBX."
        else "ZIP terbaca (${names.size} file). Model ditemukan: $preview. Ekstraksi dan pemuatan model dari ZIP belum otomatis."
        return ImportedExternalAsset(fileName, ExternalFileKind.ZIP_PACKAGE, summary)
    }
    private fun parseGltfStats(jsonText: String): String = runCatching {
        val obj = JSONObject(jsonText)
        val meshes = obj.optJSONArray("meshes")?.length() ?: 0
        val nodes = obj.optJSONArray("nodes")?.length() ?: 0
        val mats = obj.optJSONArray("materials")?.length() ?: 0
        val tex = obj.optJSONArray("textures")?.length() ?: 0
        "$meshes mesh, $nodes node, $mats material, $tex tekstur"
    }.getOrDefault("JSON valid terdeteksi")

    private fun computeFaceNormal(a: FloatArray, b: FloatArray, c: FloatArray): FloatArray {
        val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
        val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
        val nx = uy * vz - uz * vy
        val ny = uz * vx - ux * vz
        val nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        return floatArrayOf(nx / len, ny / len, nz / len)
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0) ?: "berkas"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "berkas_eksternal"
    }
}
