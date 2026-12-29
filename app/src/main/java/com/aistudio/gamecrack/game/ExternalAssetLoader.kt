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
    private const val MAX_GLB_BYTES = 32 * 1024 * 1024 // 32 MB safety limit
    private const val MAX_TRIANGLES = 12_000          // keeps 60 FPS on mobile GLES2
    private const val SAVED_OBJ_NAME = "imported_custom.obj"
    private const val SAVED_GLB_MESH_NAME = "imported_player.mesh"
    private const val MAX_SAVED_MESH_BYTES = MAX_TRIANGLES * 3 * 6 * 4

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
        val savedMesh = File(context.filesDir, SAVED_GLB_MESH_NAME)
        if (savedMesh.exists() && savedMesh.length() in 24..MAX_SAVED_MESH_BYTES.toLong() && savedMesh.length() % 4L == 0L) {
            runCatching {
                val bytes = savedMesh.readBytes()
                val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
                val vertices = FloatArray(bytes.size / 4) { buffer.float }
                require(vertices.size >= 18 && vertices.size % 6 == 0)
                ImportedExternalAsset(
                    fileName = "Imported GLB character",
                    kind = ExternalFileKind.GLB_MODEL,
                    summary = "Karakter GLB tersimpan dan siap dimainkan.",
                    vertexCount = vertices.size / 6,
                    triangleCount = vertices.size / 18,
                    meshVertices = vertices
                )
            }.getOrNull()?.let { return it }
        }
        val f = File(context.filesDir, SAVED_OBJ_NAME)
        if (!f.exists() || f.length() == 0L || f.length() > MAX_OBJ_BYTES) return null
        return runCatching { parseObjText(f.name, f.readText(Charsets.UTF_8)) }.getOrNull()
    }

    private fun savePlayerMesh(context: Context, vertices: FloatArray) {
        require(vertices.size >= 18 && vertices.size % 6 == 0)
        require(vertices.size.toLong() * 4L <= MAX_SAVED_MESH_BYTES.toLong())
        val bytes = ByteBuffer.allocate(vertices.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        vertices.forEach(bytes::putFloat)
        FileOutputStream(File(context.filesDir, SAVED_GLB_MESH_NAME)).use { it.write(bytes.array()) }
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
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Tidak dapat membaca berkas GLB.")
        require(bytes.size in 20..MAX_GLB_BYTES) { "Berkas GLB kosong atau terlalu besar (maks 32 MB)." }
        val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(header.int == 0x46546C67) { "Header GLB tidak valid." }
        val version = header.int
        require(version == 2) { "GLB versi $version belum didukung; gunakan glTF 2.0." }
        val declaredLength = header.int
        require(declaredLength <= bytes.size && declaredLength >= 20) { "Ukuran GLB tidak valid." }
        val jsonLength = header.int
        val jsonType = header.int
        require(jsonType == 0x4E4F534A && jsonLength in 2..200_000 && header.position() + jsonLength <= declaredLength) {
            "Chunk JSON GLB tidak valid."
        }
        val jsonBytes = ByteArray(jsonLength)
        header.get(jsonBytes)
        val json = JSONObject(jsonBytes.decodeToString().trimEnd('\u0000', ' ', '\n', '\r', '\t'))
        require(header.position() + 8 <= declaredLength) { "Chunk BIN GLB tidak ditemukan." }
        val binLength = header.int
        val binType = header.int
        require(binType == 0x004E4942 && binLength >= 0 && header.position().toLong() + binLength <= declaredLength) {
            "Chunk BIN GLB tidak valid."
        }
        val bin = ByteBuffer.wrap(bytes, header.position(), binLength).slice().order(ByteOrder.LITTLE_ENDIAN)
        val bufferViews = json.optJSONArray("bufferViews") ?: error("GLB tidak memiliki bufferViews.")
        val accessors = json.optJSONArray("accessors") ?: error("GLB tidak memiliki accessors.")
        val meshes = json.optJSONArray("meshes") ?: error("GLB tidak memiliki mesh.")

        fun accessorInfo(index: Int): Triple<JSONObject, Int, Int> {
            require(index in 0 until accessors.length()) { "Accessor GLB di luar batas." }
            val accessor = accessors.getJSONObject(index)
            val viewIndex = accessor.optInt("bufferView", -1)
            require(viewIndex in 0 until bufferViews.length()) { "BufferView GLB tidak valid." }
            val view = bufferViews.getJSONObject(viewIndex)
            val componentType = accessor.optInt("componentType")
            val components = when (accessor.optString("type")) {
                "SCALAR" -> 1
                "VEC2" -> 2
                "VEC3" -> 3
                "VEC4" -> 4
                else -> error("Tipe accessor GLB belum didukung.")
            }
            val componentBytes = when (componentType) {
                5121 -> 1
                5123 -> 2
                5125, 5126 -> 4
                else -> error("Tipe komponen GLB belum didukung.")
            }
            val offset = view.optInt("byteOffset", 0) + accessor.optInt("byteOffset", 0)
            val stride = view.optInt("byteStride", componentBytes * components)
            require(offset >= 0 && stride >= componentBytes * components && offset < bin.limit()) {
                "Offset/stride accessor GLB tidak valid."
            }
            return Triple(accessor, offset, stride)
        }
        fun readFloat(info: Triple<JSONObject, Int, Int>, element: Int, component: Int): Float {
            val (accessor, offset, stride) = info
            val byteOffset = offset + element * stride + component * 4
            require(accessor.optInt("componentType") == 5126 && byteOffset >= 0 && byteOffset + 4 <= bin.limit()) {
                "Data vertex GLB harus berupa float yang valid."
            }
            return bin.getFloat(byteOffset)
        }
        fun readIndex(info: Triple<JSONObject, Int, Int>, element: Int): Int {
            val (accessor, offset, stride) = info
            val byteOffset = offset + element * stride
            require(byteOffset >= 0 && byteOffset < bin.limit()) { "Indeks GLB di luar batas." }
            return when (accessor.optInt("componentType")) {
                5121 -> bin.get(byteOffset).toInt() and 0xff
                5123 -> bin.getShort(byteOffset).toInt() and 0xffff
                5125 -> bin.getInt(byteOffset)
                else -> error("Format indeks GLB tidak didukung.")
            }
        }

        val out = ArrayList<Float>(MAX_TRIANGLES * 18)
        var triangleCount = 0
        for (meshIndex in 0 until meshes.length()) {
            val primitives = meshes.getJSONObject(meshIndex).optJSONArray("primitives") ?: continue
            for (primitiveIndex in 0 until primitives.length()) {
                if (triangleCount >= MAX_TRIANGLES) break
                val primitive = primitives.getJSONObject(primitiveIndex)
                if (primitive.optInt("mode", 4) != 4) continue
                val attributes = primitive.optJSONObject("attributes") ?: continue
                val positionIndex = attributes.optInt("POSITION", -1)
                if (positionIndex < 0) continue
                val positions = accessorInfo(positionIndex)
                val vertexCount = positions.first.optInt("count")
                if (vertexCount <= 0) continue
                val normals = attributes.optInt("NORMAL", -1).takeIf { it >= 0 }?.let(::accessorInfo)
                val indexInfo = primitive.optInt("indices", -1).takeIf { it >= 0 }?.let(::accessorInfo)
                val indexCount = indexInfo?.first?.optInt("count") ?: vertexCount
                val usableCount = minOf(indexCount, (MAX_TRIANGLES - triangleCount) * 3)
                var cursor = 0
                while (cursor + 2 < usableCount) {
                    val ia = indexInfo?.let { readIndex(it, cursor) } ?: cursor
                    val ib = indexInfo?.let { readIndex(it, cursor + 1) } ?: cursor + 1
                    val ic = indexInfo?.let { readIndex(it, cursor + 2) } ?: cursor + 2
                    cursor += 3
                    if (ia !in 0 until vertexCount || ib !in 0 until vertexCount || ic !in 0 until vertexCount) continue
                    val a = floatArrayOf(readFloat(positions, ia, 0), readFloat(positions, ia, 1), readFloat(positions, ia, 2))
                    val b = floatArrayOf(readFloat(positions, ib, 0), readFloat(positions, ib, 1), readFloat(positions, ib, 2))
                    val c = floatArrayOf(readFloat(positions, ic, 0), readFloat(positions, ic, 1), readFloat(positions, ic, 2))
                    val flat = computeFaceNormal(a, b, c)
                    val na = normals?.let { floatArrayOf(readFloat(it, ia, 0), readFloat(it, ia, 1), readFloat(it, ia, 2)) } ?: flat
                    val nb = normals?.let { floatArrayOf(readFloat(it, ib, 0), readFloat(it, ib, 1), readFloat(it, ib, 2)) } ?: flat
                    val nc = normals?.let { floatArrayOf(readFloat(it, ic, 0), readFloat(it, ic, 1), readFloat(it, ic, 2)) } ?: flat
                    for ((point, normal) in listOf(a to na, b to nb, c to nc)) {
                        out.add(point[0]); out.add(point[1]); out.add(point[2])
                        out.add(normal[0]); out.add(normal[1]); out.add(normal[2])
                    }
                    triangleCount++
                }
            }
        }
        require(triangleCount > 0) { "GLB valid, tetapi tidak ditemukan segitiga mesh yang dapat dirender." }
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (i in out.indices step 6) {
            minX = minOf(minX, out[i]); maxX = maxOf(maxX, out[i])
            minY = minOf(minY, out[i + 1]); maxY = maxOf(maxY, out[i + 1])
            minZ = minOf(minZ, out[i + 2]); maxZ = maxOf(maxZ, out[i + 2])
        }
        val centerX = (minX + maxX) * 0.5f
        val centerZ = (minZ + maxZ) * 0.5f
        val scale = 4.2f / maxOf(maxX - minX, maxY - minY, maxZ - minZ, 0.001f)
        val vertices = FloatArray(out.size)
        for (i in out.indices step 6) {
            vertices[i] = (out[i] - centerX) * scale
            vertices[i + 1] = (out[i + 1] - minY) * scale
            vertices[i + 2] = (out[i + 2] - centerZ) * scale
            vertices[i + 3] = out[i + 3]
            vertices[i + 4] = out[i + 4]
            vertices[i + 5] = out[i + 5]
        }
        val stats = meshes.length().toString() + " mesh, " + triangleCount + " segitiga dirender (batas performa 12.000)"
        savePlayerMesh(context, vertices)
        return ImportedExternalAsset(
            fileName = fileName,
            kind = ExternalFileKind.GLB_MODEL,
            summary = "Model GLB karakter berhasil dimuat: $stats. Geometri statis; animasi rig dan tekstur belum diterapkan.",
            vertexCount = triangleCount * 3,
            triangleCount = triangleCount,
            meshVertices = vertices
        )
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
