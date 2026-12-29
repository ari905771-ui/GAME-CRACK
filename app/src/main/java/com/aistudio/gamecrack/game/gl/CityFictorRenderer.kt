package com.aistudio.gamecrack.game.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.aistudio.gamecrack.game.CityFictorSetup
import com.aistudio.gamecrack.game.CityWorldConfig
import com.aistudio.gamecrack.game.CompoundPart
import com.aistudio.gamecrack.game.GameCatalog
import com.aistudio.gamecrack.game.HeadgearType
import com.aistudio.gamecrack.game.MapMergeMode
import com.aistudio.gamecrack.game.PlacedWorldObject
import com.aistudio.gamecrack.game.ProjectedMarker
import com.aistudio.gamecrack.game.SceneMode
import com.aistudio.gamecrack.game.TimeOfDayPreset
import com.aistudio.gamecrack.game.VehicleMode
import com.aistudio.gamecrack.game.WeatherPreset
import com.aistudio.gamecrack.game.WorldBuilderCatalog
import com.aistudio.gamecrack.game.WorldObjectType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class CityFictorRenderer(
    private val setup: CityFictorSetup,
    private val onMarkersUpdated: (List<ProjectedMarker>) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var shader: SmoothShaderProgram
    private lateinit var skyShader: SkyGradientProgram
    private lateinit var boxMesh: GlMesh
    private lateinit var sphereMesh: GlMesh
    private lateinit var cylinderMesh: GlMesh
    private lateinit var roofMesh: GlMesh
    private lateinit var discMesh: GlMesh
    private var customObjMesh: GlMesh? = null
    private var builtObjVersion: Int = -1
    private lateinit var skyQuad: FloatBuffer

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tmpVec = FloatArray(4)

    private var viewportW = 1
    private var viewportH = 1
    private var lastFrameNs = 0L
    private var markerEmitAccum = 0f

    private var camX = 0f
    private var camY = 6f
    private var camZ = 14f

    private var isMidRangeMaliGpu = false
    private var rainSeeds = createRainSeeds(54)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        // Helio G99 devices commonly expose the Mali-G57 MC2 renderer.
        // Use fewer tessellation segments and rain streaks on this GPU tier.
        val gpuName = GLES20.glGetString(GLES20.GL_RENDERER).orEmpty().lowercase()
        isMidRangeMaliGpu = gpuName.contains("mali-g57") || gpuName.contains("mali-g52")
        rainSeeds = createRainSeeds(if (isMidRangeMaliGpu) 30 else 54)

        shader = SmoothShaderProgram()
        skyShader = SkyGradientProgram()
        boxMesh = MeshBuilder.createUnitBox()
        sphereMesh = if (isMidRangeMaliGpu) MeshBuilder.createSmoothSphere(10, 14) else MeshBuilder.createSmoothSphere(14, 18)
        cylinderMesh = MeshBuilder.createSmoothCylinder(if (isMidRangeMaliGpu) 10 else 14)
        roofMesh = MeshBuilder.createPitchedRoof()
        discMesh = MeshBuilder.createDisc(if (isMidRangeMaliGpu) 12 else 18)

        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, -1f, 1f, 1f, -1f, 1f, 1f)
        skyQuad = ByteBuffer.allocateDirect(quad.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(quad)
                position(0)
            }
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportW, viewportH)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, aspect, 0.25f, 140f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs

        setup.step(dt)
        val t = setup.worldTimeSec
        val tod = setup.timeOfDay
        val weather = setup.weather
        val scene = setup.sceneMode

        val nightFactor = when (tod) {
            TimeOfDayPreset.DAY -> 0f
            TimeOfDayPreset.SUNSET -> 0.52f
            TimeOfDayPreset.NIGHT -> 1.0f
        }
        val rainFactor = if (weather == WeatherPreset.RAIN) 1f else 0f
        val cloudyFactor = when (weather) {
            WeatherPreset.SUNNY -> 0f
            WeatherPreset.CLOUDY -> 0.45f
            WeatherPreset.RAIN -> 0.7f
        }

        // Dynamic sky & lighting palette
        val topSky: FloatArray
        val horizonSky: FloatArray
        val lightDir: FloatArray
        val skyAmb: FloatArray
        val groundAmb: FloatArray
        val sunCol: FloatArray
        val baseFogDensity: Float

        when (tod) {
            TimeOfDayPreset.DAY -> {
                topSky = lerpVec3(floatArrayOf(0.16f, 0.52f, 0.88f), floatArrayOf(0.28f, 0.34f, 0.42f), cloudyFactor)
                horizonSky = lerpVec3(floatArrayOf(0.72f, 0.88f, 0.96f), floatArrayOf(0.46f, 0.52f, 0.58f), cloudyFactor)
                lightDir = floatArrayOf(0.55f, 0.82f, 0.45f)
                skyAmb = lerpVec3(floatArrayOf(0.72f, 0.86f, 1.0f), floatArrayOf(0.52f, 0.58f, 0.66f), cloudyFactor)
                groundAmb = floatArrayOf(0.26f, 0.32f, 0.28f)
                sunCol = lerpVec3(floatArrayOf(1.0f, 0.97f, 0.88f), floatArrayOf(0.68f, 0.74f, 0.82f), cloudyFactor)
                baseFogDensity = 0.011f + cloudyFactor * 0.008f
            }
            TimeOfDayPreset.SUNSET -> {
                topSky = lerpVec3(floatArrayOf(0.18f, 0.16f, 0.42f), floatArrayOf(0.14f, 0.14f, 0.24f), cloudyFactor)
                horizonSky = lerpVec3(floatArrayOf(0.96f, 0.52f, 0.28f), floatArrayOf(0.48f, 0.34f, 0.30f), cloudyFactor)
                lightDir = floatArrayOf(-0.82f, 0.34f, 0.46f)
                skyAmb = floatArrayOf(0.88f, 0.56f, 0.44f)
                groundAmb = floatArrayOf(0.20f, 0.16f, 0.22f)
                sunCol = floatArrayOf(0.98f, 0.64f, 0.36f)
                baseFogDensity = 0.014f + cloudyFactor * 0.007f
            }
            TimeOfDayPreset.NIGHT -> {
                topSky = floatArrayOf(0.03f, 0.05f, 0.12f)
                horizonSky = floatArrayOf(0.08f, 0.16f, 0.26f)
                lightDir = floatArrayOf(0.35f, 0.80f, -0.45f)
                skyAmb = floatArrayOf(0.26f, 0.42f, 0.68f)
                groundAmb = floatArrayOf(0.08f, 0.10f, 0.14f)
                sunCol = floatArrayOf(0.56f, 0.72f, 0.96f)
                baseFogDensity = 0.015f + cloudyFactor * 0.006f
            }
        }

        // Sun-shifted directional shadow offset
        val shadowOffX = -lightDir[0] * 0.42f
        val shadowOffZ = -lightDir[2] * 0.42f

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (scene == SceneMode.EXTERIOR) {
            drawSkyGradient(topSky, horizonSky)
        } else {
            drawSkyGradient(
                floatArrayOf(0.09f, 0.12f, 0.16f),
                if (scene == SceneMode.INTERIOR_CAFE) floatArrayOf(0.24f, 0.16f, 0.11f) else floatArrayOf(0.10f, 0.18f, 0.24f)
            )
        }

        // Camera follow (orbit preview / walking / driving zoomed-back / cozy interior)
        val lookX: Float
        val lookY: Float
        val lookZ: Float
        when {
            setup.previewOrbitMode && scene == SceneMode.EXTERIOR -> {
                val angle = t * 0.18f
                val orbitScale = setup.worldConfig.cityScale.coerceIn(0.85f, 1.65f)
                camX = cos(angle) * 23.0f * orbitScale
                camY = (12.2f + sin(t * 0.3f) * 1.1f) * orbitScale
                camZ = sin(angle) * 21.0f * orbitScale
                lookX = 2.0f; lookY = 2.0f * setup.worldConfig.buildingHeightScale.coerceAtMost(1.5f); lookZ = 0f
            }
            scene != SceneMode.EXTERIOR -> {
                val yawRad = (setup.camYawDeg * PI / 180.0).toFloat()
                val targetX = setup.playerX - sin(yawRad) * 5.2f
                val targetY = 3.2f
                val targetZ = setup.playerZ + cos(yawRad) * 5.2f
                val sm = (dt * 10f).coerceAtMost(1f)
                camX += (targetX - camX) * sm
                camY += (targetY - camY) * sm
                camZ += (targetZ - camZ) * sm
                lookX = setup.playerX; lookY = 1.45f; lookZ = setup.playerZ
            }
            else -> {
                val yawRad = (setup.camYawDeg * PI / 180.0).toFloat()
                val pitchRad = (setup.camPitchDeg * PI / 180.0).toFloat()
                val dist = if (setup.isDriving) 12.4f else 9.2f
                val targetX = setup.playerX - sin(yawRad) * cos(pitchRad) * dist
                val targetY = setup.playerY + (if (setup.isDriving) 3.0f else 2.1f) + sin(pitchRad) * dist
                val targetZ = setup.playerZ + cos(yawRad) * cos(pitchRad) * dist
                val sm = (dt * 8.5f).coerceAtMost(1f)
                camX += (targetX - camX) * sm
                camY += (targetY - camY) * sm
                camZ += (targetZ - camZ) * sm
                lookX = setup.playerX; lookY = setup.playerY + 1.55f; lookZ = setup.playerZ
            }
        }

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        shader.use()
        GLES20.glUniform3f(shader.uLightDir, lightDir[0], lightDir[1], lightDir[2])
        GLES20.glUniform3f(shader.uSkyColor, skyAmb[0], skyAmb[1], skyAmb[2])
        GLES20.glUniform3f(shader.uGroundColor, groundAmb[0], groundAmb[1], groundAmb[2])
        GLES20.glUniform3f(shader.uSunColor, sunCol[0], sunCol[1], sunCol[2])
        GLES20.glUniform3f(shader.uFogColor, horizonSky[0], horizonSky[1], horizonSky[2])
        GLES20.glUniform3f(shader.uCameraPos, camX, camY, camZ)
        GLES20.glUniform1f(shader.uFogDensity, if (scene == SceneMode.EXTERIOR) baseFogDensity else 0.008f)
        GLES20.glUniform1f(shader.uWetness, if (scene == SceneMode.EXTERIOR) rainFactor else 0f)

        if (scene == SceneMode.EXTERIOR) {
            val cfg = setup.worldConfig
            drawClouds(t, cloudyFactor, nightFactor)
            drawFlyingBirds(t, nightFactor)
            drawWorldTerrain(t, nightFactor, cfg)
            drawBridge()
            drawVillageZone(t, nightFactor, shadowOffX, shadowOffZ, cfg)
            drawCityZone(t, nightFactor, shadowOffX, shadowOffZ, cfg)
            drawPlacedWorldObjects(t, nightFactor, shadowOffX, shadowOffZ, cfg)
            if (setup.buildModeActive && !setup.previewOrbitMode) {
                drawBuildGhost(t, nightFactor)
            }
            drawPortalBeacons(t)
            drawCustomImportedObj(t, nightFactor, shadowOffX, shadowOffZ)
            drawPersonalCar(nightFactor + rainFactor * 0.4f, shadowOffX, shadowOffZ)
            drawPersonalMotorbike(nightFactor + rainFactor * 0.4f, shadowOffX, shadowOffZ)
        } else {
            drawInteriorRoom(scene, t)
        }

        // NPCs in active scene
        for (npc in setup.npcs) {
            if (npc.scene != scene) continue
            drawCharacter(
                x = npc.x, y = npc.y, z = npc.z,
                yawDeg = npc.yawDeg, walkPhase = npc.walkPhase, moveAmt = if (scene == SceneMode.EXTERIOR) 0.65f else 0.3f,
                jacketColor = npc.jacketColor,
                visorColor = floatArrayOf(0.85f, 0.90f, 0.95f),
                headgear = HeadgearType.NONE,
                hasPhone = false, hasDrone = false,
                t = t, nightFactor = nightFactor,
                shadowOffX = shadowOffX, shadowOffZ = shadowOffZ
            )
        }

        // Player character (hidden inside enclosed car; visible riding on motorbike)
        if (setup.activeVehicleMode != VehicleMode.CAR) {
            val ridingBike = setup.activeVehicleMode == VehicleMode.MOTORBIKE
            val importedPlayer = ensureImportedCharacterMesh()
            if (importedPlayer != null) {
                // The uploaded GLB is normalized to 4.2 world units high.
                // Keep the original mesh centered on the player and rotate with movement.
                val playerY = setup.playerY + (if (ridingBike) 0.46f else 0f)
                val shadowScale = 0.78f
                drawMesh(
                    discMesh, setup.playerX + shadowOffX * 0.6f,
                    setup.groundHeightAt(setup.playerX, setup.playerZ) + 0.035f,
                    setup.playerZ + shadowOffZ * 0.6f,
                    shadowScale, 1f, shadowScale, 0f, 0.04f, 0.06f, 0.08f, alpha = 0.42f
                )
                drawMesh(
                    importedPlayer, setup.playerX, playerY, setup.playerZ,
                    0.5f, 0.5f, 0.5f, setup.playerYawDeg,
                    0.92f, 0.90f, 0.86f, shininess = 34f, spec = 0.22f, rim = 0.18f
                )
            } else {
                drawCharacter(
                    x = setup.playerX,
                    y = setup.playerY + (if (ridingBike) 0.46f else 0f),
                    z = setup.playerZ,
                    yawDeg = setup.playerYawDeg,
                    walkPhase = if (ridingBike) 0f else setup.walkPhase,
                    moveAmt = if (ridingBike) 0f else setup.currentMoveAmount,
                    jacketColor = setup.customJacketOverride ?: setup.playerJacketColor,
                    visorColor = setup.customVisorOverride ?: setup.playerVisorColor,
                    headgear = setup.playerHeadgear,
                    hasPhone = setup.isPhoneRaised && !ridingBike,
                    hasDrone = setup.hasHoverDrone,
                    t = t, nightFactor = nightFactor,
                    shadowOffX = shadowOffX, shadowOffZ = shadowOffZ
                )
            }
        }

        // 3D Slanted Rain Streaks when raining outdoors
        if (scene == SceneMode.EXTERIOR && weather == WeatherPreset.RAIN) {
            drawRainParticles(t)
        }

        markerEmitAccum += dt
        if (markerEmitAccum >= 0.05f) {
            markerEmitAccum = 0f
            emitProjectedMarkers()
        }
    }

    private fun drawSkyGradient(top: FloatArray, horizon: FloatArray) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glUseProgram(skyShader.programId)
        GLES20.glUniform3f(skyShader.uTopColor, top[0], top[1], top[2])
        GLES20.glUniform3f(skyShader.uHorizonColor, horizon[0], horizon[1], horizon[2])
        skyQuad.position(0)
        GLES20.glEnableVertexAttribArray(skyShader.aPosition)
        GLES20.glVertexAttribPointer(skyShader.aPosition, 2, GLES20.GL_FLOAT, false, 8, skyQuad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun drawClouds(t: Float, cloudyFactor: Float, nightFactor: Float) {
        val brightness = (0.96f - cloudyFactor * 0.34f - nightFactor * 0.58f).coerceIn(0.22f, 0.98f)
        val cloudCoords = listOf(-22f to -14f, -6f to -20f, 12f to -18f, 20f to 10f, -14f to 18f, 4f to 22f)
        cloudCoords.forEachIndexed { idx, (bx, bz) ->
            val driftX = ((bx + t * (0.45f + idx * 0.08f) + 32f) % 64f) - 32f
            drawMesh(sphereMesh, driftX, 20f + (idx % 2) * 1.5f, bz, 8.5f, 2.1f, 5.2f, 0f, brightness, brightness, brightness + 0.04f, rim = 0.25f, alpha = 0.85f)
            drawMesh(sphereMesh, driftX + 2.8f, 19.6f + (idx % 2) * 1.5f, bz + 0.6f, 5.5f, 1.8f, 4.0f, 0f, brightness, brightness, brightness + 0.04f, rim = 0.2f, alpha = 0.85f)
        }
    }

    private fun drawFlyingBirds(t: Float, nightFactor: Float) {
        val birdBrightness = (0.94f - nightFactor * 0.45f).coerceIn(0.38f, 0.96f)
        for (i in 0 until 7) {
            val radius = 10f + (i % 3) * 6.5f
            val speed = 0.34f + (i % 4) * 0.06f
            val ang = t * speed + i * 0.9f
            val bx = cos(ang) * radius + (if (i % 2 == 0) -6f else 6f)
            val bz = sin(ang) * radius * 0.82f
            val by = 10.5f + (i % 3) * 2.2f + sin(t * 2.1f + i) * 0.6f
            val yaw = -(ang * 180f / PI.toFloat())
            val flap = sin(t * 9.5f + i * 1.7f) * 0.24f
            // Body
            drawMesh(boxMesh, bx, by, bz, 0.22f, 0.14f, 0.56f, yaw, birdBrightness * 0.3f, birdBrightness * 0.34f, birdBrightness * 0.4f)
            // Left & right flapping wings
            val rad = (yaw * PI / 180.0).toFloat()
            val rx = cos(rad)
            val rz = sin(rad)
            drawMesh(boxMesh, bx - rx * 0.46f, by + 0.08f + flap, bz - rz * 0.46f, 0.68f, 0.07f, 0.24f, yaw, birdBrightness, birdBrightness, birdBrightness)
            drawMesh(boxMesh, bx + rx * 0.46f, by + 0.08f + flap, bz + rz * 0.46f, 0.68f, 0.07f, 0.24f, yaw, birdBrightness, birdBrightness, birdBrightness)
        }
    }

    private fun createRainSeeds(count: Int): List<FloatArray> = List(count) { idx ->
        floatArrayOf(
            ((idx * 37) % 100) / 100f * 26f - 13f,
            ((idx * 53) % 100) / 100f * 12f,
            ((idx * 71) % 100) / 100f * 26f - 13f
        )
    }

    private fun drawRainParticles(t: Float) {
        for (seed in rainSeeds) {
            val rx = setup.playerX + seed[0]
            val ry = 12f - ((seed[1] + t * 18.5f) % 12f)
            val rz = setup.playerZ + seed[2]
            drawMesh(boxMesh, rx, ry, rz, 0.045f, 0.85f, 0.045f, 0f, 0.68f, 0.86f, 1.0f, emissive = 0.35f, alpha = 0.55f)
        }
    }

    private fun drawWorldTerrain(t: Float, nightFactor: Float, cfg: CityWorldConfig) {
        val sc = cfg.cityScale
        val westUrban = cfg.mergeMode == MapMergeMode.MEGA_CITY
        val eastGreen = cfg.mergeMode == MapMergeMode.GREEN_VILLAGE

        // Outer skirt ground
        val outerR = if (westUrban) 0.18f else 0.16f
        val outerG = if (westUrban) 0.24f else 0.36f
        val outerB = if (westUrban) 0.30f else 0.22f
        drawMesh(boxMesh, 0f, -0.7f, 0f, 120f * sc, 0.4f, 120f * sc, 0f, outerR, outerG, outerB, shininess = 8f, spec = 0.05f, rim = 0f)

        // West side (Village or merged Mega-City)
        val westW = 24.5f * sc
        val westZ = 52f * sc
        val westX = -(2.25f + westW * 0.5f)
        if (westUrban) {
            drawMesh(boxMesh, westX, -0.25f, 0f, westW, 0.5f, westZ, 0f, 0.34f, 0.38f, 0.44f, shininess = 20f, spec = 0.18f, rim = 0.06f)
            drawMesh(boxMesh, -9.5f, -0.01f, 0f, 4.6f, 0.06f, westZ, 0f, 0.17f, 0.20f, 0.24f, shininess = 32f, spec = 0.25f, rim = 0.05f)
        } else {
            drawMesh(boxMesh, westX, -0.25f, 0f, westW, 0.5f, westZ, 0f, 0.26f, 0.58f, 0.30f, shininess = 10f, spec = 0.06f, rim = 0.05f)
        }
        drawMesh(boxMesh, -7.2f, -0.02f, 0f, 9.6f, 0.08f, 3.6f, 0f, if (westUrban) 0.20f else 0.62f, if (westUrban) 0.23f else 0.56f, if (westUrban) 0.28f else 0.46f, shininess = 16f, spec = 0.1f, rim = 0.04f)
        drawMesh(discMesh, -11.0f, 0.02f, 0f, 9.6f, 1f, 9.6f, 0f, if (westUrban) 0.42f else 0.66f, if (westUrban) 0.48f else 0.60f, if (westUrban) 0.56f else 0.48f, shininess = 14f, spec = 0.1f, rim = 0.03f)

        // Central River (stretched with cityScale) + animated flowing water ripples
        val shimmer = 0.06f * sin(t * 2.2f)
        drawMesh(boxMesh, 0f, -0.34f, 0f, 4.9f, 0.3f, 56f * sc, 0f, 0.08f, 0.54f + shimmer, 0.72f + shimmer * 0.5f, shininess = 64f, spec = 0.85f, rim = 0.35f, emissive = 0.08f + nightFactor * 0.1f)
        for (r in 0 until 9) {
            val zOff = ((r * 6.4f + t * 3.8f) % (50f * sc)) - (25f * sc)
            val xOff = if (r % 2 == 0) -0.9f else 0.9f
            drawMesh(boxMesh, xOff, -0.17f, zOff, 0.32f, 0.03f, 2.2f, 0f, 0.78f, 0.96f, 1.0f, emissive = 0.28f, alpha = 0.52f)
        }
        drawMesh(boxMesh, -2.55f, -0.16f, 0f, 0.7f, 0.3f, 54f * sc, 0f, 0.72f, 0.66f, 0.46f, shininess = 10f, spec = 0.05f, rim = 0.03f)
        drawMesh(boxMesh, 2.55f, -0.16f, 0f, 0.7f, 0.3f, 54f * sc, 0f, 0.72f, 0.66f, 0.46f, shininess = 10f, spec = 0.05f, rim = 0.03f)

        // East side (City or merged Green Village)
        val eastW = 24.5f * sc
        val eastZ = 52f * sc
        val eastX = 2.25f + eastW * 0.5f
        if (eastGreen) {
            drawMesh(boxMesh, eastX, -0.25f, 0f, eastW, 0.5f, eastZ, 0f, 0.28f, 0.58f, 0.32f, shininess = 10f, spec = 0.06f, rim = 0.05f)
        } else {
            drawMesh(boxMesh, eastX, -0.25f, 0f, eastW, 0.5f, eastZ, 0f, 0.36f, 0.40f, 0.46f, shininess = 20f, spec = 0.18f, rim = 0.06f)
        }
        drawMesh(boxMesh, 9.5f, -0.01f, 0f, 5.2f, 0.06f, eastZ, 0f, 0.17f, 0.20f, 0.24f, shininess = 32f, spec = 0.25f, rim = 0.05f)
        drawMesh(boxMesh, 10.6f, 0.0f, 0f, 15.8f, 0.06f, 4.2f, 0f, 0.20f, 0.23f, 0.28f, shininess = 28f, spec = 0.2f, rim = 0.05f)
        val laneMarks = (6 * sc).toInt().coerceIn(5, 11)
        for (i in -laneMarks..laneMarks) {
            drawMesh(boxMesh, 9.5f, 0.03f, i * 3.6f, 0.22f, 0.02f, 1.5f, 0f, 0.92f, 0.88f, 0.72f, emissive = 0.08f + nightFactor * 0.15f)
        }
        drawMesh(discMesh, 17.2f, 0.025f, 0f, 11.2f, 1f, 11.2f, 0f, if (eastGreen) 0.62f else 0.44f, if (eastGreen) 0.58f else 0.50f, if (eastGreen) 0.46f else 0.58f, shininess = 28f, spec = 0.25f, rim = 0.08f)

        // Outer framing hills (pushed out dynamically as city expands)
        drawMesh(sphereMesh, -29f * sc, -1.6f, -18f * sc, 22f * sc, 10f, 20f * sc, 0f, 0.20f, 0.48f, 0.26f, rim = 0.12f)
        drawMesh(sphereMesh, -31f * sc, -1.2f, 12f * sc, 24f * sc, 11f, 22f * sc, 0f, 0.18f, 0.44f, 0.28f, rim = 0.12f)
        drawMesh(sphereMesh, -20f * sc, -2.0f, -29f * sc, 26f * sc, 10f, 18f * sc, 0f, 0.22f, 0.50f, 0.30f, rim = 0.1f)
    }

    private fun drawBridge() {
        val segments = 9
        for (i in 0 until segments) {
            val fx = -2.8f + (i / (segments - 1f)) * 5.6f
            val h = setup.groundHeightAt(fx, 0f)
            drawMesh(boxMesh, fx, h - 0.14f, 0f, 0.82f, 0.22f, 4.6f, 0f, 0.54f, 0.36f, 0.20f, shininess = 18f, spec = 0.15f, rim = 0.08f)
            drawMesh(boxMesh, fx, h + 0.52f, -2.2f, 0.16f, 0.92f, 0.16f, 0f, 0.42f, 0.26f, 0.14f)
            drawMesh(boxMesh, fx, h + 0.52f, 2.2f, 0.16f, 0.92f, 0.16f, 0f, 0.42f, 0.26f, 0.14f)
        }
        drawMesh(boxMesh, 0f, 1.32f, -2.2f, 6.2f, 0.14f, 0.18f, 0f, 0.62f, 0.42f, 0.24f)
        drawMesh(boxMesh, 0f, 1.32f, 2.2f, 6.2f, 0.14f, 0.18f, 0f, 0.62f, 0.42f, 0.24f)
    }

    private fun drawVillageZone(t: Float, nightFactor: Float, sOffX: Float, sOffZ: Float, cfg: CityWorldConfig) {
        val hMul = if (cfg.mergeMode == MapMergeMode.MEGA_CITY) cfg.buildingHeightScale else 1.0f
        if (cfg.mergeMode == MapMergeMode.MEGA_CITY) {
            drawSkyscraper(-16.0f, -8.0f, 4.6f, 8.8f * hMul, 4.4f, floatArrayOf(0.18f, 0.26f, 0.36f), floatArrayOf(0.0f, 0.84f, 0.74f), nightFactor)
            drawSkyscraper(-16.0f, 8.0f, 4.6f, 7.6f * hMul, 4.2f, floatArrayOf(0.22f, 0.24f, 0.34f), floatArrayOf(0.96f, 0.62f, 0.18f), nightFactor)
            drawSkyscraper(-8.8f, -10.5f, 4.2f, 6.8f * hMul, 4.0f, floatArrayOf(0.20f, 0.28f, 0.38f), floatArrayOf(0.36f, 0.72f, 1.0f), nightFactor)
            drawSkyscraper(-9.4f, 10.4f, 4.0f, 6.4f * hMul, 3.9f, floatArrayOf(0.24f, 0.24f, 0.36f), floatArrayOf(0.58f, 0.36f, 0.94f), nightFactor)
        } else {
            drawVillageHouse(-16.0f, -8.0f, 4.6f, 3.0f, 4.4f, floatArrayOf(0.92f, 0.86f, 0.76f), floatArrayOf(0.82f, 0.34f, 0.22f), nightFactor)
            drawVillageHouse(-16.0f, 8.0f, 4.6f, 2.8f, 4.2f, floatArrayOf(0.94f, 0.88f, 0.72f), floatArrayOf(0.76f, 0.42f, 0.20f), nightFactor)
            drawVillageHouse(-8.8f, -10.5f, 4.2f, 2.6f, 4.0f, floatArrayOf(0.88f, 0.90f, 0.84f), floatArrayOf(0.68f, 0.30f, 0.22f), nightFactor)
            drawVillageHouse(-9.4f, 10.4f, 4.0f, 2.5f, 3.9f, floatArrayOf(0.90f, 0.84f, 0.78f), floatArrayOf(0.84f, 0.38f, 0.24f), nightFactor)
        }

        drawMesh(cylinderMesh, -11.0f, 0.36f, 0f, 2.4f, 0.72f, 2.4f, 0f, 0.76f, 0.74f, 0.70f, shininess = 26f, spec = 0.25f)
        drawMesh(discMesh, -11.0f, 0.73f, 0f, 2.0f, 1f, 2.0f, 0f, 0.14f, 0.74f, 0.88f, shininess = 64f, spec = 0.9f, emissive = 0.15f)
        val orbBob = 1.4f + sin(t * 2.5f) * 0.14f
        drawMesh(sphereMesh, -11.0f, orbBob, 0f, 0.62f, 0.62f, 0.62f, 0f, 0.0f, 0.88f, 0.78f, shininess = 80f, spec = 0.95f, rim = 0.6f, emissive = 0.35f + nightFactor * 0.45f)

        drawMesh(boxMesh, -6.2f, 0.65f, 5.2f, 2.2f, 1.3f, 1.1f, 0f, 0.56f, 0.38f, 0.22f)
        drawMesh(boxMesh, -6.2f, 2.0f, 5.2f, 2.6f, 0.26f, 1.6f, 0f, 0.92f, 0.46f, 0.18f, rim = 0.2f)

        val baseTrees = listOf(
            -5.2f to -4.8f, -14.2f to -1.5f, -21.2f to -4.2f,
            -21.0f to 4.5f, -5.2f to 13.0f, -14.8f to 14.5f,
            -20.5f to -14.0f, -7.2f to -17.0f, -16.8f to -17.5f,
            -23.5f to -9.5f, -23.5f to 9.5f, -11.8f to 16.5f,
            -19.5f to 17.5f, -5.5f to -14.5f, -22.5f to 0.5f, -12.5f to -16.0f
        )
        val treeCount = (9 * cfg.treeDensity).toInt().coerceIn(2, baseTrees.size)
        for (idx in 0 until treeCount) {
            val (tx, tz) = baseTrees[idx]
            val sway = sin(t * 1.4f + idx) * 0.06f
            drawTreeProp(tx, tz, 1.0f, sway, sOffX, sOffZ)
        }

        drawLamp(-5.2f, 2.6f, floatArrayOf(1.0f, 0.78f, 0.34f), nightFactor)
        drawLamp(-5.2f, -2.6f, floatArrayOf(1.0f, 0.78f, 0.34f), nightFactor)
        drawLamp(-11.0f, -5.4f, floatArrayOf(1.0f, 0.78f, 0.34f), nightFactor)
    }

    private fun drawVillageHouse(
        x: Float, z: Float, w: Float, h: Float, d: Float,
        wallColor: FloatArray, roofColor: FloatArray, nightFactor: Float
    ) {
        drawMesh(boxMesh, x, h * 0.5f, z, w, h, d, 0f, wallColor[0], wallColor[1], wallColor[2], shininess = 12f, spec = 0.08f, rim = 0.1f)
        drawMesh(roofMesh, x, h + 1.0f, z, w * 1.15f, 2.0f, d * 1.15f, 0f, roofColor[0], roofColor[1], roofColor[2], shininess = 16f, spec = 0.12f, rim = 0.14f)
        val winGlow = 0.12f + nightFactor * 0.78f
        drawMesh(boxMesh, x + w * 0.51f, h * 0.56f, z - 0.9f, 0.08f, 0.9f, 0.9f, 0f, 1.0f, 0.84f, 0.44f, emissive = winGlow)
        drawMesh(boxMesh, x + w * 0.51f, h * 0.56f, z + 0.9f, 0.08f, 0.9f, 0.9f, 0f, 1.0f, 0.84f, 0.44f, emissive = winGlow)
        drawMesh(boxMesh, x + w * 0.51f, 0.72f, z, 0.08f, 1.44f, 0.86f, 0f, 0.38f, 0.24f, 0.14f)
    }

    private fun drawCityZone(t: Float, nightFactor: Float, sOffX: Float, sOffZ: Float, cfg: CityWorldConfig) {
        val hMul = cfg.buildingHeightScale
        if (cfg.mergeMode == MapMergeMode.GREEN_VILLAGE) {
            drawVillageHouse(17.5f, -12.5f, 5.2f, 3.2f * hMul.coerceAtMost(1.3f), 5.0f, floatArrayOf(0.92f, 0.88f, 0.78f), floatArrayOf(0.80f, 0.36f, 0.22f), nightFactor)
            drawVillageHouse(17.7f, 11.8f, 5.2f, 3.0f * hMul.coerceAtMost(1.3f), 5.0f, floatArrayOf(0.90f, 0.86f, 0.74f), floatArrayOf(0.24f, 0.62f, 0.38f), nightFactor)
            drawVillageHouse(22.8f, 0.0f, 4.6f, 3.5f * hMul.coerceAtMost(1.3f), 6.2f, floatArrayOf(0.94f, 0.90f, 0.80f), floatArrayOf(0.76f, 0.42f, 0.20f), nightFactor)
            drawTreeProp(14.0f, -16.8f, 1.15f, sin(t * 1.4f) * 0.06f, sOffX, sOffZ)
            drawTreeProp(5.0f, -11.5f, 1.2f, sin(t * 1.5f + 1f) * 0.06f, sOffX, sOffZ)
            drawTreeProp(5.0f, 11.0f, 1.15f, sin(t * 1.3f + 2f) * 0.06f, sOffX, sOffZ)
        } else {
            drawSkyscraper(17.5f, -12.5f, 5.4f, 14.5f * hMul, 5.4f, floatArrayOf(0.16f, 0.26f, 0.38f), floatArrayOf(0.0f, 0.84f, 0.74f), nightFactor)
            drawSkyscraper(17.7f, 11.8f, 5.8f, 12.2f * hMul, 5.8f, floatArrayOf(0.22f, 0.24f, 0.34f), floatArrayOf(0.98f, 0.66f, 0.18f), nightFactor)
            drawSkyscraper(22.8f, 0.0f, 4.6f, 18.0f * hMul, 8.2f, floatArrayOf(0.14f, 0.22f, 0.32f), floatArrayOf(0.36f, 0.72f, 1.0f), nightFactor)
            drawSkyscraper(14.0f, -16.8f, 3.6f, 8.6f * hMul, 3.6f, floatArrayOf(0.24f, 0.30f, 0.38f), floatArrayOf(0.96f, 0.42f, 0.62f), nightFactor)
            drawSkyscraper(5.0f, -11.5f, 3.2f, 7.2f * hMul, 4.4f, floatArrayOf(0.22f, 0.28f, 0.34f), floatArrayOf(0.28f, 0.90f, 0.56f), nightFactor)
            drawSkyscraper(5.0f, 11.0f, 3.2f, 6.4f * hMul, 4.4f, floatArrayOf(0.26f, 0.28f, 0.36f), floatArrayOf(0.0f, 0.84f, 0.74f), nightFactor)
        }

        drawMesh(cylinderMesh, 17.2f, 0.4f, 0f, 3.2f, 0.8f, 3.2f, 0f, 0.26f, 0.34f, 0.44f, shininess = 40f, spec = 0.5f)
        drawMesh(cylinderMesh, 17.2f, 1.2f, 0f, 1.4f, 1.6f, 1.4f, 0f, 0.18f, 0.26f, 0.36f, shininess = 48f, spec = 0.6f)
        val crystalY = 3.2f + sin(t * 2.2f) * 0.28f
        drawMesh(boxMesh, 17.2f, crystalY, 0f, 1.1f, 1.9f, 1.1f, t * 48f, 0.0f, 0.90f, 0.80f, shininess = 96f, spec = 1.0f, rim = 0.7f, emissive = 0.42f + nightFactor * 0.48f)

        drawLamp(6.4f, -4.5f, floatArrayOf(0.45f, 0.92f, 1.0f), nightFactor)
        drawLamp(6.4f, 4.5f, floatArrayOf(0.45f, 0.92f, 1.0f), nightFactor)
        drawLamp(12.6f, -4.5f, floatArrayOf(0.45f, 0.92f, 1.0f), nightFactor)
        drawLamp(12.6f, 4.5f, floatArrayOf(0.45f, 0.92f, 1.0f), nightFactor)

        val activeCars = setup.activeTrafficCount()
        for (i in 0 until activeCars) {
            val car = setup.trafficCars[i]
            val yaw = if (car.direction > 0f) 180f else 0f
            if (car.isMotorbike) {
                drawMotorbikeModel(car.x, 0f, car.z, yaw, car.color, nightFactor, sOffX, sOffZ, isPersonal = false)
            } else {
                drawCarModel(car.x, 0f, car.z, yaw, car.color, nightFactor, sOffX, sOffZ, isPersonal = false)
            }
        }
    }

    private fun drawPlacedWorldObjects(
        t: Float, nightFactor: Float, sOffX: Float, sOffZ: Float, cfg: CityWorldConfig
    ) {
        val objects = setup.placedObjects
        for (obj in objects) {
            if (obj.parts.isNotEmpty()) {
                val rad = (obj.yawDeg * PI / 180.0).toFloat()
                val cosY = cos(rad)
                val sinY = sin(rad)
                for (part in obj.parts) {
                    val wx = obj.x + (part.offsetX * cosY - part.offsetZ * sinY) * obj.scale
                    val wz = obj.z + (part.offsetX * sinY + part.offsetZ * cosY) * obj.scale
                    drawSingleProp(
                        type = part.type,
                        x = wx, z = wz,
                        yawDeg = obj.yawDeg + part.yawDeg,
                        scale = (part.scale * obj.scale).coerceIn(0.4f, 2.8f),
                        colorHex = part.colorHex,
                        t = t, nightFactor = nightFactor, sOffX = sOffX, sOffZ = sOffZ,
                        cfg = cfg, alpha = 1f
                    )
                }
            } else {
                drawSingleProp(
                    type = obj.type,
                    x = obj.x, z = obj.z,
                    yawDeg = obj.yawDeg,
                    scale = obj.scale,
                    colorHex = obj.colorHex,
                    t = t, nightFactor = nightFactor, sOffX = sOffX, sOffZ = sOffZ,
                    cfg = cfg, alpha = 1f
                )
            }
        }
    }

    private fun drawBuildGhost(t: Float, nightFactor: Float) {
        val (gx, gz) = setup.buildGhostPosition()
        val pulse = 1.0f + sin(t * 5.0f) * 0.08f
        val accent = hexToRgb(setup.buildGhostColorHex)
        val radius = setup.buildGhostType.baseRadius * setup.buildGhostScale * pulse
        drawMesh(discMesh, gx, 0.07f, gz, radius * 1.15f, 1f, radius * 1.15f, 0f, accent[0], accent[1], accent[2], emissive = 0.9f, alpha = 0.55f)
        val gType = setup.buildGhostType
        val ghostParts = if (gType.isCompound) WorldBuilderCatalog.expandPresetParts(gType, setup.buildGhostColorHex) else emptyList()
        if (ghostParts.isNotEmpty()) {
            val rad = (setup.buildGhostYawDeg * PI / 180.0).toFloat()
            val cosY = cos(rad)
            val sinY = sin(rad)
            for (part in ghostParts) {
                val wx = gx + (part.offsetX * cosY - part.offsetZ * sinY) * setup.buildGhostScale
                val wz = gz + (part.offsetX * sinY + part.offsetZ * cosY) * setup.buildGhostScale
                drawSingleProp(
                    part.type, wx, wz, setup.buildGhostYawDeg + part.yawDeg,
                    part.scale * setup.buildGhostScale, part.colorHex,
                    t, nightFactor, 0f, 0f, setup.worldConfig, alpha = 0.58f
                )
            }
        } else {
            drawSingleProp(
                gType, gx, gz, setup.buildGhostYawDeg, setup.buildGhostScale,
                setup.buildGhostColorHex, t, nightFactor, 0f, 0f, setup.worldConfig, alpha = 0.58f
            )
        }
    }

    private fun drawSingleProp(
        type: WorldObjectType, x: Float, z: Float, yawDeg: Float, scale: Float,
        colorHex: Long, t: Float, nightFactor: Float, sOffX: Float, sOffZ: Float,
        cfg: CityWorldConfig, alpha: Float
    ) {
        val c = hexToRgb(colorHex)
        when (type) {
            WorldObjectType.HOUSE -> {
                drawMesh(boxMesh, x, 1.4f * scale, z, 3.8f * scale, 2.8f * scale, 3.6f * scale, yawDeg, 0.92f, 0.88f, 0.80f, shininess = 14f, spec = 0.1f, rim = 0.12f, alpha = alpha)
                drawMesh(roofMesh, x, 3.7f * scale, z, 4.3f * scale, 1.85f * scale, 4.1f * scale, yawDeg, c[0], c[1], c[2], shininess = 18f, spec = 0.14f, rim = 0.16f, alpha = alpha)
                drawMesh(boxMesh, x, 0.7f * scale, z + 1.82f * scale, 0.8f * scale, 1.4f * scale, 0.08f, yawDeg, 0.38f, 0.24f, 0.14f, alpha = alpha)
                drawMesh(boxMesh, x, 1.6f * scale, z - 1.82f * scale, 1.1f * scale, 0.75f * scale, 0.08f, yawDeg, 1f, 0.86f, 0.48f, emissive = 0.18f + nightFactor * 0.72f, alpha = alpha)
            }
            WorldObjectType.TOWER -> {
                val h = 7.8f * scale * cfg.buildingHeightScale.coerceIn(0.6f, 1.9f)
                drawMesh(boxMesh, x, h * 0.5f, z, 3.6f * scale, h, 3.6f * scale, yawDeg, 0.18f, 0.26f, 0.36f, shininess = 62f, spec = 0.7f, rim = 0.26f, alpha = alpha)
                drawMesh(boxMesh, x, h + 0.18f, z, 3.72f * scale, 0.3f, 3.72f * scale, yawDeg, c[0], c[1], c[2], emissive = 0.45f + nightFactor * 0.5f, alpha = alpha)
                val levels = (h / 2.1f).toInt().coerceAtLeast(2)
                for (i in 1 until levels) {
                    drawMesh(boxMesh, x, i * 2.0f, z, 3.66f * scale, 0.4f, 3.66f * scale, yawDeg, c[0] * 0.6f + 0.35f, c[1] * 0.6f + 0.35f, c[2] * 0.6f + 0.35f, emissive = 0.16f + nightFactor * 0.65f, alpha = alpha)
                }
            }
            WorldObjectType.TREE -> {
                val sway = sin(t * 1.6f + x) * 0.05f
                drawTreeProp(x, z, scale, sway, sOffX, sOffZ, alpha)
            }
            WorldObjectType.LAMP -> {
                drawMesh(cylinderMesh, x, 1.55f * scale, z, 0.16f * scale, 3.1f * scale, 0.16f * scale, 0f, 0.22f, 0.26f, 0.30f, alpha = alpha)
                drawMesh(sphereMesh, x, 3.25f * scale, z, 0.46f * scale, 0.46f * scale, 0.46f * scale, 0f, c[0], c[1], c[2], emissive = 0.45f + nightFactor * 0.55f, alpha = alpha)
            }
            WorldObjectType.CRYSTAL -> {
                drawMesh(cylinderMesh, x, 0.45f * scale, z, 1.9f * scale, 0.9f * scale, 1.9f * scale, 0f, 0.26f, 0.32f, 0.40f, alpha = alpha)
                val bob = 2.1f * scale + sin(t * 2.4f + x) * 0.22f
                drawMesh(boxMesh, x, bob, z, 0.95f * scale, 1.6f * scale, 0.95f * scale, t * 52f + yawDeg, c[0], c[1], c[2], shininess = 96f, spec = 1f, rim = 0.7f, emissive = 0.55f + nightFactor * 0.4f, alpha = alpha)
            }
            WorldObjectType.STALL -> {
                drawMesh(boxMesh, x, 0.65f * scale, z, 2.3f * scale, 1.3f * scale, 1.3f * scale, yawDeg, 0.56f, 0.38f, 0.22f, alpha = alpha)
                drawMesh(boxMesh, x, 1.95f * scale, z, 2.7f * scale, 0.28f * scale, 1.75f * scale, yawDeg, c[0], c[1], c[2], rim = 0.22f, alpha = alpha)
            }
            WorldObjectType.FOUNTAIN -> {
                drawMesh(cylinderMesh, x, 0.32f * scale, z, 2.6f * scale, 0.64f * scale, 2.6f * scale, 0f, 0.74f, 0.76f, 0.80f, shininess = 32f, spec = 0.35f, alpha = alpha)
                drawMesh(discMesh, x, 0.66f * scale, z, 2.1f * scale, 1f, 2.1f * scale, 0f, 0.14f, 0.78f, 0.92f, shininess = 68f, spec = 0.9f, emissive = 0.25f, alpha = alpha)
                drawMesh(sphereMesh, x, (1.25f + sin(t * 2.8f) * 0.12f) * scale, z, 0.56f * scale, 0.56f * scale, 0.56f * scale, 0f, c[0], c[1], c[2], emissive = 0.45f, alpha = alpha)
            }
            WorldObjectType.BENCH -> {
                drawMesh(boxMesh, x, 0.36f * scale, z, 1.8f * scale, 0.18f * scale, 0.68f * scale, yawDeg, 0.54f, 0.36f, 0.20f, alpha = alpha)
                drawMesh(boxMesh, x, 0.68f * scale, z - 0.28f * scale, 1.8f * scale, 0.52f * scale, 0.14f * scale, yawDeg, c[0], c[1], c[2], alpha = alpha)
            }
            else -> Unit
        }
    }

    private fun drawTreeProp(tx: Float, tz: Float, scale: Float, sway: Float, sOffX: Float, sOffZ: Float, alpha: Float = 1f) {
        if (alpha >= 0.99f) {
            drawMesh(discMesh, tx + sOffX, 0.025f, tz + sOffZ, 2.4f * scale, 1f, 2.4f * scale, 0f, 0.04f, 0.06f, 0.08f, alpha = 0.32f)
        }
        drawMesh(cylinderMesh, tx, 0.85f * scale, tz, 0.42f * scale, 1.7f * scale, 0.42f * scale, 0f, 0.46f, 0.30f, 0.18f, alpha = alpha)
        drawMesh(sphereMesh, tx + sway, 2.2f * scale, tz, 2.2f * scale, 1.85f * scale, 2.2f * scale, 0f, 0.20f, 0.66f, 0.34f, shininess = 18f, spec = 0.16f, rim = 0.30f, alpha = alpha)
        drawMesh(sphereMesh, tx + sway * 1.4f, 3.12f * scale, tz, 1.52f * scale, 1.38f * scale, 1.52f * scale, 0f, 0.28f, 0.76f, 0.40f, shininess = 22f, spec = 0.20f, rim = 0.34f, alpha = alpha)
    }

    private fun hexToRgb(hex: Long): FloatArray = floatArrayOf(
        ((hex shr 16) and 0xFFL) / 255f,
        ((hex shr 8) and 0xFFL) / 255f,
        (hex and 0xFFL) / 255f
    )

    private fun ensureImportedCharacterMesh(): GlMesh? {
        val ver = setup.customObjVersion
        if (ver != builtObjVersion) {
            builtObjVersion = ver
            val verts = setup.customObjVertices
            customObjMesh = if (verts != null && verts.size >= 18) {
                runCatching { GlMesh(verts) }.getOrNull()
            } else null
        }
        return customObjMesh
    }

    private fun drawCustomImportedObj(t: Float, nightFactor: Float, sOffX: Float, sOffZ: Float) {
        val mesh = ensureImportedCharacterMesh() ?: return
        val ox = setup.customObjX
        val oz = setup.customObjZ
        drawMesh(discMesh, ox + sOffX * 0.5f, 0.03f, oz + sOffZ * 0.5f, 4.4f, 1f, 4.4f, 0f, 0.04f, 0.06f, 0.08f, alpha = 0.38f)
        drawMesh(cylinderMesh, ox, 0.16f, oz, 3.8f, 0.32f, 3.8f, 0f, 0.16f, 0.24f, 0.32f, shininess = 48f, spec = 0.6f)
        drawMesh(discMesh, ox, 0.33f, oz, 3.4f, 1f, 3.4f, 0f, 0.0f, 0.90f, 0.80f, emissive = 0.45f + nightFactor * 0.35f, alpha = 0.55f)
        val c = setup.customJacketOverride ?: floatArrayOf(0.86f, 0.92f, 0.98f)
        drawMesh(mesh, ox, 0.34f, oz, 1.0f, 1.0f, 1.0f, t * 24f, c[0], c[1], c[2], shininess = 56f, spec = 0.65f, rim = 0.38f)
    }

    private fun drawPortalBeacons(t: Float) {
        val pulse = 1.0f + sin(t * 3.8f) * 0.08f
        // Kafe Desa glowing amber portal
        drawMesh(discMesh, -13.4f, 0.04f, 6.2f, 2.2f * pulse, 1f, 2.2f * pulse, 0f, 1.0f, 0.68f, 0.18f, emissive = 0.75f, alpha = 0.55f)
        // City Mart glowing cyan portal
        drawMesh(discMesh, 14.2f, 0.04f, -10.2f, 2.2f * pulse, 1f, 2.2f * pulse, 0f, 0.0f, 0.92f, 0.80f, emissive = 0.75f, alpha = 0.55f)
    }

    private fun drawPersonalCar(lightGlow: Float, sOffX: Float, sOffZ: Float) {
        val y = setup.groundHeightAt(setup.carX, setup.carZ)
        val color = setup.customCarOverride ?: setup.carPaintColor
        drawCarModel(setup.carX, y, setup.carZ, setup.carYawDeg, color, lightGlow, sOffX, sOffZ, isPersonal = true)
        if (setup.hornPulse > 0.05f && setup.activeVehicleMode != VehicleMode.MOTORBIKE) {
            val scale = 2.6f + (1f - setup.hornPulse) * 4.2f
            drawMesh(discMesh, setup.carX, y + 0.08f, setup.carZ, scale, 1f, scale, 0f, 1.0f, 0.82f, 0.24f, emissive = 0.8f, alpha = setup.hornPulse * 0.55f)
        }
    }

    private fun drawPersonalMotorbike(lightGlow: Float, sOffX: Float, sOffZ: Float) {
        val y = setup.groundHeightAt(setup.bikeX, setup.bikeZ)
        val color = setup.customCarOverride ?: floatArrayOf(0.98f, 0.58f, 0.14f)
        drawMotorbikeModel(setup.bikeX, y, setup.bikeZ, setup.bikeYawDeg, color, lightGlow, sOffX, sOffZ, isPersonal = true)
        if (setup.hornPulse > 0.05f && setup.activeVehicleMode == VehicleMode.MOTORBIKE) {
            val scale = 2.0f + (1f - setup.hornPulse) * 3.8f
            drawMesh(discMesh, setup.bikeX, y + 0.08f, setup.bikeZ, scale, 1f, scale, 0f, 0.0f, 0.92f, 0.84f, emissive = 0.85f, alpha = setup.hornPulse * 0.55f)
        }
    }

    private fun drawMotorbikeModel(
        x: Float, y: Float, z: Float, yawDeg: Float, color: FloatArray,
        lightGlow: Float, sOffX: Float, sOffZ: Float, isPersonal: Boolean
    ) {
        val rad = (yawDeg * PI / 180.0).toFloat()
        val fwdX = sin(rad)
        val fwdZ = -cos(rad)
        drawMesh(discMesh, x + sOffX * 0.7f, y + 0.03f, z + sOffZ * 0.7f, 1.1f, 1f, 2.3f, yawDeg, 0.04f, 0.06f, 0.08f, alpha = 0.36f)
        // Front & rear tires
        drawMesh(cylinderMesh, x + fwdX * 0.78f, y + 0.32f, z + fwdZ * 0.78f, 0.24f, 0.64f, 0.54f, yawDeg, 0.08f, 0.10f, 0.12f, shininess = 18f)
        drawMesh(cylinderMesh, x - fwdX * 0.78f, y + 0.32f, z - fwdZ * 0.78f, 0.26f, 0.64f, 0.56f, yawDeg, 0.08f, 0.10f, 0.12f, shininess = 18f)
        // Sport body frame
        drawMesh(boxMesh, x, y + 0.64f, z, 0.48f, 0.42f, 1.75f, yawDeg, color[0], color[1], color[2], shininess = 78f, spec = 0.9f, rim = 0.4f)
        // Handlebar + visor fairing
        drawMesh(boxMesh, x + fwdX * 0.58f, y + 1.02f, z + fwdZ * 0.58f, 0.88f, 0.12f, 0.18f, yawDeg, 0.18f, 0.24f, 0.32f)
        // Headlight & taillight
        drawMesh(sphereMesh, x + fwdX * 0.88f, y + 0.86f, z + fwdZ * 0.88f, 0.22f, 0.20f, 0.14f, yawDeg, 1.0f, 0.96f, 0.72f, emissive = 0.7f + lightGlow * 0.35f)
        drawMesh(boxMesh, x - fwdX * 0.90f, y + 0.72f, z - fwdZ * 0.90f, 0.36f, 0.12f, 0.08f, yawDeg, 1.0f, 0.18f, 0.18f, emissive = 0.55f + lightGlow * 0.4f)
        if (isPersonal) {
            drawMesh(boxMesh, x - fwdX * 0.6f, y + 0.92f, z - fwdZ * 0.6f, 0.36f, 0.12f, 0.42f, yawDeg, 0.12f, 0.14f, 0.18f)
        }
    }

    private fun drawCarModel(
        x: Float, y: Float, z: Float, yawDeg: Float, color: FloatArray,
        lightGlow: Float, sOffX: Float, sOffZ: Float, isPersonal: Boolean
    ) {
        val rad = (yawDeg * PI / 180.0).toFloat()
        val fwdX = sin(rad)
        val fwdZ = -cos(rad)
        drawMesh(discMesh, x + sOffX, y + 0.035f, z + sOffZ, 2.0f, 1f, 3.4f, yawDeg, 0.04f, 0.06f, 0.08f, alpha = 0.42f)
        drawMesh(boxMesh, x, y + 0.52f, z, 1.56f, 0.64f, 2.95f, yawDeg, color[0], color[1], color[2], shininess = 72f, spec = 0.85f, rim = 0.36f)
        drawMesh(boxMesh, x, y + 1.02f, z, 1.32f, 0.52f, 1.58f, yawDeg, 0.14f, 0.24f, 0.36f, shininess = 96f, spec = 0.95f, rim = 0.42f)
        if (isPersonal) {
            drawMesh(boxMesh, x - fwdX * 1.15f, y + 0.92f, z - fwdZ * 1.15f, 1.44f, 0.12f, 0.32f, yawDeg, 0.08f, 0.12f, 0.16f, shininess = 60f, spec = 0.7f)
        }
        drawMesh(boxMesh, x + fwdX * 1.48f, y + 0.52f, z + fwdZ * 1.48f, 1.12f, 0.18f, 0.1f, yawDeg, 1.0f, 0.95f, 0.72f, emissive = 0.55f + lightGlow * 0.45f)
        drawMesh(boxMesh, x - fwdX * 1.48f, y + 0.52f, z - fwdZ * 1.48f, 1.12f, 0.16f, 0.1f, yawDeg, 1.0f, 0.20f, 0.20f, emissive = 0.35f + lightGlow * 0.45f)
    }

    private fun drawInteriorRoom(scene: SceneMode, t: Float) {
        val isCafe = scene == SceneMode.INTERIOR_CAFE
        val floorColor = if (isCafe) floatArrayOf(0.46f, 0.30f, 0.18f) else floatArrayOf(0.24f, 0.28f, 0.34f)
        val wallColor = if (isCafe) floatArrayOf(0.90f, 0.82f, 0.72f) else floatArrayOf(0.18f, 0.24f, 0.32f)
        val accent = if (isCafe) floatArrayOf(0.98f, 0.68f, 0.22f) else floatArrayOf(0.0f, 0.86f, 0.76f)

        // Floor & walls
        drawMesh(boxMesh, 0f, -0.1f, 0f, 13f, 0.2f, 12f, 0f, floorColor[0], floorColor[1], floorColor[2], shininess = 32f, spec = 0.25f)
        drawMesh(boxMesh, 0f, 2.4f, -5.8f, 13f, 5.0f, 0.4f, 0f, wallColor[0], wallColor[1], wallColor[2])
        drawMesh(boxMesh, -6.3f, 2.4f, 0f, 0.4f, 5.0f, 12f, 0f, wallColor[0], wallColor[1], wallColor[2])
        drawMesh(boxMesh, 6.3f, 2.4f, 0f, 0.4f, 5.0f, 12f, 0f, wallColor[0], wallColor[1], wallColor[2])
        drawMesh(boxMesh, 0f, 4.4f, -5.5f, 10f, 0.2f, 0.2f, 0f, accent[0], accent[1], accent[2], emissive = 0.72f)

        // Main counter desk
        drawMesh(boxMesh, 0f, 0.6f, -2.4f, 5.8f, 1.2f, 1.2f, 0f, accent[0] * 0.65f, accent[1] * 0.65f, accent[2] * 0.65f, shininess = 42f, spec = 0.5f)
        // Side shelves / cafe tables
        if (isCafe) {
            drawMesh(cylinderMesh, -3.6f, 0.5f, 1.0f, 1.4f, 1.0f, 1.4f, 0f, 0.54f, 0.36f, 0.22f)
            drawMesh(cylinderMesh, 3.6f, 0.5f, 1.0f, 1.4f, 1.0f, 1.4f, 0f, 0.54f, 0.36f, 0.22f)
            drawMesh(sphereMesh, -4.8f, 1.3f, -3.6f, 1.1f, 1.3f, 1.1f, 0f, 0.20f, 0.68f, 0.36f, rim = 0.3f)
        } else {
            drawMesh(boxMesh, -4.2f, 1.1f, -0.8f, 1.4f, 2.2f, 3.6f, 0f, 0.28f, 0.34f, 0.42f)
            drawMesh(boxMesh, 4.2f, 1.1f, -0.8f, 1.4f, 2.2f, 3.6f, 0f, 0.28f, 0.34f, 0.42f)
            drawMesh(boxMesh, -3.45f, 1.5f, -0.8f, 0.16f, 0.4f, 2.4f, 0f, 0.0f, 0.88f, 0.78f, emissive = 0.6f)
            drawMesh(boxMesh, 3.45f, 1.5f, -0.8f, 0.16f, 0.4f, 2.4f, 0f, 0.98f, 0.68f, 0.22f, emissive = 0.6f)
        }

        // Glowing Exit mat
        val pulse = 1.0f + sin(t * 4f) * 0.08f
        drawMesh(discMesh, 0f, 0.03f, 4.6f, 2.2f * pulse, 1f, 2.2f * pulse, 0f, accent[0], accent[1], accent[2], emissive = 0.75f, alpha = 0.6f)
    }

    private fun drawSkyscraper(
        x: Float, z: Float, w: Float, h: Float, d: Float,
        bodyColor: FloatArray, accentColor: FloatArray, nightFactor: Float
    ) {
        drawMesh(boxMesh, x, h * 0.5f, z, w, h, d, 0f, bodyColor[0], bodyColor[1], bodyColor[2], shininess = 60f, spec = 0.65f, rim = 0.22f)
        drawMesh(boxMesh, x, h + 0.22f, z, w * 1.03f, 0.32f, d * 1.03f, 0f, accentColor[0], accentColor[1], accentColor[2], emissive = 0.35f + nightFactor * 0.60f)
        val levels = (h / 2.2f).toInt().coerceAtLeast(2)
        val winEmissive = 0.18f + nightFactor * 0.72f
        for (i in 1 until levels) {
            drawMesh(boxMesh, x, i * 2.1f, z, w * 1.02f, 0.46f, d * 1.02f, 0f, 0.62f, 0.88f, 1.0f, shininess = 80f, spec = 0.9f, emissive = winEmissive)
        }
    }

    private fun drawLamp(x: Float, z: Float, bulbColor: FloatArray, nightFactor: Float) {
        drawMesh(cylinderMesh, x, 1.6f, z, 0.16f, 3.2f, 0.16f, 0f, 0.22f, 0.26f, 0.30f)
        drawMesh(sphereMesh, x, 3.35f, z, 0.42f, 0.42f, 0.42f, 0f, bulbColor[0], bulbColor[1], bulbColor[2], emissive = 0.32f + nightFactor * 0.65f)
    }

    private fun drawCharacter(
        x: Float, y: Float, z: Float, yawDeg: Float, walkPhase: Float, moveAmt: Float,
        jacketColor: FloatArray, visorColor: FloatArray, headgear: HeadgearType,
        hasPhone: Boolean, hasDrone: Boolean, t: Float, nightFactor: Float,
        shadowOffX: Float, shadowOffZ: Float
    ) {
        val rad = (yawDeg * PI / 180.0).toFloat()
        val rightX = cos(rad); val rightZ = sin(rad)
        val fwdX = sin(rad); val fwdZ = -cos(rad)
        val bob = abs(sin(walkPhase)) * 0.09f * moveAmt
        val swing = sin(walkPhase) * 0.22f * moveAmt

        val shadowScale = (1.15f - y * 0.08f).coerceIn(0.45f, 1.15f)
        drawMesh(discMesh, x + shadowOffX * 0.6f, setup.groundHeightAt(x, z) + 0.03f, z + shadowOffZ * 0.6f, shadowScale, 1f, shadowScale, 0f, 0.04f, 0.06f, 0.08f, alpha = 0.42f)

        drawMesh(cylinderMesh, x - rightX * 0.17f + fwdX * swing, y + 0.36f, z - rightZ * 0.17f + fwdZ * swing, 0.22f, 0.72f, 0.22f, yawDeg, 0.16f, 0.20f, 0.28f, shininess = 24f, spec = 0.2f, rim = 0.18f)
        drawMesh(cylinderMesh, x + rightX * 0.17f - fwdX * swing, y + 0.36f, z + rightZ * 0.17f - fwdZ * swing, 0.22f, 0.72f, 0.22f, yawDeg, 0.16f, 0.20f, 0.28f, shininess = 24f, spec = 0.2f, rim = 0.18f)

        drawMesh(sphereMesh, x, y + 1.05f + bob, z, 0.72f, 0.88f, 0.56f, yawDeg, jacketColor[0], jacketColor[1], jacketColor[2], shininess = 48f, spec = 0.45f, rim = 0.42f)

        drawMesh(cylinderMesh, x - rightX * 0.42f - fwdX * swing * 0.9f, y + 1.02f + bob, z - rightZ * 0.42f - fwdZ * swing * 0.9f, 0.18f, 0.62f, 0.18f, yawDeg, jacketColor[0] * 0.9f, jacketColor[1] * 0.9f, jacketColor[2] * 0.9f, rim = 0.35f)
        val rightArmRaise = if (hasPhone) 0.22f else 0f
        drawMesh(cylinderMesh, x + rightX * 0.42f + fwdX * (swing * 0.9f + rightArmRaise), y + 1.02f + bob + rightArmRaise * 0.6f, z + rightZ * 0.42f + fwdZ * (swing * 0.9f + rightArmRaise), 0.18f, 0.62f, 0.18f, yawDeg, jacketColor[0] * 0.9f, jacketColor[1] * 0.9f, jacketColor[2] * 0.9f, rim = 0.35f)

        if (hasPhone) {
            val px = x + rightX * 0.36f + fwdX * 0.48f
            val pz = z + rightZ * 0.36f + fwdZ * 0.48f
            drawMesh(boxMesh, px, y + 1.24f + bob, pz, 0.18f, 0.32f, 0.05f, yawDeg, 0.0f, 0.92f, 0.82f, emissive = 0.85f)
        }

        // Head + customizable headgear + visor
        drawMesh(sphereMesh, x, y + 1.72f + bob, z, 0.56f, 0.58f, 0.56f, yawDeg, 0.96f, 0.80f, 0.68f, shininess = 32f, spec = 0.25f, rim = 0.36f)
        when (headgear) {
            HeadgearType.NONE -> {
                drawMesh(sphereMesh, x - fwdX * 0.06f, y + 1.88f + bob, z - fwdZ * 0.06f, 0.58f, 0.32f, 0.56f, yawDeg, 0.14f, 0.18f, 0.24f, shininess = 40f, spec = 0.4f, rim = 0.28f)
            }
            HeadgearType.CAP -> {
                drawMesh(sphereMesh, x, y + 1.92f + bob, z, 0.60f, 0.28f, 0.60f, yawDeg, 0.06f, 0.72f, 0.68f, shininess = 36f, spec = 0.35f)
                drawMesh(boxMesh, x + fwdX * 0.28f, y + 1.86f + bob, z + fwdZ * 0.28f, 0.44f, 0.08f, 0.28f, yawDeg, 0.06f, 0.62f, 0.58f)
            }
            HeadgearType.HELMET -> {
                drawMesh(sphereMesh, x, y + 1.78f + bob, z, 0.68f, 0.66f, 0.68f, yawDeg, 0.22f, 0.28f, 0.36f, shininess = 88f, spec = 0.95f, rim = 0.5f)
            }
            HeadgearType.CROWN -> {
                drawMesh(sphereMesh, x - fwdX * 0.06f, y + 1.88f + bob, z - fwdZ * 0.06f, 0.58f, 0.32f, 0.56f, yawDeg, 0.14f, 0.18f, 0.24f)
                drawMesh(cylinderMesh, x, y + 2.08f + bob, z, 0.42f, 0.22f, 0.42f, yawDeg, 1.0f, 0.78f, 0.16f, shininess = 96f, spec = 1.0f, emissive = 0.35f)
            }
        }
        drawMesh(boxMesh, x + fwdX * 0.28f, y + 1.73f + bob, z + fwdZ * 0.28f, 0.40f, 0.12f, 0.12f, yawDeg, visorColor[0], visorColor[1], visorColor[2], emissive = 0.42f + nightFactor * 0.45f)

        if (hasDrone) {
            val orbitAngle = t * 2.1f
            val dx = x + cos(orbitAngle) * 1.15f
            val dy = y + 2.15f + sin(t * 3.8f) * 0.14f
            val dz = z + sin(orbitAngle) * 1.15f
            drawMesh(sphereMesh, dx, dy, dz, 0.38f, 0.24f, 0.38f, t * 90f, 0.92f, 0.96f, 1.0f, shininess = 80f, spec = 0.95f, rim = 0.6f)
            drawMesh(sphereMesh, dx, dy - 0.08f, dz, 0.22f, 0.12f, 0.22f, 0f, 0.0f, 0.95f, 0.88f, emissive = 0.85f)
        }
    }

    private fun drawMesh(
        mesh: GlMesh,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float = 0f,
        r: Float, g: Float, b: Float,
        shininess: Float = 28f, spec: Float = 0.25f, rim: Float = 0.22f,
        emissive: Float = 0f, alpha: Float = 1f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniform3f(shader.uColor, r, g, b)
        GLES20.glUniform1f(shader.uShininess, shininess)
        GLES20.glUniform1f(shader.uSpecularStrength, spec)
        GLES20.glUniform1f(shader.uRimStrength, rim)
        GLES20.glUniform1f(shader.uEmissive, emissive)
        GLES20.glUniform1f(shader.uAlpha, alpha)
        mesh.bindAndDraw(shader.aPosition, shader.aNormal)
    }

    private fun emitProjectedMarkers() {
        val list = ArrayList<ProjectedMarker>(8)
        val scene = setup.sceneMode
        GameCatalog.npcs.forEachIndexed { idx, def ->
            if (def.scene != scene) return@forEachIndexed
            val actor = setup.npcs[idx]
            val p = projectToScreen(actor.x, actor.y + 2.45f, actor.z) ?: return@forEachIndexed
            list.add(
                ProjectedMarker(
                    id = def.id,
                    label = def.name,
                    badge = if (def.id == "npc_budi") "!" else "•",
                    screenX = p.first,
                    screenY = p.second,
                    distance = distanceToPlayer(actor.x, actor.z),
                    isHighlighted = setup.nearestNpcId == def.id
                )
            )
        }
        GameCatalog.portals.filter { it.fromScene == scene }.forEach { portal ->
            val p = projectToScreen(portal.x, 2.2f, portal.z) ?: return@forEach
            list.add(
                ProjectedMarker(
                    id = portal.id,
                    label = portal.label,
                    badge = "⊞",
                    screenX = p.first,
                    screenY = p.second,
                    distance = distanceToPlayer(portal.x, portal.z),
                    isHighlighted = setup.nearestPortal?.id == portal.id
                )
            )
        }
        if (scene == SceneMode.EXTERIOR && !setup.isDriving) {
            projectToScreen(setup.carX, 2.0f, setup.carZ)?.let { p ->
                list.add(
                    ProjectedMarker(
                        id = "personal_car",
                        label = "Mobil",
                        badge = "◆",
                        screenX = p.first,
                        screenY = p.second,
                        distance = distanceToPlayer(setup.carX, setup.carZ),
                        isHighlighted = setup.isNearCar
                    )
                )
            }
            projectToScreen(setup.bikeX, 1.8f, setup.bikeZ)?.let { p ->
                list.add(
                    ProjectedMarker(
                        id = "personal_bike",
                        label = "Motor",
                        badge = "⚡",
                        screenX = p.first,
                        screenY = p.second,
                        distance = distanceToPlayer(setup.bikeX, setup.bikeZ),
                        isHighlighted = setup.isNearBike
                    )
                )
            }
        }
        onMarkersUpdated(list)
    }

    private fun projectToScreen(wx: Float, wy: Float, wz: Float): Pair<Float, Float>? {
        val inVec = floatArrayOf(wx, wy, wz, 1f)
        Matrix.multiplyMV(tmpVec, 0, vpMatrix, 0, inVec, 0)
        val w = tmpVec[3]
        if (w <= 0.1f) return null
        val ndcX = tmpVec[0] / w
        val ndcY = tmpVec[1] / w
        if (ndcX !in -1.05f..1.05f || ndcY !in -1.05f..1.05f) return null
        return (ndcX * 0.5f + 0.5f) to (0.5f - ndcY * 0.5f)
    }

    private fun distanceToPlayer(x: Float, z: Float): Float {
        val dx = x - setup.playerX
        val dz = z - setup.playerZ
        return sqrt(dx * dx + dz * dz)
    }

    private fun lerpVec3(a: FloatArray, b: FloatArray, t: Float): FloatArray = floatArrayOf(
        a[0] + (b[0] - a[0]) * t,
        a[1] + (b[1] - a[1]) * t,
        a[2] + (b[2] - a[2]) * t
    )
}
