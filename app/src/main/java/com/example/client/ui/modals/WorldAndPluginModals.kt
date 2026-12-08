package com.example.client.ui.modals

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.client.plugins.PluginCategory
import com.example.client.plugins.PluginRegistry
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.*
import com.example.server.world.BestiaryCatalog
import kotlin.math.roundToInt

/**
 * 2020+ Modular Client Plugin Hub, HUD Layout Switcher & GPU Shader Style Selector.
 */
@Composable
fun PluginHubModal(viewModel: GameViewModel) {
    val enabledMap by viewModel.pluginEnabledMap.collectAsState()
    val hudMode by viewModel.hudLayoutMode.collectAsState()
    val visualStyle by viewModel.visualStyle.collectAsState()
    val hudOpacity by viewModel.hudOpacity.collectAsState()
    var filterCat by remember { mutableStateOf<PluginCategory?>(null) }

    Dialog(onDismissRequest = { viewModel.closeSystemModal() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .background(Color(0xFF141B24), RoundedCornerShape(12.dp))
                .border(2.dp, Color(0xFF7E57C2), RoundedCornerShape(12.dp))
                .padding(12.dp)
                .testTag("plugin_hub_modal"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Extension, contentDescription = null, tint = Color(0xFFCE93D8))
                    Text("Plugin Hub & Visual Engine", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
                IconButton(onClick = { viewModel.closeSystemModal() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Plugin Hub", tint = Color.White)
                }
            }

            // HUD Layout Mode Switcher
            Text("HUD Layout Preset", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                HudLayoutMode.entries.forEach { mode ->
                    val sel = hudMode == mode
                    Surface(
                        color = if (sel) Color(0xFF283A4E) else Color(0xFF0E141C),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, if (sel) Color(0xFF80DEEA) else Color(0xFF2A3848), RoundedCornerShape(6.dp))
                            .clickable { viewModel.setHudLayoutMode(mode) }
                    ) {
                        Text(
                            text = mode.label,
                            color = if (sel) Color(0xFF80DEEA) else Color(0xFFB0BEC5),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // OpenGL Visual Shader Presets
            Text("3D Shader & Graphics Style", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                RenderVisualStyle.entries.forEach { style ->
                    val sel = visualStyle == style
                    Surface(
                        color = if (sel) Color(0xFF3E2B57) else Color(0xFF0E141C),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, if (sel) Color(0xFFCE93D8) else Color(0xFF2A3848), RoundedCornerShape(6.dp))
                            .clickable { viewModel.setVisualStyle(style) }
                    ) {
                        Text(
                            text = style.title.split(" ").first(),
                            color = if (sel) Color(0xFFE1BEE7) else Color(0xFFB0BEC5),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // HUD Glass Opacity Slider
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("HUD Glass ${(hudOpacity * 100).roundToInt()}%", color = Color(0xFFB0BEC5), fontSize = 10.sp)
                Slider(
                    value = hudOpacity,
                    onValueChange = { viewModel.setHudOpacity(it) },
                    valueRange = 0.50f..0.98f,
                    modifier = Modifier.weight(1f)
                )
            }

            // Plugin Category Chips
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(label = "All", selected = filterCat == null) { filterCat = null }
                PluginCategory.entries.forEach { cat ->
                    FilterChip(label = cat.label, selected = filterCat == cat) { filterCat = cat }
                }
            }

            val visiblePlugins = PluginRegistry.ALL_PLUGINS.filter { filterCat == null || it.category == filterCat }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(visiblePlugins) { plugin ->
                    val checked = enabledMap[plugin.id] ?: plugin.defaultEnabled
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0E141C), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF283747), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(plugin.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(plugin.description, color = Color(0xFF90A4AE), fontSize = 9.sp)
                        }
                        Switch(
                            checked = checked,
                            onCheckedChange = { viewModel.togglePlugin(plugin.id, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) Color(0xFF283A4E) else Color(0xFF0E141C),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .border(1.dp, if (selected) Color(0xFF80DEEA) else Color(0xFF2B3B4E), RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Text(label, color = Color.White, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

/**
 * Interactive Vector World Map Overlay allowing tap-to-walk across Eldergen biomes.
 */
@Composable
fun WorldMapOverlayModal(viewModel: GameViewModel) {
    val player by viewModel.currentPlayer.collectAsState()
    val entities by viewModel.activeEntities.collectAsState()

    Dialog(onDismissRequest = { viewModel.closeSystemModal() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141B24), RoundedCornerShape(12.dp))
                .border(2.dp, Color(0xFF66BB6A), RoundedCornerShape(12.dp))
                .padding(12.dp)
                .testTag("world_map_modal"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Eldergen World Map (Tap to Walk)", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = { viewModel.closeSystemModal() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Map", tint = Color.White)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.5.dp, Color(0xFF3E4E60), RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val worldX = ((offset.x / size.width) * 24f) - 12f
                            val worldZ = ((offset.y / size.height) * 56f) - 44f
                            viewModel.walkToWorldCoord(worldX, worldZ)
                            viewModel.closeSystemModal()
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    fun wx(x: Float) = ((x + 12f) / 24f) * w
                    fun wz(z: Float) = ((z + 44f) / 56f) * h

                    // 3 Biomes: Wilderness North, Castle Courtyard, Meadow South
                    drawRect(Color(0xFF281D1B), topLeft = Offset.Zero, size = Size(w, wz(-28f)))
                    drawRect(Color(0xFF2B2F36), topLeft = Offset(0f, wz(-28f)), size = Size(w, wz(-12f) - wz(-28f)))
                    drawRect(Color(0xFF374719), topLeft = Offset(0f, wz(-12f)), size = Size(w, h - wz(-12f)))

                    // Dirt Main Road
                    drawRect(Color(0xFF6B5D4A), topLeft = Offset(wx(-1.6f), wz(-28f)), size = Size(wx(1.6f) - wx(-1.6f), h - wz(-28f)))
                    // Pond in lower-right
                    drawOval(Color(0xFF3A5A88), topLeft = Offset(wx(6.5f), wz(5f)), size = Size(w * 0.26f, h * 0.14f))
                    // Gatehouse Wall line
                    drawLine(Color(0xFFB0BEC5), Offset(0f, wz(-12f)), Offset(wx(-1.5f), wz(-12f)), strokeWidth = 6f)
                    drawLine(Color(0xFFB0BEC5), Offset(wx(1.5f), wz(-12f)), Offset(w, wz(-12f)), strokeWidth = 6f)
                    // Bank building rectangle
                    drawRect(Color(0xFF78909C), topLeft = Offset(wx(-9f), wz(-6.5f)), size = Size(wx(-3.2f) - wx(-9f), wz(-1.8f) - wz(-6.5f)))

                    entities.forEach { ent ->
                        if (!ent.isDepleted) {
                            val col = when {
                                ent.type == WorldEntityType.BANK_BOOTH || ent.type == WorldEntityType.GE_BOOTH -> Color(0xFFFFD54F)
                                BestiaryCatalog.isCombatCreature(ent.type) -> Color(0xFFFF5252)
                                else -> Color(0xFF81C784)
                            }
                            drawCircle(col, radius = 6f, center = Offset(wx(ent.x), wz(ent.z)))
                        }
                    }

                    // Local player indicator
                    drawCircle(Color.Black, radius = 9f, center = Offset(wx(player.x), wz(player.y)))
                    drawCircle(Color.White, radius = 6.5f, center = Offset(wx(player.x), wz(player.y)))
                }

                // Region Labels
                Text("WILDERNESS (PvP)", color = Color(0xFFFF8A80), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.TopCenter).padding(6.dp))
                Text("ELDERGEN VILLAGE", color = Color(0xFFFFD54F), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.BottomStart).padding(6.dp))
            }

            // Quick Fast-Walk Chips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Bank" to (-3f to -4f), "Courtyard" to (0f to -16f), "Wilderness" to (0f to -31f)).forEach { (label, pt) ->
                    Button(
                        onClick = {
                            viewModel.walkToWorldCoord(pt.first, pt.second)
                            viewModel.closeSystemModal()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF283A4E))
                    ) {
                        Text(label, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

/**
 * Clan Vanguard Roster & World Server Hop Selector.
 */
@Composable
fun ClanAndRealmsModal(viewModel: GameViewModel) {
    val clanMembers by viewModel.clanMembers.collectAsState()
    val currentWorld by viewModel.currentWorldNumber.collectAsState()

    Dialog(onDismissRequest = { viewModel.closeSystemModal() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .background(Color(0xFF141B24), RoundedCornerShape(12.dp))
                .border(2.dp, Color(0xFF4DD0E1), RoundedCornerShape(12.dp))
                .padding(12.dp)
                .testTag("clan_social_modal"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Clan Citadel & World Select", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = { viewModel.closeSystemModal() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Clan", tint = Color.White)
                }
            }

            Text("Select Realm Server (Current: World $currentWorld)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            BestiaryCatalog.REALM_WORLDS.forEach { realm ->
                val isCur = realm.worldNumber == currentWorld
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (isCur) Color(0xFF1F384A) else Color(0xFF0E141C))
                        .border(1.dp, if (isCur) Color(0xFF4DD0E1) else Color(0xFF283747), RoundedCornerShape(7.dp))
                        .clickable { viewModel.switchRealmWorld(realm.worldNumber) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("W${realm.worldNumber}: ${realm.name} (${realm.region})", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(realm.activity, color = Color(0xFF90A4AE), fontSize = 9.sp)
                    }
                    Text("${realm.population} online • ${realm.pingMs}ms", color = Color(0xFF69F0AE), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Text("Vanguard Clan Roster", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(clanMembers) { member ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0E141C), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (member.isOnline) Color(0xFF4CAF50) else Color.Gray))
                            Column {
                                Text("${member.name} (${member.rank})", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(member.worldLabel, color = Color(0xFF90A4AE), fontSize = 9.sp)
                            }
                        }
                        Text("Lv ${member.combatLevel}", color = Color(0xFFFFD54F), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

/**
 * Slayer Contracts & Milestone Achievements Modal.
 */
@Composable
fun SlayerAndAchievementsModal(viewModel: GameViewModel) {
    val task by viewModel.slayerTask.collectAsState()
    val kills by viewModel.bestiaryKills.collectAsState()
    val skills by viewModel.skills.collectAsState()
    val quest by viewModel.quest.collectAsState()

    val totalKills = kills.values.sum()
    val totalLevel = skills.values.sumOf { it.baseLevel }
    val achievements = listOf(
        AchievementMilestone("slayer_novice", "Guardian of Eldergen", "Combat", "Defeat 10 monsters across any biome", totalKills.coerceAtMost(10), 10, 15),
        AchievementMilestone("master_skiller", "Rising Artisan", "Skills", "Reach Total Level 80", totalLevel.coerceAtMost(80), 80, 20),
        AchievementMilestone("citadel_hero", "Castle Gate Hero", "Quests", "Complete The Castle Gate Threat", quest.questPoints.coerceAtMost(1), 1, 25),
        AchievementMilestone("boss_victor", "Dragonbane", "Bosses", "Defeat Dark Knight Commander or Crimson Drake", ((kills[WorldEntityType.DARK_KNIGHT_BOSS] ?: 0) + (kills[WorldEntityType.CRIMSON_DRAKE] ?: 0)).coerceAtMost(1), 1, 50)
    )

    Dialog(onDismissRequest = { viewModel.closeSystemModal() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141B24), RoundedCornerShape(12.dp))
                .border(2.dp, Color(0xFFFFD54F), RoundedCornerShape(12.dp))
                .padding(12.dp)
                .testTag("slayer_achievements_modal"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Slayer Contracts & Achievements", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = { viewModel.closeSystemModal() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Slayer", tint = Color.White)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E141C), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF4E342E), RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("Active Slayer Contract: ${task.monsterName}", color = Color(0xFFFF8A65), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Remaining: ${task.remaining} / ${task.total} • Streak: ${task.streak} • Points: ${task.slayerPoints}", color = Color.White, fontSize = 11.sp)
                Button(
                    onClick = { viewModel.requestNewSlayerTask() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6D3C1D))
                ) {
                    Text(if (task.remaining == 0) "Claim Next Slayer Contract" else "Re-Assign Slayer Target", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Text("Realm Milestones", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            achievements.forEach { ach ->
                val done = ach.current >= ach.target
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0E141C), RoundedCornerShape(7.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(ach.title, color = if (done) Color(0xFF69F0AE) else Color(0xFFFFD54F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("${ach.current}/${ach.target} (${ach.rewardPoints} pts)", color = Color.White, fontSize = 10.sp)
                    }
                    Text(ach.description, color = Color(0xFF90A4AE), fontSize = 9.sp)
                    LinearProgressIndicator(
                        progress = { (ach.current.toFloat() / ach.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = if (done) Color(0xFF4CAF50) else Color(0xFFFFB300),
                        trackColor = Color(0xFF222A36)
                    )
                }
            }
        }
    }
}

/**
 * Live Session XP/hr Analyzer & Loot Drop Tracker Modal.
 */
@Composable
fun LootAndXpTrackerModal(viewModel: GameViewModel) {
    val lootTracker by viewModel.lootTracker.collectAsState()
    val sessionXp by viewModel.sessionTotalXp.collectAsState()
    val startMs by viewModel.sessionStartMs.collectAsState()
    val skills by viewModel.skills.collectAsState()

    val elapsedHours = ((System.currentTimeMillis() - startMs).coerceAtLeast(60_000L) / 3_600_000.0)
    val xpPerHour = (sessionXp / elapsedHours).roundToInt()
    val totalLootGp = lootTracker.sumOf { it.estimatedGp }

    Dialog(onDismissRequest = { viewModel.closeSystemModal() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .background(Color(0xFF141B24), RoundedCornerShape(12.dp))
                .border(2.dp, Color(0xFF69F0AE), RoundedCornerShape(12.dp))
                .padding(12.dp)
                .testTag("loot_xp_modal"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("XP Analyzer & Loot Log", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = { viewModel.closeSystemModal() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Tracker", tint = Color.White)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier.weight(1f).background(Color(0xFF0E141C), RoundedCornerShape(8.dp)).padding(8.dp)
                ) {
                    Text("Session XP", color = Color(0xFF90A4AE), fontSize = 10.sp)
                    Text("+$sessionXp XP", color = Color(0xFF69F0AE), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Text("~$xpPerHour XP/hr", color = Color(0xFF80DEEA), fontSize = 10.sp)
                }
                Column(
                    modifier = Modifier.weight(1f).background(Color(0xFF0E141C), RoundedCornerShape(8.dp)).padding(8.dp)
                ) {
                    Text("Loot Value", color = Color(0xFF90A4AE), fontSize = 10.sp)
                    Text("$totalLootGp GP", color = Color(0xFFFFD54F), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${lootTracker.size} drops", color = Color(0xFFFFAB91), fontSize = 10.sp)
                }
            }

            Text("Skill Levels", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(SkillType.ATTACK, SkillType.STRENGTH, SkillType.MAGIC, SkillType.WOODCUTTING, SkillType.MINING).forEach { st ->
                    val sp = skills[st]
                    Column(
                        modifier = Modifier.weight(1f).background(Color(0xFF0E141C), RoundedCornerShape(6.dp)).padding(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(st.displayName.take(3).uppercase(), color = Color(0xFF80DEEA), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text("${sp?.baseLevel ?: 1}", color = Color(0xFFFFD54F), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            Text("Recent Monster Drops", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (lootTracker.isEmpty()) {
                    item {
                        Text("Defeat monsters across Eldergen to populate real-time drop logs.", color = Color(0xFF90A4AE), fontSize = 11.sp)
                    }
                } else {
                    items(lootTracker) { drop ->
                        Row(
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF0E141C), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${drop.quantity}x ${drop.itemName} (${drop.sourceName})", color = if (drop.isRare) Color(0xFFFFD54F) else Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Text("+${drop.estimatedGp} gp", color = Color(0xFF69F0AE), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Binary Cache Archive & Shared Wire Protocol Diagnostics Modal.
 */
@Composable
fun CacheAndProtocolModal(viewModel: GameViewModel) {
    val cache by viewModel.cacheSummary.collectAsState()
    val fps by viewModel.fpsEstimate.collectAsState()
    val ticks by viewModel.serverTickCount.collectAsState()
    val packets by viewModel.packetCount.collectAsState()
    val style by viewModel.visualStyle.collectAsState()

    Dialog(onDismissRequest = { viewModel.closeSystemModal() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .background(Color(0xFF141B24), RoundedCornerShape(12.dp))
                .border(2.dp, Color(0xFFFFB74D), RoundedCornerShape(12.dp))
                .padding(12.dp)
                .testTag("cache_inspector_modal"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Engine, Cache Archive & Protocol", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = { viewModel.closeSystemModal() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Engine Info", tint = Color.White)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF0E141C), RoundedCornerShape(8.dp)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Runtime Telemetry", color = Color(0xFF80DEEA), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Renderer: OpenGL ES 2.0 (${style.title}) • ${fps.roundToInt()} FPS", color = Color.White, fontSize = 10.sp)
                Text("Wire Protocol: :shared ELDR v2 (17 Opcodes) • Packets: $packets • Server Ticks: $ticks", color = Color.White, fontSize = 10.sp)
                Text("Binary Cache: ELDC rev ${cache.revision} • ${cache.entryCount} assets • ${cache.compressedBytes}B / ${cache.rawBytes}B (CRC32 ${if (cache.crcVerified) "OK" else "ERR"})", color = Color(0xFF69F0AE), fontSize = 10.sp)
            }

            Text("Indexed Binary Archives", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(cache.groupCounts.entries.toList()) { (group, count) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().background(Color(0xFF0E141C), RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${group.name} (${group.archiveFileName})", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Text("$count indexed", color = Color(0xFFFFD54F), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
