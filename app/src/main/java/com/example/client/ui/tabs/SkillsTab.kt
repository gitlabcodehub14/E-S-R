package com.example.client.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.SkillProgress
import com.example.server.model.SkillType
import com.example.server.model.XpCurve

@Composable
fun SkillsTab(viewModel: GameViewModel) {
    val skills by viewModel.skills.collectAsState()
    var inspectedSkill by remember { mutableStateOf<SkillProgress?>(null) }
    val now = System.currentTimeMillis()

    val orderedTypes = listOf(
        SkillType.ATTACK,
        SkillType.HITPOINTS,
        SkillType.MINING,
        SkillType.STRENGTH,
        SkillType.PRAYER,
        SkillType.WOODCUTTING,
        SkillType.DEFENCE,
        SkillType.MAGIC,
        SkillType.CONSTRUCTION
    )
    val totalLevel = skills.values.sumOf { it.baseLevel }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(orderedTypes) { type ->
                val sp = skills[type] ?: SkillProgress(type, 1, 1, 0L)
                val recentlyLeveled = (now - sp.lastLevelUpAt) < 2500L

                Row(
                    modifier = Modifier
                        .background(
                            if (recentlyLeveled) Color(0xFF7A6118) else Color(0xFF2B231B),
                            RoundedCornerShape(4.dp)
                        )
                        .border(
                            1.dp,
                            if (recentlyLeveled) Color(0xFFFFD54F) else Color(0xFF5D4838),
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { inspectedSkill = sp }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        imageVector = skillIcon(type),
                        contentDescription = type.displayName,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${sp.currentLevel}/${sp.baseLevel}",
                        color = Color(0xFFFFEB3B),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Total Level Banner + Selected Skill XP Tooltip
        inspectedSkill?.let { sp ->
            val nextXp = XpCurve.nextLevelXp(sp.baseLevel)
            val remXp = (nextXp - sp.xp).coerceAtLeast(0L)
            Surface(
                color = Color(0xFF1A140F),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clickable { inspectedSkill = null }
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    Text("${sp.type.displayName} (Lv ${sp.baseLevel})", color = Color(0xFFFFD54F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("XP: ${sp.xp} | Next: $nextXp | Rem: $remXp", color = Color.White, fontSize = 10.sp)
                }
            }
        } ?: run {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1F1914), RoundedCornerShape(4.dp))
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Total Level: $totalLevel",
                    color = Color(0xFFFFD54F),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun skillIcon(type: SkillType): ImageVector = when (type) {
    SkillType.ATTACK -> Icons.Default.FlashOn
    SkillType.STRENGTH -> Icons.Default.FitnessCenter
    SkillType.DEFENCE -> Icons.Default.Shield
    SkillType.HITPOINTS -> Icons.Default.Favorite
    SkillType.PRAYER -> Icons.Default.AutoAwesome
    SkillType.MAGIC -> Icons.Default.Star
    SkillType.WOODCUTTING -> Icons.Default.Park
    SkillType.MINING -> Icons.Default.Hardware
    SkillType.CONSTRUCTION -> Icons.Default.HomeRepairService
}
