package com.example.client.ui.modals

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.*
import com.example.server.world.BestiaryCatalog
import kotlin.math.cos
import kotlin.math.sin

/**
 * Character Loadout, Stats, Equipment Summary, and Interactive Avatar Modal.
 */
@Composable
fun HeroProfileModal(viewModel: GameViewModel) {
    val player by viewModel.currentPlayer.collectAsState()
    val skills by viewModel.skills.collectAsState()
    val equipment by viewModel.equipment.collectAsState()
    val quest by viewModel.quest.collectAsState()
    val gameMode by viewModel.gameMode.collectAsState()
    val kills by viewModel.bestiaryKills.collectAsState()

    val totalLevel = skills.values.sumOf { it.baseLevel }
    val attackBonus = equipment.values.filterNotNull().sumOf { it.statBonus }
    val totalKills = kills.values.sum()
    var previewYaw by remember { mutableFloatStateOf(0.4f) }

    Dialog(onDismissRequest = { viewModel.closeSystemModal() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF141B24), RoundedCornerShape(12.dp))
                .border(2.dp, Color(0xFF4F6680), RoundedCornerShape(12.dp))
                .padding(14.dp)
                .testTag("hero_profile_modal"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(player.name, color = Color(0xFFFFD54F), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = if (gameMode == GameMode.MATURE_18_PLUS) "18+ Dark Realm Adventurer" else "PG-13 Realm Adventurer",
                        color = Color(0xFF80DEEA),
                        fontSize = 11.sp
                    )
                }
                IconButton(onClick = { viewModel.closeSystemModal() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Hero Profile", tint = Color.White)
                }
            }

            // Interactive 360 Hero Avatar & Combat Summary Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D1219), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF2B3A4A), RoundedCornerShape(8.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1A2430))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                previewYaw += dragAmount.x * 0.025f
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val sway = sin(previewYaw) * 10f
                        // Aura ring
                        drawCircle(Color(0x3340C4FF), radius = 38f, center = Offset(cx, cy + 20f))
                        // Cape
                        drawRect(Color(0xFF2E4D32), topLeft = Offset(cx - 18f - sway * 0.4f, cy - 12f), size = Size(36f, 44f))
                        // Platebody
                        drawRect(Color(0xFF1C6B74), topLeft = Offset(cx - 14f, cy - 10f), size = Size(28f, 30f))
                        // Head + Greathelm
                        drawCircle(Color(0xFFEBC29E), radius = 11f, center = Offset(cx, cy - 22f))
                        drawArc(Color(0xFF90A4AE), startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(cx - 12f, cy - 35f), size = Size(24f, 22f))
                        // Weapon glow
                        drawLine(Color(0xFFFFD54F), Offset(cx + 18f, cy + 12f), Offset(cx + 26f + sway * 0.3f, cy - 20f), strokeWidth = 5f)
                    }
                    Text(
                        text = "Drag",
                        color = Color(0xFF90A4AE),
                        fontSize = 8.sp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatBadgeRow("Combat Level", "${player.combatLevel}", Color(0xFFFF8A80))
                    StatBadgeRow("Total Level", "$totalLevel", Color(0xFFFFD54F))
                    StatBadgeRow("Gear Power", "+$attackBonus", Color(0xFF69F0AE))
                    StatBadgeRow("Quest Points", "${quest.questPoints}", Color(0xFF80DEEA))
                    StatBadgeRow("Monsters Slain", "$totalKills", Color(0xFFCE93D8))
                }
            }

            // Equipment Slots Breakdown
            Text("Equipped Gear", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D1219), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EquipmentSlot.entries.filter { it != EquipmentSlot.NONE }.forEach { slot ->
                    val eqItem = equipment[slot]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(slot.name.lowercase().replaceFirstChar { it.uppercase() }, color = Color(0xFF90A4AE), fontSize = 11.sp)
                        Text(
                            text = eqItem?.let { "${it.name} (+${it.statBonus})" } ?: "Empty",
                            color = if (eqItem != null) Color(0xFFFFD54F) else Color(0xFF546E7A),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadgeRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color(0xFFB0BEC5), fontSize = 11.sp)
        Text(value, color = valueColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/**
 * Complete Eldergen Creature Bestiary & Interactive Rotatable Monster Turntable Inspector.
 */
@Composable
fun BestiaryModal(
    viewModel: GameViewModel,
    initialCreatureType: WorldEntityType? = null
) {
    val kills by viewModel.bestiaryKills.collectAsState()
    val entities by viewModel.activeEntities.collectAsState()
    var selected by remember {
        mutableStateOf(
            BestiaryCatalog.CREATURES.find { it.type == initialCreatureType }
                ?: BestiaryCatalog.CREATURES.first()
        )
    }
    var turntableYaw by remember { mutableFloatStateOf(0.25f) }

    Dialog(onDismissRequest = { viewModel.closeSystemModal() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .background(Color(0xFF141B24), RoundedCornerShape(12.dp))
                .border(2.dp, Color(0xFF546E7A), RoundedCornerShape(12.dp))
                .padding(12.dp)
                .testTag("bestiary_modal"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Pets, contentDescription = null, tint = Color(0xFFFF8A65))
                    Text("Eldergen Bestiary (${BestiaryCatalog.CREATURES.size})", color = Color(0xFFFFD54F), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
                IconButton(onClick = { viewModel.closeSystemModal() }) {
                    Icon(Icons.Default.Close, contentDescription = "Close Bestiary", tint = Color.White)
                }
            }

            // Interactive Turntable Monster Inspector Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D131C), RoundedCornerShape(8.dp))
                    .border(1.dp, Color(0xFF2D3E52), RoundedCornerShape(8.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1B2432))
                        .pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                turntableYaw += drag.x * 0.03f
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    MonsterTurntablePreview(entry = selected, yawRad = turntableYaw, modifier = Modifier.fillMaxSize())
                    Text("Spin", color = Color(0xFF90A4AE), fontSize = 8.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp))
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("${selected.name} (Lv ${selected.combatLevel})", color = Color(0xFFFFD54F), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${selected.maxHp} HP • Max Hit ${selected.maxHit}", color = Color(0xFFFF8A80), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Weakness: ${selected.weakness}", color = Color(0xFF80DEEA), fontSize = 10.sp)
                    Text("Drops: ${selected.rareDropName}", color = Color(0xFF69F0AE), fontSize = 10.sp)
                    Text("Kills: ${kills[selected.type] ?: 0}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Text(selected.description, color = Color(0xFFCFD8DC), fontSize = 11.sp)

            val spawn = entities.find { it.type == selected.type && !it.isDepleted }
            if (spawn != null) {
                Button(
                    onClick = {
                        viewModel.walkToWorldCoord(spawn.x, spawn.z)
                        viewModel.closeSystemModal()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("Navigate to ${selected.name} (${selected.biome})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Creature Directory List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(BestiaryCatalog.CREATURES) { creature ->
                    val isSel = creature.type == selected.type
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (isSel) Color(0xFF263547) else Color(0xFF101720))
                            .border(1.dp, if (isSel) Color(0xFFFFD54F) else Color(0xFF253242), RoundedCornerShape(7.dp))
                            .clickable { selected = creature }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(creature.primaryColorHex))
                                    .border(1.dp, Color(creature.accentColorHex), CircleShape)
                            )
                            Column {
                                Text(creature.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(creature.biome, color = Color(0xFF90A4AE), fontSize = 10.sp)
                            }
                        }
                        Text("Lv ${creature.combatLevel} • ${kills[creature.type] ?: 0} KC", color = Color(0xFFFFD54F), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonsterTurntablePreview(
    entry: CreatureBestiaryEntry,
    yawRad: Float,
    modifier: Modifier = Modifier
) {
    val mainCol = Color(entry.primaryColorHex)
    val accentCol = Color(entry.accentColorHex)
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val spinX = sin(yawRad) * 14f
        val wingSpread = 16f + absCos(yawRad) * 16f

        // Pedestal disc
        drawOval(Color(0x5540C4FF), topLeft = Offset(cx - 34f, cy + 28f), size = Size(68f, 16f))

        when (entry.type) {
            WorldEntityType.SHADOW_WYVERN, WorldEntityType.CRIMSON_DRAKE, WorldEntityType.OBSIDIAN_GARGOYLE -> {
                // Draconic / Gargoyle Wings & Horned Head
                val leftWing = Path().apply {
                    moveTo(cx - 6f, cy)
                    lineTo(cx - wingSpread - spinX * 0.3f, cy - 24f)
                    lineTo(cx - wingSpread * 0.7f, cy + 8f)
                    close()
                }
                val rightWing = Path().apply {
                    moveTo(cx + 6f, cy)
                    lineTo(cx + wingSpread - spinX * 0.3f, cy - 24f)
                    lineTo(cx + wingSpread * 0.7f, cy + 8f)
                    close()
                }
                drawPath(leftWing, color = mainCol.copy(alpha = 0.85f))
                drawPath(rightWing, color = mainCol.copy(alpha = 0.85f))
                drawRect(mainCol, topLeft = Offset(cx - 12f, cy - 8f), size = Size(24f, 34f))
                drawCircle(mainCol, radius = 12f, center = Offset(cx + spinX * 0.25f, cy - 20f))
                drawLine(accentCol, Offset(cx - 6f + spinX * 0.25f, cy - 28f), Offset(cx - 14f, cy - 42f), strokeWidth = 4f)
                drawLine(accentCol, Offset(cx + 6f + spinX * 0.25f, cy - 28f), Offset(cx + 14f, cy - 42f), strokeWidth = 4f)
            }
            WorldEntityType.MOSS_GIANT -> {
                drawRect(accentCol, topLeft = Offset(cx - 18f, cy - 12f), size = Size(36f, 40f))
                drawCircle(mainCol, radius = 14f, center = Offset(cx - 18f, cy - 10f))
                drawCircle(mainCol, radius = 14f, center = Offset(cx + 18f, cy - 10f))
                drawCircle(mainCol, radius = 16f, center = Offset(cx + spinX * 0.2f, cy - 24f))
            }
            else -> {
                drawRect(mainCol, topLeft = Offset(cx - 12f, cy - 6f), size = Size(24f, 34f))
                drawCircle(mainCol, radius = 11f, center = Offset(cx + spinX * 0.2f, cy - 19f))
                drawCircle(accentCol, radius = 9f, center = Offset(cx - 18f - spinX * 0.2f, cy + 6f))
            }
        }
    }
}

private fun absCos(v: Float): Float {
    val c = cos(v)
    return if (c < 0f) -c else c
}
