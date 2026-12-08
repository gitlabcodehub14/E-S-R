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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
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
import com.example.server.model.PrayerType

@Composable
fun PrayerTab(viewModel: GameViewModel) {
    val activePrayers by viewModel.activePrayers.collectAsState()
    val player by viewModel.currentPlayer.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp)
    ) {
        Text(
            text = "Prayer Points: ${player.prayer}/${player.maxPrayer}",
            color = Color(0xFF80DEEA),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(PrayerType.entries) { prayer ->
                val isActive = activePrayers.contains(prayer)
                val icon = when (prayer) {
                    PrayerType.PROTECT_FROM_MELEE -> Icons.Default.Security
                    PrayerType.THICK_SKIN -> Icons.Default.Shield
                    else -> Icons.Default.AutoAwesome
                }
                Column(
                    modifier = Modifier
                        .background(
                            if (isActive) Color(0xFF5D4612) else Color(0xFF28211A),
                            RoundedCornerShape(6.dp)
                        )
                        .border(
                            1.5.dp,
                            if (isActive) Color(0xFFFFD54F) else Color(0xFF4A3C30),
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { viewModel.togglePrayer(prayer) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = prayer.displayName,
                        tint = if (isActive) Color(0xFFFFD54F) else Color(0xFF80DEEA),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(prayer.displayName, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(prayer.description, color = Color(0xFFBDBDBD), fontSize = 8.sp)
                }
            }
        }
    }
}
