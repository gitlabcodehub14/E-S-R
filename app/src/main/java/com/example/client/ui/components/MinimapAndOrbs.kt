package com.example.client.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.server.model.Player
import com.example.server.model.WorldEntity
import com.example.server.model.WorldEntityType
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MinimapAndOrbs(
    player: Player,
    otherPlayers: List<Player>,
    entities: List<WorldEntity>,
    inHouse: Boolean,
    cameraYaw: Float,
    onCompassClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Curved Status Orbs along left edge of Minimap (HP, Prayer, Run Energy)
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            StatusOrb(
                value = player.hp,
                maxValue = player.maxHp,
                fillColor = Color(0xFFD32F2F),
                icon = Icons.Default.Favorite,
                modifier = Modifier.offset(x = 8.dp)
            )
            StatusOrb(
                value = player.prayer,
                maxValue = player.maxPrayer,
                fillColor = Color(0xFF00ACC1),
                icon = Icons.Default.Shield,
                modifier = Modifier.offset(x = 0.dp)
            )
            StatusOrb(
                value = player.runEnergy,
                maxValue = 100,
                fillColor = Color(0xFFFBC02D),
                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                modifier = Modifier.offset(x = 8.dp)
            )
        }

        // Circular 2D Minimap + Rotating Compass Button
        Box(modifier = Modifier.size(116.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(if (inHouse) Color(0xFF2D2218) else Color(0xFF1F381E))
                    .border(3.dp, Color(0xFF5D4037), CircleShape)
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val scale = 2.6f // pixels per world unit
                val yawRad = Math.toRadians(cameraYaw.toDouble())
                val maxRadius = cx - 5f

                // Rotate world terrain landmarks with camera's Y-axis orientation
                if (!inHouse) {
                    // Cobblestone road strip along X = 0
                    val roadStart = worldToMinimapOffset(0f, -28f, player.x, player.y, cx, cy, scale, yawRad)
                    val roadEnd = worldToMinimapOffset(0f, 14f, player.x, player.y, cx, cy, scale, yawRad)
                    drawLine(
                        color = Color(0xFF6D5A47),
                        start = roadStart,
                        end = roadEnd,
                        strokeWidth = 8f
                    )
                    // Water stream along X = 10
                    val riverStart = worldToMinimapOffset(10f, -12f, player.x, player.y, cx, cy, scale, yawRad)
                    val riverEnd = worldToMinimapOffset(10f, 12f, player.x, player.y, cx, cy, scale, yawRad)
                    drawLine(
                        color = Color(0xFF1E88E5),
                        start = riverStart,
                        end = riverEnd,
                        strokeWidth = 6f
                    )
                    // Castle gatehouse curtain wall along Z = -12
                    val gateLeft = worldToMinimapOffset(-12f, -12f, player.x, player.y, cx, cy, scale, yawRad)
                    val gateRight = worldToMinimapOffset(12f, -12f, player.x, player.y, cx, cy, scale, yawRad)
                    drawLine(
                        color = Color(0xFF78909C),
                        start = gateLeft,
                        end = gateRight,
                        strokeWidth = 6f
                    )
                    // Wilderness ditch boundary along Z = -28
                    val wildLeft = worldToMinimapOffset(-12f, -28f, player.x, player.y, cx, cy, scale, yawRad)
                    val wildRight = worldToMinimapOffset(12f, -28f, player.x, player.y, cx, cy, scale, yawRad)
                    drawLine(
                        color = Color(0xFFD32F2F),
                        start = wildLeft,
                        end = wildRight,
                        strokeWidth = 3f
                    )
                }

                // Render unique rotated 2D icons for Trees, NPCs, Bank Booths, Rocks, and Props
                entities.forEach { ent ->
                    val pos = worldToMinimapOffset(ent.x, ent.z, player.x, player.y, cx, cy, scale, yawRad)
                    val relX = pos.x - cx
                    val relY = pos.y - cy
                    if (relX * relX + relY * relY <= maxRadius * maxRadius) {
                        drawMinimapEntityIcon(entity = ent, center = pos)
                    }
                }

                // Other multiplayer players (white dots rotated around player)
                otherPlayers.forEach { other ->
                    val pos = worldToMinimapOffset(other.x, other.y, player.x, player.y, cx, cy, scale, yawRad)
                    val relX = pos.x - cx
                    val relY = pos.y - cy
                    if (relX * relX + relY * relY <= maxRadius * maxRadius) {
                        drawCircle(Color.Black, 5.2f, pos)
                        drawCircle(Color.White, 3.8f, pos)
                    }
                }

                // Center local player indicator + camera look direction chevron
                drawCircle(Color.Black, 5.8f, Offset(cx, cy))
                drawCircle(Color.White, 4.4f, Offset(cx, cy))
                drawCircle(Color(0xFFFFD54F), 2.2f, Offset(cx, cy))
            }

            // Rotating Compass Button (N) synced with camera's Y-axis rotation
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF261E18))
                    .border(1.5.dp, Color(0xFFFFD54F), CircleShape)
                    .clickable { onCompassClick() }
                    .testTag("compass_reset_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = -cameraYaw },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.width / 2f
                        // North needle pointer at top of rotating compass dial
                        val arrow = Path().apply {
                            moveTo(r, 3f)
                            lineTo(r - 4f, 9f)
                            lineTo(r + 4f, 9f)
                            close()
                        }
                        drawPath(arrow, color = Color(0xFFFF5252))
                    }
                    Text(
                        text = "N",
                        color = Color(0xFFFF5252),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * Projects 3D world (X, Z) coordinates relative to the player into 2D minimap pixels,
 * rotated smoothly around the player by the camera's Y-axis yaw angle.
 */
fun worldToMinimapOffset(
    worldX: Float,
    worldZ: Float,
    playerX: Float,
    playerZ: Float,
    centerX: Float,
    centerY: Float,
    scale: Float,
    cameraYawRad: Double
): Offset {
    val dx = worldX - playerX
    val dz = worldZ - playerZ
    val cosYaw = cos(cameraYawRad).toFloat()
    val sinYaw = sin(cameraYawRad).toFloat()
    val rotatedX = dx * cosYaw - dz * sinYaw
    val rotatedZ = dx * sinYaw + dz * cosYaw
    return Offset(centerX + rotatedX * scale, centerY + rotatedZ * scale)
}

/**
 * Renders distinct 2D minimap icons for NPCs, Bank Booths, Trees, Mining Rocks, and World Objects.
 */
fun DrawScope.drawMinimapEntityIcon(entity: WorldEntity, center: Offset) {
    when (entity.type) {
        WorldEntityType.OAK_TREE, WorldEntityType.MAGIC_TREE -> {
            val isMagic = entity.type == WorldEntityType.MAGIC_TREE
            if (entity.isDepleted) {
                // Depleted stump ring
                drawCircle(Color(0xFF5D4037), 3.2f, center)
                drawCircle(Color(0xFF8D6E63), 1.8f, center)
            } else {
                // Trunk shadow + layered green/arcane tree canopy
                drawCircle(Color(0xFF3E2723), 5.6f, center + Offset(0f, 1.2f))
                val canopyMain = if (isMagic) Color(0xFF42A5F5) else Color(0xFF2E7D32)
                val canopyHighlight = if (isMagic) Color(0xFFB388FF) else Color(0xFF66BB6A)
                drawCircle(canopyMain, 5.4f, center)
                drawCircle(canopyHighlight, 3.0f, center - Offset(1.0f, 1.0f))
            }
        }

        WorldEntityType.IRON_ROCK, WorldEntityType.RUNITE_ROCK -> {
            val isRunite = entity.type == WorldEntityType.RUNITE_ROCK
            val rockPath = Path().apply {
                moveTo(center.x, center.y - 4.8f)
                lineTo(center.x + 4.5f, center.y)
                lineTo(center.x, center.y + 4.5f)
                lineTo(center.x - 4.5f, center.y)
                close()
            }
            drawPath(rockPath, color = Color(0xFF546E7A))
            drawPath(rockPath, color = Color(0xFF263238), style = Stroke(width = 1.2f))
            if (!entity.isDepleted) {
                val oreColor = if (isRunite) Color(0xFF26C6DA) else Color(0xFFD87A4A)
                drawCircle(oreColor, 2.0f, center)
            }
        }

        WorldEntityType.BANK_BOOTH -> {
            // Classic Eldergen Gold Coin / Bank Vault icon
            drawRoundRect(
                color = Color(0xFF4A148C),
                topLeft = Offset(center.x - 6f, center.y - 5.5f),
                size = Size(12f, 11f),
                cornerRadius = CornerRadius(2.5f, 2.5f)
            )
            drawRoundRect(
                color = Color(0xFFFFD54F),
                topLeft = Offset(center.x - 4.2f, center.y - 3.5f),
                size = Size(8.4f, 7f),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
            drawLine(
                color = Color(0xFF8D4E1D),
                start = Offset(center.x - 3.2f, center.y),
                end = Offset(center.x + 3.2f, center.y),
                strokeWidth = 1.5f
            )
        }

        WorldEntityType.GE_BOOTH -> {
            // Grand Exchange Coin & Balance Scales badge
            drawCircle(Color(0xFF00695C), 6.2f, center)
            drawCircle(Color(0xFFFFD54F), 5.6f, center, style = Stroke(width = 1.4f))
            drawLine(
                color = Color(0xFFFFD54F),
                start = Offset(center.x - 3.5f, center.y),
                end = Offset(center.x + 3.5f, center.y),
                strokeWidth = 1.6f
            )
            drawCircle(Color(0xFFFFEB3B), 1.8f, Offset(center.x - 2.5f, center.y + 1.8f))
            drawCircle(Color(0xFFFFEB3B), 1.8f, Offset(center.x + 2.5f, center.y + 1.8f))
        }

        WorldEntityType.SHOPKEEPER -> {
            // NPC Shopkeeper: Yellow dot + gold coin stall ring
            drawCircle(Color(0xFF2E7D32), 5.8f, center)
            drawCircle(Color(0xFFFFEB3B), 4.2f, center)
            drawCircle(Color(0xFF8D4E1D), 1.6f, center)
        }

        WorldEntityType.CAPTAIN_ROWAN -> {
            // Quest NPC: Cyan/Blue Quest Star Crest
            drawCircle(Color(0xFF0D47A1), 5.8f, center)
            drawCircle(Color(0xFF40C4FF), 4.2f, center)
            drawCircle(Color(0xFFFFD54F), 1.8f, center)
        }

        WorldEntityType.CASTLE_GUARD,
        WorldEntityType.BRIAR_GOBLIN,
        WorldEntityType.ASHEN_SKELETON,
        WorldEntityType.MOSS_GIANT,
        WorldEntityType.OBSIDIAN_GARGOYLE -> {
            if (!entity.isDepleted) {
                // Standard Eldergen NPC/Creature dot with black outline
                drawCircle(Color.Black, 4.6f, center)
                drawCircle(Color(0xFFFFEB3B), 3.4f, center)
            }
        }

        WorldEntityType.DARK_KNIGHT_BOSS,
        WorldEntityType.SHADOW_WYVERN,
        WorldEntityType.CRIMSON_DRAKE -> {
            if (!entity.isDepleted) {
                // Apex Boss / Draconic Red Skull Crest icon
                drawCircle(Color.Black, 7.0f, center)
                drawCircle(Color(0xFFD50000), 5.6f, center)
                drawCircle(Color.White, 1.3f, center + Offset(-1.8f, -1f))
                drawCircle(Color.White, 1.3f, center + Offset(1.8f, -1f))
                drawLine(
                    color = Color.White,
                    start = center + Offset(-2f, 2.2f),
                    end = center + Offset(2f, 2.2f),
                    strokeWidth = 1.4f
                )
            }
        }

        WorldEntityType.HOUSE_PORTAL -> {
            drawCircle(Color(0xFF9C27B0), 5.8f, center)
            drawCircle(Color(0xFFE1BEE7), 3.0f, center)
        }

        WorldEntityType.LOOT_CHEST -> {
            drawRect(Color(0xFF6D4C41), topLeft = center - Offset(4.5f, 3.5f), size = Size(9f, 7f))
            drawRect(Color(0xFFFFD54F), topLeft = center - Offset(4.5f, 3.5f), size = Size(9f, 2.5f))
        }

        WorldEntityType.GROUND_LOOT -> {
            drawCircle(if (entity.isRareBeam) Color(0xFFFFD54F) else Color(0xFFFF5252), 3.4f, center)
        }

        else -> Unit
    }
}

@Composable
private fun StatusOrb(
    value: Int,
    maxValue: Int,
    fillColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val ratio = if (maxValue > 0) (value.toFloat() / maxValue).coerceIn(0f, 1f) else 0f
    Row(
        modifier = modifier
            .background(Color(0xCC1E1813), RoundedCornerShape(16.dp))
            .border(1.5.dp, Color(0xFF6D5344), RoundedCornerShape(16.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "$value",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0xFF1A1A1A))
                .border(1.dp, Color.Gray, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(ratio)
                    .align(Alignment.BottomCenter)
                    .background(fillColor)
            )
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
        }
    }
}
