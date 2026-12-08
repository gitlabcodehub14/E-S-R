package com.example.client.ui.tabs

import android.opengl.GLSurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.client.engine.gl.RS3Renderer
import com.example.client.engine.gl.RaycastResult
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.ActionState
import com.example.server.model.GameMode
import com.example.server.model.WorldEntityType
import com.example.server.world.BestiaryCatalog
import kotlin.math.roundToInt

@Composable
fun WorldMapTab(
    viewModel: GameViewModel,
    renderer: RS3Renderer,
    onCameraYawChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val player by viewModel.currentPlayer.collectAsState()
    val gameMode by viewModel.gameMode.collectAsState()
    val houseState by viewModel.houseState.collectAsState()
    val activeEntities by viewModel.activeEntities.collectAsState()
    val otherPlayers by viewModel.otherPlayers.collectAsState()
    val projectiles by viewModel.projectiles.collectAsState()
    val hitSplats by viewModel.hitSplats.collectAsState()
    val selectedTargetId by viewModel.selectedTargetId.collectAsState()
    val visualStyle by viewModel.visualStyle.collectAsState()
    val plugins by viewModel.pluginEnabledMap.collectAsState()

    val isDark = gameMode == GameMode.MATURE_18_PLUS

    // Keep renderer synchronized with latest ViewModel state & active plugins
    LaunchedEffect(player) {
        renderer.playerX = player.x
        renderer.playerZ = player.y
        renderer.playerYaw = player.yaw
        renderer.playerActionState = runCatching { ActionState.valueOf(player.actionState) }
            .getOrDefault(ActionState.IDLE)
        renderer.equippedWeapon = player.equippedWeapon
    }
    LaunchedEffect(isDark) { renderer.isDarkMode = isDark }
    LaunchedEffect(houseState) { renderer.houseState = houseState }
    LaunchedEffect(activeEntities) { renderer.worldEntities = activeEntities }
    LaunchedEffect(otherPlayers) { renderer.remotePlayers = otherPlayers }
    LaunchedEffect(projectiles) { renderer.projectiles = projectiles }
    LaunchedEffect(selectedTargetId) { renderer.selectedTargetId = selectedTargetId }
    LaunchedEffect(visualStyle) { renderer.visualStyle = visualStyle }
    LaunchedEffect(plugins) {
        renderer.showEntityOutlines = plugins["entity_outlines"] ?: true
        renderer.showTileMarkers = plugins["tile_markers"] ?: true
        renderer.showLootBeams = plugins["loot_beams"] ?: true
        renderer.showAtmosphericParticles = plugins["atmospheric_particles"] ?: true
    }
    DisposableEffect(viewModel, renderer) {
        renderer.onFpsSample = { fps -> viewModel.updateFpsTelemetry(fps) }
        onDispose { renderer.onFpsSample = null }
    }

    // Frame tick so 3D-projected overlays & minimap rotation track moving actors & lerped camera smoothly
    var frameTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos {
                frameTick = it
                onCameraYawChanged(renderer.cameraAngle)
            }
        }
    }
    // Read frameTick so the overlay recomposes per frame cleanly
    val currentTimeMs = remember(frameTick) { System.currentTimeMillis() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        var glViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }
        DisposableEffect(renderer) {
            renderer.renderManager.onResume()
            onDispose {
                glViewRef?.onPause()
                renderer.renderManager.onPause()
                glViewRef = null
            }
        }

        // OpenGL ES 2.0 3D Viewport
        AndroidView(
            factory = { context ->
                GLSurfaceView(context).apply {
                    setEGLContextClientVersion(2)
                    preserveEGLContextOnPause = true
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Touch layer for 360-degree camera orbit, pinch-to-zoom, and 3D Raycast Tap
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        renderer.orbitCamera(
                            deltaYaw = -pan.x * 0.35f,
                            deltaPitch = pan.y * 0.15f,
                            zoomFactor = zoom
                        )
                    }
                }
                .pointerInput(activeEntities, otherPlayers) {
                    detectTapGestures { offset ->
                        val hit = renderer.raycastTap(offset.x, offset.y, activeEntities, otherPlayers)
                        if (hit != null) {
                            when (hit) {
                                is RaycastResult.GroundHit -> {
                                    renderer.clickMarkerX = hit.x
                                    renderer.clickMarkerZ = hit.z
                                }
                                is RaycastResult.EntityHit -> {
                                    renderer.clickMarkerX = hit.entity.x
                                    renderer.clickMarkerZ = hit.entity.z
                                }
                                is RaycastResult.RemotePlayerHit -> {
                                    renderer.clickMarkerX = hit.player.x
                                    renderer.clickMarkerZ = hit.player.y
                                }
                            }
                            renderer.clickMarkerUntil = System.currentTimeMillis() + 900L
                            viewModel.handleWorldRaycast(hit)
                        }
                    }
                }
        )

        // ==================== 3D-PROJECTED HUD OVERLAYS ====================
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Local Player Overhead Status (HP bar, Prayer icon, PK Skull, Public Chat)
            val showLocalHp = player.hp < player.maxHp || player.actionState == ActionState.FIGHTING.name
            val localTopProj = renderer.projectWorldToScreen(player.x, 2.35f, player.y)
            if (localTopProj.visible) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset {
                        IntOffset((localTopProj.x - 48f).roundToInt(), (localTopProj.y - 46f).roundToInt())
                    }
                ) {
                    if ((currentTimeMs - player.publicChatTimestamp) < 4000L && player.publicChatText.isNotBlank()) {
                        Text(
                            text = player.publicChatText,
                            color = Color(0xFFFFEB3B),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(Color(0x99000000), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (player.isSkulled) {
                            OverheadBadge(icon = Icons.Default.Warning, tint = Color.White, bg = Color(0xCC333333))
                        }
                        if (player.activePrayer.isNotBlank()) {
                            OverheadBadge(icon = Icons.Default.Security, tint = Color(0xFFFFD54F), bg = Color(0xCC1B2B38))
                        }
                    }
                    if (showLocalHp) {
                        Spacer(modifier = Modifier.height(2.dp))
                        WorldHealthBar(hp = player.hp, maxHp = player.maxHp, widthDp = 46)
                    }
                }
            }

            // 2. Remote Players Overhead Usernames, Prayer/Skull Badges & 4s Public Chat
            otherPlayers.forEach { remote ->
                val proj = renderer.projectWorldToScreen(remote.x, 2.35f, remote.y)
                if (proj.visible) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.offset {
                            IntOffset((proj.x - 52f).roundToInt(), (proj.y - 44f).roundToInt())
                        }
                    ) {
                        if ((currentTimeMs - remote.publicChatTimestamp) < 4000L && remote.publicChatText.isNotBlank()) {
                            Text(
                                text = remote.publicChatText,
                                color = Color(0xFFFFEB3B),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .background(Color(0x99000000), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (remote.isSkulled) {
                                OverheadBadge(icon = Icons.Default.Warning, tint = Color.White, bg = Color(0xCC333333))
                            }
                            if (remote.activePrayer.isNotBlank()) {
                                OverheadBadge(icon = Icons.Default.Security, tint = Color(0xFFFFD54F), bg = Color(0xCC1B2B38))
                            }
                        }
                        Text(
                            text = "${remote.name} (${remote.combatLevel})",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(Color(0x88000000), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // 3. NPC, Monster & Boss Overhead Health Bars, Nameplates & Ground Loot Tags
            val showOutlines = plugins["entity_outlines"] ?: true
            val showLootTags = plugins["loot_beams"] ?: true
            activeEntities.forEach { entity ->
                if (!entity.isDepleted && BestiaryCatalog.isCombatCreature(entity.type)) {
                    val isApex = entity.type == WorldEntityType.DARK_KNIGHT_BOSS ||
                        entity.type == WorldEntityType.CRIMSON_DRAKE ||
                        entity.type == WorldEntityType.SHADOW_WYVERN
                    val showBar = isApex || entity.hp < entity.maxHp || (showOutlines && selectedTargetId == entity.id)
                    val headHeight = when (entity.type) {
                        WorldEntityType.DARK_KNIGHT_BOSS, WorldEntityType.CRIMSON_DRAKE, WorldEntityType.SHADOW_WYVERN -> 3.4f
                        WorldEntityType.MOSS_GIANT, WorldEntityType.OBSIDIAN_GARGOYLE -> 2.85f
                        WorldEntityType.BRIAR_GOBLIN -> 1.65f
                        else -> 2.25f
                    }
                    val proj = renderer.projectWorldToScreen(entity.x, headHeight, entity.z)
                    if (proj.visible) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.offset {
                                IntOffset((proj.x - if (isApex) 68f else 42f).roundToInt(), (proj.y - 36f).roundToInt())
                            }
                        ) {
                            if (currentTimeMs < entity.shoutUntil && entity.shoutText.isNotBlank()) {
                                Text(
                                    text = entity.shoutText,
                                    color = Color(0xFFFF8A65),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .background(Color(0xBB1A0D0D), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            if (isApex || (showOutlines && selectedTargetId == entity.id)) {
                                Text(
                                    text = "${entity.name} (Lv ${entity.level})",
                                    color = if (isApex) Color(0xFFFF5252) else Color(0xFFFFD54F),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .background(Color(0xA6000000), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            if (showBar) {
                                WorldHealthBar(
                                    hp = entity.hp,
                                    maxHp = entity.maxHp,
                                    widthDp = if (isApex) 88 else 52
                                )
                            }
                        }
                    }
                } else if (showLootTags && entity.type == WorldEntityType.GROUND_LOOT) {
                    val proj = renderer.projectWorldToScreen(entity.x, 0.85f, entity.z)
                    if (proj.visible) {
                        val totalVal = entity.lootItems.sumOf { it.first.value * it.second }
                        Text(
                            text = "${entity.lootItems.firstOrNull()?.first?.name ?: "Loot"} (${totalVal}gp)",
                            color = if (entity.isRareBeam) Color(0xFFFFD54F) else Color(0xFF80DEEA),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .offset { IntOffset((proj.x - 42f).roundToInt(), (proj.y - 16f).roundToInt()) }
                                .background(Color(0xAA101318), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            // 4. 3D-Projected Floating Hit Splats
            hitSplats.forEach { splat ->
                val ageFraction = ((currentTimeMs - splat.createdAt).coerceAtLeast(0L) / 1400f).coerceIn(0f, 1f)
                val proj = renderer.projectWorldToScreen(splat.worldX, splat.worldY + ageFraction * 0.65f, splat.worldZ)
                if (proj.visible) {
                    val bgColor = when {
                        splat.isHeal -> Color(0xFF2E7D32)
                        splat.isBlock -> Color(0xFF1565C0)
                        else -> Color(0xFFC62828)
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((proj.x - 16f).roundToInt(), (proj.y - 16f).roundToInt()) }
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(bgColor)
                            .border(1.5.dp, Color(0xFFFFD54F), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (splat.isHeal) "+${splat.damage}" else "${splat.damage}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldHealthBar(hp: Int, maxHp: Int, widthDp: Int) {
    val ratio = if (maxHp > 0) (hp.toFloat() / maxHp.toFloat()).coerceIn(0f, 1f) else 0f
    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .height(6.dp)
            .background(Color(0xFFB71C1C), RoundedCornerShape(2.dp))
            .border(0.5.dp, Color.Black, RoundedCornerShape(2.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(ratio)
                .background(Color(0xFF4CAF50))
        )
    }
}

@Composable
private fun OverheadBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    bg: Color
) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, Color(0xFFFFD54F), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(11.dp))
    }
}
