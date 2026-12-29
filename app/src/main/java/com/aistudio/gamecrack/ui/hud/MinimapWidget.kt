package com.aistudio.gamecrack.ui.hud

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aistudio.gamecrack.game.GameCatalog
import com.aistudio.gamecrack.game.MapMergeMode
import com.aistudio.gamecrack.game.MinimapSnapshot
import com.aistudio.gamecrack.game.SceneMode
import com.aistudio.gamecrack.game.WaypointTarget
import kotlin.math.sqrt

@Composable
fun MinimapCanvasCard(
    snapshot: MinimapSnapshot,
    activeWaypoint: WaypointTarget?,
    widthDp: Dp,
    heightDp: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val clickableMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        modifier = modifier
            .size(width = widthDp, height = heightDp)
            .clip(RoundedCornerShape(14.dp))
            .then(clickableMod),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0E1A22).copy(alpha = 0.9f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val hw = snapshot.mapHalfWidth.coerceAtLeast(18f)
            val hd = snapshot.mapHalfDepth.coerceAtLeast(16f)
            fun wx(x: Float): Float = ((x + hw) / (hw * 2f)) * size.width
            fun wz(z: Float): Float = ((z + hd) / (hd * 2f)) * size.height

            if (snapshot.sceneMode != SceneMode.EXTERIOR) {
                // Interior mini floorplan
                drawRoundRect(
                    color = if (snapshot.sceneMode == SceneMode.INTERIOR_CAFE) Color(0xFF4A311D) else Color(0xFF1F2D3B),
                    topLeft = Offset(size.width * 0.14f, size.height * 0.14f),
                    size = Size(size.width * 0.72f, size.height * 0.72f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Exit mat
                drawCircle(
                    color = Color(0xFF00D4B4),
                    radius = 7f,
                    center = Offset(size.width * 0.5f, size.height * 0.76f)
                )
                val ix = ((snapshot.playerX + 6f) / 12f) * size.width
                val iz = ((snapshot.playerZ + 6f) / 12f) * size.height
                drawCircle(color = Color.White, radius = 6f, center = Offset(ix, iz))
                return@Canvas
            }

            // West zone (Village or merged Mega-City)
            val westColor = if (snapshot.mergeMode == MapMergeMode.MEGA_CITY) Color(0xFF23303D) else Color(0xFF214A2B)
            val eastColor = if (snapshot.mergeMode == MapMergeMode.GREEN_VILLAGE) Color(0xFF214A2B) else Color(0xFF23303D)
            drawRect(
                color = westColor,
                topLeft = Offset(0f, 0f),
                size = Size(wx(-2.4f), size.height)
            )
            // East zone (City or merged Green Village)
            drawRect(
                color = eastColor,
                topLeft = Offset(wx(2.4f), 0f),
                size = Size(size.width - wx(2.4f), size.height)
            )
            // River
            drawRect(
                color = Color(0xFF167EA8),
                topLeft = Offset(wx(-2.4f), 0f),
                size = Size(wx(2.4f) - wx(-2.4f), size.height)
            )
            // Main City Avenue
            drawRect(
                color = Color(0xFF10161D),
                topLeft = Offset(wx(7.0f), 0f),
                size = Size(wx(12.0f) - wx(7.0f), size.height)
            )
            // Horizontal road + bridge
            drawRect(
                color = Color(0xFF7A5533),
                topLeft = Offset(wx(-3.2f), wz(-2.4f)),
                size = Size(wx(3.2f) - wx(-3.2f), wz(2.4f) - wz(-2.4f))
            )
            drawRect(
                color = Color(0xFF151C24),
                topLeft = Offset(wx(3.2f), wz(-2.1f)),
                size = Size(wx(18.0f) - wx(3.2f), wz(2.1f) - wz(-2.1f))
            )

            // Enterable portal doors
            GameCatalog.portals.filter { it.fromScene == SceneMode.EXTERIOR }.forEach { door ->
                drawCircle(
                    color = if (door.toScene == SceneMode.INTERIOR_CAFE) Color(0xFFF5A623) else Color(0xFF00D4B4),
                    radius = 5f,
                    center = Offset(wx(door.x), wz(door.z))
                )
            }

            // Custom placed & merged objects
            snapshot.placedObjectDots.forEach { (ox, oz, colorHex) ->
                drawRect(
                    color = Color(colorHex),
                    topLeft = Offset(wx(ox) - 3.2f, wz(oz) - 3.2f),
                    size = Size(6.4f, 6.4f)
                )
            }

            // NPC dots
            snapshot.npcPositions.forEach { (_, nx, nz) ->
                drawCircle(
                    color = Color(0xFFFFD166).copy(alpha = 0.8f),
                    radius = 3.2f,
                    center = Offset(wx(nx), wz(nz))
                )
            }

            // Personal car diamond
            if (!snapshot.isDriving) {
                val cx = wx(snapshot.carX)
                val cy = wz(snapshot.carZ)
                drawRect(
                    color = Color(0xFF56CCF2),
                    topLeft = Offset(cx - 4.5f, cy - 4.5f),
                    size = Size(9f, 9f)
                )
            }

            // Active GPS Waypoint beacon
            if (activeWaypoint != null && activeWaypoint.sceneHint == SceneMode.EXTERIOR) {
                val gx = wx(activeWaypoint.x)
                val gy = wz(activeWaypoint.z)
                drawCircle(
                    color = Color(0xFFF5A623).copy(alpha = 0.35f),
                    radius = 11f,
                    center = Offset(gx, gy)
                )
                drawCircle(
                    color = Color(0xFFF5A623),
                    radius = 4.5f,
                    center = Offset(gx, gy)
                )
                // Dashed-like guide line from player to waypoint
                drawLine(
                    color = Color(0xFFF5A623).copy(alpha = 0.55f),
                    start = Offset(wx(snapshot.playerX), wz(snapshot.playerZ)),
                    end = Offset(gx, gy),
                    strokeWidth = 2f
                )
            }

            // Player directional arrow
            val px = wx(snapshot.playerX)
            val py = wz(snapshot.playerZ)
            rotate(degrees = snapshot.playerYawDeg, pivot = Offset(px, py)) {
                val arrow = Path().apply {
                    moveTo(px, py - 8f)
                    lineTo(px + 5.5f, py + 6f)
                    lineTo(px, py + 3f)
                    lineTo(px - 5.5f, py + 6f)
                    close()
                }
                drawPath(arrow, color = Color.White)
            }
        }
    }
}

fun distanceToWaypointMeters(snapshot: MinimapSnapshot, wp: WaypointTarget?): Int {
    if (wp == null) return 0
    val dx = wp.x - snapshot.playerX
    val dz = wp.z - snapshot.playerZ
    return sqrt(dx * dx + dz * dz).toInt()
}
