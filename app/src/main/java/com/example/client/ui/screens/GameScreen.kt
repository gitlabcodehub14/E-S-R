package com.example.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.client.engine.gl.RS3Renderer
import com.example.client.ui.components.*
import com.example.client.ui.tabs.*
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.GameMode

enum class StonePanelTab(val title: String, val icon: ImageVector) {
    COMBAT("Combat", Icons.Default.FlashOn),
    SKILLS("Skills", Icons.Default.BarChart),
    QUESTS("Quests", Icons.Default.Explore),
    INVENTORY("Inventory", Icons.Default.Backpack),
    EQUIPMENT("Equipment", Icons.Default.Shield),
    PRAYER("Prayer", Icons.Default.AutoAwesome),
    MAGIC("Magic", Icons.Default.AutoFixHigh),
    SETTINGS("Settings", Icons.Default.Settings)
}

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val player by viewModel.currentPlayer.collectAsState()
    val otherPlayers by viewModel.otherPlayers.collectAsState()
    val activeEntities by viewModel.activeEntities.collectAsState()
    val houseState by viewModel.houseState.collectAsState()
    val gameMode by viewModel.gameMode.collectAsState()
    val hoverContextText by viewModel.hoverContextText.collectAsState()
    val xpDrops by viewModel.xpDrops.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()

    val activeDialogue by viewModel.activeDialogue.collectAsState()
    val showBankModal by viewModel.showBankModal.collectAsState()
    val showShopModal by viewModel.showShopModal.collectAsState()
    val showGeModal by viewModel.showGeModal.collectAsState()
    val activeTrade by viewModel.activeTrade.collectAsState()
    val showQuestCompleteBanner by viewModel.showQuestCompleteBanner.collectAsState()
    val buildHotspotPrompt by viewModel.buildHotspotPrompt.collectAsState()
    val showPortalChamberModal by viewModel.showPortalChamberModal.collectAsState()
    val showWildernessWarning by viewModel.showWildernessWarning.collectAsState()
    val remoteActionPrompt by viewModel.remoteActionPrompt.collectAsState()
    val connectionLost by viewModel.connectionLost.collectAsState()

    val renderer = remember { RS3Renderer() }
    var cameraYaw by remember { mutableFloatStateOf(0f) }
    var selectedStoneTab by remember { mutableStateOf(StonePanelTab.INVENTORY) }
    var panelExpanded by remember { mutableStateOf(true) }

    val isDark = gameMode == GameMode.MATURE_18_PLUS
    val wildLevel = viewModel.getWildernessLevel()

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-Screen OpenGL ES 2.0 3D Viewport
        WorldMapTab(
            viewModel = viewModel,
            renderer = renderer,
            onCameraYawChanged = { cameraYaw = it },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Authentic Eldergen Safe-Area HUD Overlay
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(8.dp)
        ) {
            val isCompactWidth = maxWidth < 600.dp

            // Top-Left: Context Hover Text + Realm / Wilderness Status
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = Color(0xB818130E),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.border(1.dp, Color(0xFF6D5344), RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = hoverContextText,
                        color = if (hoverContextText.startsWith("Attack")) Color(0xFFFF8A80)
                        else if (hoverContextText == "Walk here") Color.White
                        else Color(0xFF80DEEA),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                if (wildLevel > 0) {
                    Surface(
                        color = Color(0xD96A1212),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.border(1.dp, Color(0xFFFF5252), RoundedCornerShape(6.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = "Wilderness", tint = Color.Red, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Wilderness Lv $wildLevel",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else if (houseState.inHouse) {
                    Surface(
                        color = Color(0xCC241C16),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.border(1.dp, Color(0xFFFFD54F), RoundedCornerShape(6.dp))
                    ) {
                        Text(
                            text = if (houseState.buildingMode) "POH (Building Mode)" else "Player-Owned House",
                            color = Color(0xFFFFD54F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (isDark) {
                    Surface(
                        color = Color(0xB83A1212),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "18+ Dark Realm",
                            color = Color(0xFFFF8A80),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                if (connectionLost) {
                    Surface(
                        color = Color(0xD95D2906),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.border(1.dp, Color(0xFFFFB74D), RoundedCornerShape(6.dp))
                    ) {
                        Text(
                            text = "Offline — Character Saved",
                            color = Color(0xFFFFE0B2),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Top-Right: Circular Minimap + Curved Orbs + Floating XP Drops
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MinimapAndOrbs(
                    player = player,
                    otherPlayers = otherPlayers,
                    entities = activeEntities,
                    inHouse = houseState.inHouse,
                    cameraYaw = cameraYaw,
                    onCompassClick = { renderer.resetCamera() }
                )

                // Floating XP Drop Popups near Minimap
                xpDrops.takeLast(3).reversed().forEach { drop ->
                    Surface(
                        color = Color(0xD61B1611),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.dp, Color(0xFFFFD54F), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = "+${drop.amount} ${drop.skill.displayName} XP",
                            color = Color(0xFFFFEB3B),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Bottom-Left: Compact Combat Action Bar + Collapsible Eldergen Chatbox
            val chatWidthModifier = if (isCompactWidth) {
                Modifier.fillMaxWidth(0.50f)
            } else {
                Modifier.widthIn(max = 330.dp)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .then(chatWidthModifier),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CombatActionBar(viewModel = viewModel)
                ChatboxOverlay(
                    messages = chatMessages,
                    onSendMessage = { text, channel -> viewModel.sendChatMessage(text, channel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Bottom-Right: Toggleable Classic Stone-Framed Tabbed Panel
            val panelWidth = if (isCompactWidth) (maxWidth * 0.46f).coerceIn(168.dp, 210.dp) else 238.dp
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .width(panelWidth),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (panelExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .background(Color(0xEB221C16), RoundedCornerShape(8.dp))
                            .border(2.dp, Color(0xFF6D5344), RoundedCornerShape(8.dp))
                    ) {
                        // Compact Stone Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF31271E), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedStoneTab.title,
                                color = Color(0xFFFFD54F),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${player.gold} GP",
                                color = Color.Yellow,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (selectedStoneTab) {
                                StonePanelTab.COMBAT -> CombatStylesTab(viewModel)
                                StonePanelTab.SKILLS -> SkillsTab(viewModel)
                                StonePanelTab.QUESTS -> QuestsTab(viewModel)
                                StonePanelTab.INVENTORY -> InventoryTab(viewModel)
                                StonePanelTab.EQUIPMENT -> EquipmentTab(viewModel)
                                StonePanelTab.PRAYER -> PrayerTab(viewModel)
                                StonePanelTab.MAGIC -> MagicTab(viewModel)
                                StonePanelTab.SETTINGS -> SettingsTab(viewModel)
                            }
                        }
                    }
                }

                // Classic 2x4 Stone Tab Icon Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xE61D1712), RoundedCornerShape(8.dp))
                        .border(1.5.dp, Color(0xFF6D5344), RoundedCornerShape(8.dp))
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StonePanelTab.entries.chunked(4).forEach { rowTabs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowTabs.forEach { tab ->
                                val isSel = panelExpanded && selectedStoneTab == tab
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (isSel) Color(0xFF6D3C1D) else Color(0xFF2B231B))
                                        .border(
                                            1.dp,
                                            if (isSel) Color(0xFFFFD54F) else Color(0xFF4E3E31),
                                            RoundedCornerShape(5.dp)
                                        )
                                        .clickable {
                                            if (selectedStoneTab == tab) {
                                                panelExpanded = !panelExpanded
                                            } else {
                                                selectedStoneTab = tab
                                                panelExpanded = true
                                            }
                                        }
                                        .testTag("stone_tab_${tab.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.title,
                                        tint = if (isSel) Color(0xFFFFD54F) else Color(0xFFD7CCC8),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. NPC Dialogue Overlay (Bottom Center)
            activeDialogue?.let { dlg ->
                DialogueBox(
                    dialogue = dlg,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 520.dp)
                        .padding(bottom = 12.dp)
                )
            }
        }

        // 4. Interactive Game Modals
        if (showBankModal) BankModal(viewModel)
        if (showShopModal) ShopModal(viewModel)
        if (showGeModal) GrandExchangeModal(viewModel)
        if (activeTrade != null) TradeModal(viewModel)
        if (showQuestCompleteBanner) {
            QuestCompleteBanner(onDismiss = { viewModel.dismissQuestBanner() })
        }
        buildHotspotPrompt?.let { hotspot ->
            HouseBuildModal(hotspot = hotspot, viewModel = viewModel)
        }
        if (showPortalChamberModal) PortalChamberModal(viewModel)
        if (showWildernessWarning) {
            WildernessWarningDialog(onDismiss = { viewModel.closeModals() })
        }
        remoteActionPrompt?.let { remote ->
            AlertDialog(
                onDismissRequest = { viewModel.closeModals() },
                containerColor = Color(0xFF28211A),
                title = {
                    Text(
                        text = "${remote.name} (Combat Lv ${remote.combatLevel})",
                        color = Color(0xFFFFD54F),
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = "Choose an interaction with this adventurer:",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    Button(onClick = { viewModel.interactWithRemotePlayer(remote, attack = false) }) {
                        Text("Trade")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (wildLevel > 0) {
                            Button(
                                onClick = { viewModel.interactWithRemotePlayer(remote, attack = true) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                            ) {
                                Text("Attack")
                            }
                        }
                        TextButton(onClick = { viewModel.closeModals() }) {
                            Text("Cancel", color = Color.LightGray)
                        }
                    }
                }
            )
        }
    }
}
