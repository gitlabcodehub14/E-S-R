package com.example.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.client.ui.viewmodel.GameViewModel
import java.util.Locale

@Composable
fun CombatActionBar(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val abilities by viewModel.abilities.collectAsState()

    Row(
        modifier = modifier
            .background(Color(0xC91A1510), RoundedCornerShape(8.dp))
            .border(1.5.dp, Color(0xFF6D5344), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        abilities.forEach { ability ->
            val onCd = ability.remainingCooldown > 0f
            val prog = if (ability.cooldownSeconds > 0) ability.remainingCooldown / ability.cooldownSeconds else 0f

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (onCd) Color(0xFF331515) else Color(0xFF2B231B))
                    .border(1.dp, if (onCd) Color(0xFFD32F2F) else Color(0xFFFFD54F), RoundedCornerShape(6.dp))
                    .clickable(enabled = !onCd) { viewModel.activateAbility(ability.id) },
                contentAlignment = Alignment.Center
            ) {
                if (onCd) {
                    CircularProgressIndicator(
                        progress = { prog },
                        modifier = Modifier.size(32.dp),
                        color = Color(0xFFFF5252),
                        strokeWidth = 3.dp,
                        trackColor = Color.DarkGray
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", ability.remainingCooldown),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = ability.name.take(4).uppercase(),
                            color = Color(0xFFFFD54F),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${ability.damage}h",
                            color = Color(0xFF69F0AE),
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }
    }
}
