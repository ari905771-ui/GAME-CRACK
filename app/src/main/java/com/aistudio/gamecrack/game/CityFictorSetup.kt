package com.aistudio.gamecrack.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class VehicleMode {
    NONE,
    CAR,
    MOTORBIKE
}

data class DynamicActor(
    val id: String,
    val scene: SceneMode,
    var x: Float,
    var y: Float,
    var z: Float,
    var yawDeg: Float,
    var walkPhase: Float,
    val jacketColor: FloatArray
)

data class TrafficCar(
    val id: String,
    var x: Float,
    var z: Float,
    val speed: Float,
    val direction: Float,
    val color: FloatArray,
    val isMotorbike: Boolean = false
)

/**
 * Komponen utama CityFictorSetup yang mengatur pemasangan scene 3D eksterior & interior,
 * karakter, NPC, kendaraan yang bisa dikendarai, kamera third-person, SetJoystick(), dan Jump().
 */
class CityFictorSetup {

    @Volatile
    var sceneMode: SceneMode = SceneMode.EXTERIOR
        private set

    @Volatile
    var playerX: Float = -8.0f
        private set

    @Volatile
    var playerY: Float = 0.0f
        private set

    @Volatile
    var playerZ: Float = 0.0f
        private set

    @Volatile
    var playerYawDeg: Float = 90.0f
        private set

    @Volatile
    var playerVelY: Float = 0.0f
        private set

    @Volatile
    var isGrounded: Boolean = true
        private set

    @Volatile
    var walkPhase: Float = 0.0f
        private set

    @Volatile
    var currentMoveAmount: Float = 0.0f
        private set

    // Personal driveable vehicle state
    @Volatile
    var carX: Float = 6.2f
        private set

    @Volatile
    var carZ: Float = 3.2f
        private set

    @Volatile
    var carYawDeg: Float = 180.0f
        private set

    @Volatile
    var carSpeed: Float = 0.0f
        private set

    @Volatile
    var isDriving: Boolean = false
        private set

    @Volatile
    var activeVehicleMode: VehicleMode = VehicleMode.NONE
        private set

    // Personal driveable sport motorbike
    @Volatile
    var bikeX: Float = -5.6f
        private set

    @Volatile
    var bikeZ: Float = -2.4f
        private set

    @Volatile
    var bikeYawDeg: Float = 90.0f
        private set

    @Volatile
    var bikeSpeed: Float = 0.0f
        private set

    @Volatile
    var bikeLeanDeg: Float = 0.0f
        private set

    @Volatile
    var hornPulse: Float = 0.0f
        private set

    @Volatile
    var carPaintColor: FloatArray = GameCatalog.carPaintColors.getValue("car_cyan")

    @Volatile
    var customJacketOverride: FloatArray? = null

    @Volatile
    var customVisorOverride: FloatArray? = null

    @Volatile
    var customCarOverride: FloatArray? = null

    @Volatile
    var camYawDeg: Float = 90.0f
        private set

    @Volatile
    var camPitchDeg: Float = 22.0f
        private set

    @Volatile
    var worldTimeSec: Float = 0.0f
        private set

    @Volatile
    var speedMultiplier: Float = 1.0f

    @Volatile
    var playerJacketColor: FloatArray = GameCatalog.jacketColors.getValue("skin_default")

    @Volatile
    var playerVisorColor: FloatArray = GameCatalog.visorColors.getValue("visor_cyan")

    @Volatile
    var playerHeadgear: HeadgearType = HeadgearType.NONE

    @Volatile
    var hasHoverDrone: Boolean = false

    @Volatile
    var isPhoneRaised: Boolean = false

    @Volatile
    var timeOfDay: TimeOfDayPreset = TimeOfDayPreset.DAY

    @Volatile
    var weather: WeatherPreset = WeatherPreset.SUNNY

    @Volatile
    var previewOrbitMode: Boolean = true

    @Volatile
    var nearestNpcId: String? = null
        private set

    @Volatile
    var nearestNpcName: String? = null
        private set

    @Volatile
    var nearestPortal: DoorPortal? = null
        private set

    @Volatile
    var isNearCar: Boolean = false
        private set

    @Volatile
    var isNearBike: Boolean = false
        private set

    @Volatile
    var currentZoneName: String = "Zona Desa"
        private set

    @Volatile
    var activeWaypoint: WaypointTarget? = null

    @Volatile
    var worldConfig: CityWorldConfig = CityWorldConfig()

    @Volatile
    var placedObjects: List<PlacedWorldObject> = emptyList()

    @Volatile
    var buildModeActive: Boolean = false

    @Volatile
    var buildGhostType: WorldObjectType = WorldObjectType.HOUSE

    @Volatile
    var buildGhostScale: Float = 1.0f

    @Volatile
    var buildGhostYawDeg: Float = 0.0f

    @Volatile
    var buildGhostColorHex: Long = 0xFF00D4B4

    @Volatile
    var customObjVertices: FloatArray? = null

    @Volatile
    var customObjVersion: Int = 0

    @Volatile
    var customObjName: String? = null

    @Volatile
    var customObjX: Float = -11.0f

    @Volatile
    var customObjZ: Float = -4.2f

    @Volatile
    var onBridgeVisited: (() -> Unit)? = null

    @Volatile
    var onPlazaVisited: (() -> Unit)? = null

    @Volatile
    var onDriveStarted: (() -> Unit)? = null

    @Volatile
    var onSceneEntered: ((SceneMode) -> Unit)? = null

    val mapBoundX: Float
        get() = 24.5f * worldConfig.cityScale

    val mapBoundZ: Float
        get() = 21.5f * worldConfig.cityScale

    private var joystickX: Float = 0f
    private var joystickY: Float = 0f
    private var driveSteer: Float = 0f
    private var driveThrottle: Float = 0f
    private var coyoteTimer: Float = 0f
    private var jumpBufferTimer: Float = 0f

    val npcs: List<DynamicActor> = GameCatalog.npcs.map { def ->
        DynamicActor(
            id = def.id,
            scene = def.scene,
            x = def.homeX,
            y = 0f,
            z = def.homeZ,
            yawDeg = if (def.scene == SceneMode.EXTERIOR) 0f else 180f,
            walkPhase = def.homeX * 0.7f,
            jacketColor = def.jacketColor
        )
    }

    val trafficCars: List<TrafficCar> = listOf(
        TrafficCar("car_1", x = 8.4f, z = -18f, speed = 5.4f, direction = 1f, color = floatArrayOf(0.92f, 0.30f, 0.28f)),
        TrafficCar("car_2", x = 8.4f, z = 6f, speed = 4.6f, direction = 1f, color = floatArrayOf(0.18f, 0.72f, 0.88f)),
        TrafficCar("car_3", x = 10.6f, z = 14f, speed = 6.0f, direction = -1f, color = floatArrayOf(0.96f, 0.74f, 0.18f)),
        TrafficCar("car_4", x = 10.6f, z = -9f, speed = 5.1f, direction = -1f, color = floatArrayOf(0.90f, 0.94f, 0.98f)),
        TrafficCar("car_5", x = 8.4f, z = -4f, speed = 5.8f, direction = 1f, color = floatArrayOf(0.58f, 0.36f, 0.94f)),
        TrafficCar("car_6", x = 10.6f, z = 2f, speed = 4.9f, direction = -1f, color = floatArrayOf(0.22f, 0.82f, 0.50f), isMotorbike = true),
        TrafficCar("car_7", x = 8.4f, z = 18f, speed = 6.6f, direction = 1f, color = floatArrayOf(0.96f, 0.52f, 0.18f), isMotorbike = true),
        TrafficCar("car_8", x = 10.6f, z = -20f, speed = 6.2f, direction = -1f, color = floatArrayOf(0.12f, 0.88f, 0.78f))
    )

    fun activeTrafficCount(): Int = worldConfig.trafficCount.coerceIn(0, trafficCars.size)

    fun activeVehicleSpeed(): Float = when (activeVehicleMode) {
        VehicleMode.CAR -> carSpeed
        VehicleMode.MOTORBIKE -> bikeSpeed
        VehicleMode.NONE -> 0f
    }

    fun restorePositions(
        px: Float, pz: Float, cx: Float, cz: Float, bx: Float, bz: Float
    ) {
        playerX = px.coerceIn(-mapBoundX, mapBoundX)
        playerZ = pz.coerceIn(-mapBoundZ, mapBoundZ)
        playerY = groundHeightAt(playerX, playerZ)
        carX = cx.coerceIn(-mapBoundX, mapBoundX)
        carZ = cz.coerceIn(-mapBoundZ, mapBoundZ)
        bikeX = bx.coerceIn(-mapBoundX, mapBoundX)
        bikeZ = bz.coerceIn(-mapBoundZ, mapBoundZ)
    }

    fun buildGhostPosition(): Pair<Float, Float> {
        val yaw = (playerYawDeg * PI / 180.0).toFloat()
        val dist = if (buildGhostType.isCompound) 6.2f else 4.6f
        val gx = (playerX + sin(yaw) * dist).coerceIn(-mapBoundX + 2f, mapBoundX - 2f)
        val gz = (playerZ - cos(yaw) * dist).coerceIn(-mapBoundZ + 2f, mapBoundZ - 2f)
        return gx to gz
    }

    fun SetJoystick(x: Float, y: Float) {
        val len = sqrt(x * x + y * y)
        if (len > 1f) {
            joystickX = x / len
            joystickY = y / len
        } else {
            joystickX = x.coerceIn(-1f, 1f)
            joystickY = y.coerceIn(-1f, 1f)
        }
    }

    fun SetDriveControls(steer: Float, throttle: Float) {
        driveSteer = steer.coerceIn(-1f, 1f)
        driveThrottle = throttle.coerceIn(-1f, 1f)
    }

    fun TriggerHorn() {
        hornPulse = 1.0f
    }

    fun EnterVehicle(): Boolean {
        if (sceneMode != SceneMode.EXTERIOR || isDriving || !isNearCar) return false
        isDriving = true
        activeVehicleMode = VehicleMode.CAR
        joystickX = 0f
        joystickY = 0f
        camYawDeg = carYawDeg
        onDriveStarted?.invoke()
        return true
    }

    fun EnterMotorbike(): Boolean {
        if (sceneMode != SceneMode.EXTERIOR || isDriving || !isNearBike) return false
        isDriving = true
        activeVehicleMode = VehicleMode.MOTORBIKE
        joystickX = 0f
        joystickY = 0f
        camYawDeg = bikeYawDeg
        onDriveStarted?.invoke()
        return true
    }

    fun ExitVehicle() {
        if (!isDriving) return
        val wasBike = activeVehicleMode == VehicleMode.MOTORBIKE
        isDriving = false
        activeVehicleMode = VehicleMode.NONE
        carSpeed = 0f
        bikeSpeed = 0f
        bikeLeanDeg = 0f
        driveSteer = 0f
        driveThrottle = 0f
        val rad = ((if (wasBike) bikeYawDeg else carYawDeg) * PI / 180.0).toFloat()
        val refX = if (wasBike) bikeX else carX
        val refZ = if (wasBike) bikeZ else carZ
        val offset = if (wasBike) 1.35f else 1.9f
        playerX = (refX - cos(rad) * offset).coerceIn(-mapBoundX, mapBoundX)
        playerZ = (refZ - sin(rad) * offset).coerceIn(-mapBoundZ, mapBoundZ)
        playerY = groundHeightAt(playerX, playerZ)
    }

    fun UseNearestPortal(): SceneMode? {
        val portal = nearestPortal ?: return null
        sceneMode = portal.toScene
        isDriving = false
        joystickX = 0f
        joystickY = 0f
        when (portal.toScene) {
            SceneMode.INTERIOR_CAFE, SceneMode.INTERIOR_MART -> {
                playerX = 0f
                playerZ = 3.2f
                playerY = 0f
                playerYawDeg = 0f
                camYawDeg = 0f
                camPitchDeg = 18f
            }
            SceneMode.EXTERIOR -> {
                if (portal.fromScene == SceneMode.INTERIOR_CAFE) {
                    playerX = -13.4f
                    playerZ = 5.0f
                } else {
                    playerX = 14.2f
                    playerZ = -8.8f
                }
                playerY = groundHeightAt(playerX, playerZ)
                playerYawDeg = 180f
                camYawDeg = 180f
                camPitchDeg = 22f
            }
        }
        onSceneEntered?.invoke(portal.toScene)
        return portal.toScene
    }

    fun Jump() {
        if (!isDriving) {
            jumpBufferTimer = 0.14f
        }
    }

    fun AddCameraOrbit(deltaYawDeg: Float, deltaPitchDeg: Float) {
        camYawDeg = (camYawDeg + deltaYawDeg) % 360f
        camPitchDeg = (camPitchDeg + deltaPitchDeg).coerceIn(10f, 48f)
    }

    fun ResetPlayer() {
        sceneMode = SceneMode.EXTERIOR
        isDriving = false
        activeVehicleMode = VehicleMode.NONE
        carSpeed = 0f
        bikeSpeed = 0f
        bikeLeanDeg = 0f
        carX = 6.2f
        carZ = 3.2f
        carYawDeg = 180f
        bikeX = -5.6f
        bikeZ = -2.4f
        bikeYawDeg = 90f
        playerX = -8.0f
        playerZ = 0.0f
        playerY = groundHeightAt(playerX, playerZ)
        playerVelY = 0f
        playerYawDeg = 90f
        camYawDeg = 90f
        camPitchDeg = 22f
        joystickX = 0f
        joystickY = 0f
    }

    fun Interact(): NpcDefinition? {
        val id = nearestNpcId ?: return null
        return GameCatalog.npcs.find { it.id == id }
    }

    fun snapshotMinimap(): MinimapSnapshot {
        val extNpcs = npcs.filter { it.scene == SceneMode.EXTERIOR }.map {
            Triple(it.id, it.x, it.z)
        }
        return MinimapSnapshot(
            playerX = playerX,
            playerZ = playerZ,
            playerYawDeg = if (isDriving) carYawDeg else playerYawDeg,
            carX = carX,
            carZ = carZ,
            carYawDeg = carYawDeg,
            isDriving = isDriving,
            sceneMode = sceneMode,
            npcPositions = extNpcs,
            mapHalfWidth = mapBoundX + 1.5f,
            mapHalfDepth = mapBoundZ + 1.5f,
            mergeMode = worldConfig.mergeMode,
            placedObjectDots = placedObjects.map { Triple(it.x, it.z, it.colorHex) }
        )
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        worldTimeSec += dt
        if (hornPulse > 0f) hornPulse = (hornPulse - dt * 2.4f).coerceAtLeast(0f)

        updateTraffic(dt)
        updateNpcs(dt)

        if (previewOrbitMode) {
            currentMoveAmount = 0f
            walkPhase += dt * 1.4f
            return
        }

        if (isDriving && sceneMode == SceneMode.EXTERIOR) {
            stepDriving(dt)
        } else {
            stepWalking(dt)
        }

        updateContextualDetectors()
    }

    private fun stepDriving(dt: Float) {
        if (activeVehicleMode == VehicleMode.MOTORBIKE) {
            val maxFwd = 17.5f
            val maxRev = -4.0f
            if (abs(driveThrottle) > 0.05f) {
                bikeSpeed = (bikeSpeed + driveThrottle * 18.5f * dt).coerceIn(maxRev, maxFwd)
            } else {
                val drag = 8.8f * dt
                bikeSpeed = when {
                    bikeSpeed > drag -> bikeSpeed - drag
                    bikeSpeed < -drag -> bikeSpeed + drag
                    else -> 0f
                }
            }
            if (abs(bikeSpeed) > 0.25f) {
                val turnSign = if (bikeSpeed >= 0f) 1f else -1f
                bikeYawDeg = (bikeYawDeg + driveSteer * turnSign * 124f * dt) % 360f
            }
            val targetLean = -driveSteer * (abs(bikeSpeed) / 14f).coerceIn(0f, 1f) * 18f
            bikeLeanDeg += (targetLean - bikeLeanDeg) * (dt * 9f).coerceAtMost(1f)

            val rad = (bikeYawDeg * PI / 180.0).toFloat()
            val nextX = (bikeX + sin(rad) * bikeSpeed * dt).coerceIn(-mapBoundX + 0.5f, mapBoundX - 0.5f)
            val nextZ = (bikeZ - cos(rad) * bikeSpeed * dt).coerceIn(-mapBoundZ + 0.5f, mapBoundZ - 0.5f)
            if (!isBlockedByWater(nextX, bikeZ)) bikeX = nextX
            if (!isBlockedByWater(bikeX, nextZ)) bikeZ = nextZ
            val resolved = resolveStaticCollisions(bikeX, bikeZ, 0.78f)
            bikeX = resolved.first
            bikeZ = resolved.second

            playerX = bikeX
            playerZ = bikeZ
            playerY = groundHeightAt(bikeX, bikeZ)
            playerYawDeg = bikeYawDeg
            camYawDeg = lerpAngle(camYawDeg, bikeYawDeg, (dt * 5.2f).coerceAtMost(1f))
            currentMoveAmount = 0f
            return
        }

        val maxFwd = 13.5f
        val maxRev = -5.5f
        if (abs(driveThrottle) > 0.05f) {
            carSpeed = (carSpeed + driveThrottle * 14.0f * dt).coerceIn(maxRev, maxFwd)
        } else {
            val drag = 7.5f * dt
            carSpeed = when {
                carSpeed > drag -> carSpeed - drag
                carSpeed < -drag -> carSpeed + drag
                else -> 0f
            }
        }

        if (abs(carSpeed) > 0.35f) {
            val turnSign = if (carSpeed >= 0f) 1f else -1f
            carYawDeg = (carYawDeg + driveSteer * turnSign * 92f * dt) % 360f
        }

        val rad = (carYawDeg * PI / 180.0).toFloat()
        val moveX = sin(rad) * carSpeed * dt
        val moveZ = -cos(rad) * carSpeed * dt
        val nextX = (carX + moveX).coerceIn(-mapBoundX + 0.5f, mapBoundX - 0.5f)
        val nextZ = (carZ + moveZ).coerceIn(-mapBoundZ + 0.5f, mapBoundZ - 0.5f)

        if (!isBlockedByWater(nextX, carZ)) carX = nextX
        if (!isBlockedByWater(carX, nextZ)) carZ = nextZ
        val resolved = resolveStaticCollisions(carX, carZ, 1.15f)
        carX = resolved.first
        carZ = resolved.second

        playerX = carX
        playerZ = carZ
        playerY = groundHeightAt(carX, carZ)
        playerYawDeg = carYawDeg

        camYawDeg = lerpAngle(camYawDeg, carYawDeg, (dt * 4.5f).coerceAtMost(1f))
        currentMoveAmount = 0f
    }

    private fun stepWalking(dt: Float) {
        val rad = (camYawDeg * PI / 180.0).toFloat()
        val forwardX = sin(rad)
        val forwardZ = -cos(rad)
        val rightX = cos(rad)
        val rightZ = sin(rad)

        val inputMag = sqrt(joystickX * joystickX + joystickY * joystickY)
        val moveX = rightX * joystickX + forwardX * (-joystickY)
        val moveZ = rightZ * joystickX + forwardZ * (-joystickY)

        val baseSpeed = 6.4f * speedMultiplier
        if (inputMag > 0.08f) {
            if (sceneMode == SceneMode.EXTERIOR) {
                val nextX = (playerX + moveX * baseSpeed * dt).coerceIn(-mapBoundX, mapBoundX)
                val nextZ = (playerZ + moveZ * baseSpeed * dt).coerceIn(-mapBoundZ, mapBoundZ)
                if (!isBlockedByWater(nextX, playerZ)) playerX = nextX
                if (!isBlockedByWater(playerX, nextZ)) playerZ = nextZ
                val resolved = resolveStaticCollisions(playerX, playerZ, 0.55f)
                playerX = resolved.first
                playerZ = resolved.second
            } else {
                // Interior cozy room bounds
                playerX = (playerX + moveX * baseSpeed * 0.85f * dt).coerceIn(-5.2f, 5.2f)
                playerZ = (playerZ + moveZ * baseSpeed * 0.85f * dt).coerceIn(-1.6f, 4.8f)
            }

            val targetYaw = (atan2(moveX, -moveZ) * 180.0 / PI).toFloat()
            playerYawDeg = lerpAngle(playerYawDeg, targetYaw, (dt * 12f).coerceAtMost(1f))
            currentMoveAmount = inputMag.coerceIn(0f, 1f)
            walkPhase += dt * (8.5f + inputMag * 3.5f) * speedMultiplier
        } else {
            currentMoveAmount = (currentMoveAmount - dt * 7f).coerceAtLeast(0f)
            walkPhase += dt * 1.5f
        }

        val groundY = if (sceneMode == SceneMode.EXTERIOR) groundHeightAt(playerX, playerZ) else 0f
        if (isGrounded) coyoteTimer = 0.1f else coyoteTimer = (coyoteTimer - dt).coerceAtLeast(0f)
        if (jumpBufferTimer > 0f) {
            jumpBufferTimer = (jumpBufferTimer - dt).coerceAtLeast(0f)
            if (coyoteTimer > 0f) {
                playerVelY = 8.4f
                isGrounded = false
                coyoteTimer = 0f
                jumpBufferTimer = 0f
            }
        }
        playerVelY -= 22.0f * dt
        playerY += playerVelY * dt
        if (playerY <= groundY) {
            playerY = groundY
            playerVelY = 0f
            isGrounded = true
        }
    }

    private fun updateContextualDetectors() {
        currentZoneName = when (sceneMode) {
            SceneMode.INTERIOR_CAFE -> "Kafe Desa (Interior)"
            SceneMode.INTERIOR_MART -> "City Mart (Interior)"
            SceneMode.EXTERIOR -> when {
                playerX < -2.6f -> "Zona Desa"
                playerX > 2.6f -> "Zona Kota"
                else -> "Jembatan Desa–Kota"
            }
        }

        if (sceneMode == SceneMode.EXTERIOR) {
            if (abs(playerX) < 1.8f && abs(playerZ) < 3.0f) onBridgeVisited?.invoke()
            if (playerX in 13.5f..21.5f && playerZ in -4.0f..4.0f) onPlazaVisited?.invoke()
        }

        // Near personal car check
        isNearCar = if (sceneMode == SceneMode.EXTERIOR && !isDriving) {
            val dx = carX - playerX
            val dz = carZ - playerZ
            sqrt(dx * dx + dz * dz) < 3.6f
        } else {
            false
        }

        // Near personal motorbike check
        isNearBike = if (sceneMode == SceneMode.EXTERIOR && !isDriving) {
            val dx = bikeX - playerX
            val dz = bikeZ - playerZ
            sqrt(dx * dx + dz * dz) < 3.2f
        } else {
            false
        }

        // Nearest door portal check
        nearestPortal = if (!isDriving) {
            GameCatalog.portals
                .filter { it.fromScene == sceneMode }
                .map { portal ->
                    val dx = portal.x - playerX
                    val dz = portal.z - playerZ
                    portal to sqrt(dx * dx + dz * dz)
                }
                .filter { it.second < 2.8f }
                .minByOrNull { it.second }
                ?.first
        } else {
            null
        }

        // Nearest NPC check within active scene
        var bestId: String? = null
        var bestName: String? = null
        var bestDist = 4.0f
        if (!isDriving) {
            GameCatalog.npcs.forEachIndexed { idx, def ->
                if (def.scene != sceneMode) return@forEachIndexed
                val actor = npcs[idx]
                val dx = actor.x - playerX
                val dz = actor.z - playerZ
                val d = sqrt(dx * dx + dz * dz)
                if (d < bestDist) {
                    bestDist = d
                    bestId = actor.id
                    bestName = def.name
                }
            }
        }
        nearestNpcId = bestId
        nearestNpcName = bestName
    }

    private fun updateNpcs(dt: Float) {
        GameCatalog.npcs.forEachIndexed { index, def ->
            val actor = npcs[index]
            if (def.scene == SceneMode.EXTERIOR) {
                val t = worldTimeSec * 0.45f + index * 1.7f
                val targetX = if (def.id == "npc_dina") {
                    sin(t) * def.patrolRadius
                } else {
                    def.homeX + cos(t) * def.patrolRadius
                }
                val targetZ = if (def.id == "npc_dina") {
                    def.homeZ * 0.5f + sin(t * 2f) * 0.4f
                } else {
                    def.homeZ + sin(t * 0.9f) * def.patrolRadius * 0.65f
                }
                val dx = targetX - actor.x
                val dz = targetZ - actor.z
                if (sqrt(dx * dx + dz * dz) > 0.02f) {
                    actor.yawDeg = (atan2(dx, -dz) * 180.0 / PI).toFloat()
                }
                actor.x = targetX
                actor.z = targetZ
                actor.y = groundHeightAt(actor.x, actor.z)
                actor.walkPhase += dt * 4.8f
            } else {
                actor.x = def.homeX + sin(worldTimeSec * 0.6f + index) * def.patrolRadius
                actor.z = def.homeZ
                actor.y = 0f
                actor.yawDeg = 180f
                actor.walkPhase += dt * 2.1f
            }
        }
    }

    private fun updateTraffic(dt: Float) {
        val zLimit = 24f * worldConfig.cityScale
        val active = activeTrafficCount()
        for (i in 0 until active) {
            val car = trafficCars[i]
            car.z += car.speed * car.direction * dt
            if (car.z > zLimit) car.z = -zLimit
            if (car.z < -zLimit) car.z = zLimit
        }
    }

    fun groundHeightAt(x: Float, z: Float): Float {
        if (abs(x) <= 3.1f && abs(z) <= 2.6f) {
            val nx = (x / 3.1f).coerceIn(-1f, 1f)
            return 0.14f + (1f - nx * nx) * 0.62f
        }
        return 0f
    }

    private fun isBlockedByWater(x: Float, z: Float): Boolean {
        val inRiverX = abs(x) < 2.2f
        val onBridgeZ = abs(z) < 2.5f
        return inRiverX && !onBridgeZ
    }

    private fun resolveStaticCollisions(x: Float, z: Float, radius: Float): Pair<Float, Float> {
        var rx = x
        var rz = z
        for (box in solidColliders) {
            val res = pushOutOfBox(rx, rz, radius, box.minX, box.maxX, box.minZ, box.maxZ)
            rx = res.first
            rz = res.second
        }
        val objs = placedObjects
        for (obj in objs) {
            if (!obj.type.isSolid) continue
            val half = obj.type.baseRadius * obj.scale * 0.72f
            val res = pushOutOfBox(rx, rz, radius, obj.x - half, obj.x + half, obj.z - half, obj.z + half)
            rx = res.first
            rz = res.second
        }
        return rx to rz
    }

    private fun pushOutOfBox(
        x: Float, z: Float, radius: Float,
        minX: Float, maxX: Float, minZ: Float, maxZ: Float
    ): Pair<Float, Float> {
        var rx = x
        var rz = z
        val clampedX = rx.coerceIn(minX, maxX)
        val clampedZ = rz.coerceIn(minZ, maxZ)
        val dx = rx - clampedX
        val dz = rz - clampedZ
        val distSq = dx * dx + dz * dz
        if (distSq < radius * radius) {
            val dist = sqrt(distSq)
            if (dist > 0.0001f) {
                val push = radius - dist
                rx += (dx / dist) * push
                rz += (dz / dist) * push
            } else {
                rx = minX - radius
            }
        }
        return rx to rz
    }

    private fun lerpAngle(from: Float, to: Float, t: Float): Float {
        var diff = ((to - from + 540f) % 360f) - 180f
        if (diff < -180f) diff += 360f
        return from + diff * t
    }

    private data class BoxCollider(val minX: Float, val maxX: Float, val minZ: Float, val maxZ: Float)

    private val solidColliders: List<BoxCollider> = listOf(
        BoxCollider(-18.5f, -13.5f, -10.5f, -5.5f),
        BoxCollider(-18.5f, -13.5f, 5.5f, 10.5f),
        BoxCollider(-11.0f, -6.5f, -12.8f, -8.2f),
        BoxCollider(-11.5f, -7.2f, 8.2f, 12.6f),
        BoxCollider(-12.2f, -9.8f, -1.2f, 1.2f),
        BoxCollider(14.5f, 20.5f, -15.5f, -9.5f),
        BoxCollider(14.5f, 21.0f, 8.5f, 15.0f),
        BoxCollider(20.5f, 25.0f, -4.5f, 4.5f),
        BoxCollider(12.2f, 16.0f, -18.5f, -14.5f)
    )
}
