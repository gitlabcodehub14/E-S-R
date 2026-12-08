package com.example.client.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.client.ui.viewmodel.ActiveSystemModal
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.GameMode
import com.example.server.model.HudLayoutMode
import com.example.server.model.RenderVisualStyle

@Composable
fun SettingsTab(viewModel: GameViewModel) {
    val gameMode by viewModel.gameMode.collectAsState()
    val musicEnabled by viewModel.musicEnabled.collectAsState()
    val sfxEnabled by viewModel.sfxEnabled.collectAsState()
    val houseState by viewModel.houseState.collectAsState()
    val hudLayout by viewModel.hudLayoutMode.collectAsState()
    val visualStyle by viewModel.visualStyle.collectAsState()
    val isDark = gameMode == GameMode.MATURE_18_PLUS

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("HUD Layout Preset", color = Color(0xFFFFD54F), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            HudLayoutMode.entries.forEach { mode ->
                val selected = hudLayout == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (selected) Color(0xFF28374A) else Color(0xFF211B15))
                        .border(1.dp, if (selected) Color(0xFF80DEEA) else Color(0xFF4E3E31), RoundedCornerShape(5.dp))
                        .clickable { viewModel.setHudLayoutMode(mode) }
                        .padding(horizontal = 4.dp, vertical = 5.dp)
                        .testTag("setting_hud_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label.split(" ").first(),
                        color = if (selected) Color(0xFF80DEEA) else Color(0xFFD7CCC8),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Text("3D Shader Preset", color = Color(0xFFFFD54F), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            RenderVisualStyle.entries.forEach { style ->
                val selected = visualStyle == style
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (selected) Color(0xFF3E2B57) else Color(0xFF211B15))
                        .border(1.dp, if (selected) Color(0xFFCE93D8) else Color(0xFF4E3E31), RoundedCornerShape(5.dp))
                        .clickable { viewModel.setVisualStyle(style) }
                        .padding(horizontal = 3.dp, vertical = 5.dp)
                        .testTag("setting_style_${style.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = style.title.split(" ").first(),
                        color = if (selected) Color(0xFFE1BEE7) else Color(0xFFD7CCC8),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { viewModel.openSystemModal(ActiveSystemModal.PLUGIN_HUB) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("settings_open_plugins_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A2B6D)),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                shape = RoundedCornerShape(6.dp)
            ) {
                Icon(Icons.Default.Extension, contentDescription = "Open Plugin Hub", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Plugins", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { viewModel.openSystemModal(ActiveSystemModal.CACHE_INSPECTOR) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("settings_open_cache_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F3B4D)),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                shape = RoundedCornerShape(6.dp)
            ) {
                Icon(Icons.Default.Memory, contentDescription = "Open Engine and Cache Inspector", modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Engine", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        SettingToggleRow(
            label = "18+ Dark Realm",
            checked = isDark,
            onCheckedChange = { checked ->
                viewModel.setGameMode(if (checked) GameMode.MATURE_18_PLUS else GameMode.PG_13_ADVENTURE)
            }
        )
        SettingToggleRow(
            label = "POH Building Mode",
            checked = houseState.buildingMode,
            onCheckedChange = { viewModel.toggleBuildingMode(it) }
        )
        SettingToggleRow(
            label = "Retro Music",
            checked = musicEnabled,
            onCheckedChange = { viewModel.toggleMusic(it) }
        )
        SettingToggleRow(
            label = "Sound Effects",
            checked = sfxEnabled,
            onCheckedChange = { viewModel.toggleSfx(it) }
        )
        Spacer(modifier = Modifier.height(2.dp))
        Button(
            onClick = { viewModel.logout() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("logout_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF8E2424),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = "Save and Logout",
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save & Logout", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF28211A), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFFFFD54F),
                checkedTrackColor = Color(0xFF6D4C41)
            )
        )
    }
}

