package com.example.client.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.CombatStyle

@Composable
fun CombatStylesTab(viewModel: GameViewModel) {
    val player by viewModel.currentPlayer.collectAsState()
    val currentStyle by viewModel.combatStyle.collectAsState()
    val wildLevel = viewModel.getWildernessLevel()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Combat Level or Wilderness Red Skull Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (wildLevel > 0) Color(0xFF5A1515) else Color(0xFF1F1914), RoundedCornerShape(6.dp))
                .border(1.dp, if (wildLevel > 0) Color(0xFFFF5252) else Color(0xFF5D4838), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (wildLevel > 0) "Wilderness Lv: $wildLevel" else "Combat Level: ${player.combatLevel}",
                color = if (wildLevel > 0) Color(0xFFFF8A80) else Color(0xFFFFD54F),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            if (wildLevel > 0) {
                Icon(Icons.Default.Warning, contentDescription = "Wilderness Skull", tint = Color.Red, modifier = Modifier.size(16.dp))
            }
        }

        CombatStyle.entries.forEach { style ->
            val selected = currentStyle == style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (selected) Color(0xFF5D2D1E) else Color(0xFF28211A), RoundedCornerShape(5.dp))
                    .border(1.dp, if (selected) Color(0xFFFFD54F) else Color(0xFF4A3C30), RoundedCornerShape(5.dp))
                    .clickable { viewModel.setCombatStyle(style) }
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(style.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(style.bonusLabel, color = Color(0xFF69F0AE), fontSize = 10.sp)
            }
        }
    }
}
