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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WindPower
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
import com.example.server.model.SpellType

@Composable
fun MagicTab(viewModel: GameViewModel) {
    val highAlchPending by viewModel.highAlchPending.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp)
    ) {
        Text(
            text = "Standard Spellbook",
            color = Color(0xFFFFD54F),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(SpellType.entries) { spell ->
                val isAlchActive = spell == SpellType.HIGH_ALCHEMY && highAlchPending
                val (icon, tint) = when (spell) {
                    SpellType.WIND_STRIKE -> Icons.Default.WindPower to Color(0xFF81D4FA)
                    SpellType.FIRE_STRIKE -> Icons.Default.LocalFireDepartment to Color(0xFFFF7043)
                    SpellType.HOME_TELEPORT -> Icons.Default.Home to Color(0xFF80DEEA)
                    SpellType.HIGH_ALCHEMY -> Icons.Default.AutoFixHigh to Color(0xFFFFD54F)
                }
                Column(
                    modifier = Modifier
                        .background(
                            if (isAlchActive) Color(0xFF5D4612) else Color(0xFF28211A),
                            RoundedCornerShape(6.dp)
                        )
                        .border(
                            1.5.dp,
                            if (isAlchActive) Color(0xFFFFD54F) else Color(0xFF4A3C30),
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { viewModel.castSpell(spell) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = spell.displayName, tint = tint, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(spell.displayName, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(spell.runeCostDesc, color = Color(0xFFBDBDBD), fontSize = 8.sp)
                }
            }
        }
    }
}
