package com.example.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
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
    val adrenaline by viewModel.adrenalinePercent.collectAsState()
    val hudOpacity by viewModel.hudOpacity.collectAsState()

    Column(
        modifier = modifier
            .background(Color(0xFF141A23).copy(alpha = hudOpacity), RoundedCornerShape(8.dp))
            .border(1.2.dp, Color(0xFF42546A), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 2020+ Adrenaline / Momentum Gauge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "ADR $adrenaline%",
                color = Color(0xFFFFD54F),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold
            )
            LinearProgressIndicator(
                progress = { (adrenaline / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (adrenaline >= 80) Color(0xFFFFAB00) else Color(0xFF29B6F6),
                trackColor = Color(0xFF222B36)
            )
        }

        Row(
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
                        .background(if (onCd) Color(0xFF331515) else Color(0xFF202A38))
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
}
