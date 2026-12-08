package com.example.client.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.client.ui.components.ItemVectorIcon
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.EquipmentSlot

@Composable
fun EquipmentTab(viewModel: GameViewModel) {
    val equipment by viewModel.equipment.collectAsState()
    val player by viewModel.currentPlayer.collectAsState()

    val slots = listOf(
        EquipmentSlot.HELMET to "Head",
        EquipmentSlot.CAPE to "Cape",
        EquipmentSlot.WEAPON to "Weapon",
        EquipmentSlot.BODY to "Body",
        EquipmentSlot.SHIELD to "Shield",
        EquipmentSlot.LEGS to "Legs"
    )

    val totalBonus = equipment.values.filterNotNull().sumOf { it.statBonus }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Worn Equipment (Tap to Unequip)",
            color = Color(0xFFFFD54F),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        slots.chunked(2).forEach { rowSlots ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowSlots.forEach { (slot, label) ->
                    val equipped = equipment[slot]
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color(0xFF28211A), RoundedCornerShape(5.dp))
                            .border(1.dp, Color(0xFF5D4838), RoundedCornerShape(5.dp))
                            .clickable(enabled = equipped != null) { viewModel.unequipSlot(slot) }
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (equipped != null) {
                            ItemVectorIcon(iconKey = equipped.iconKey, size = 20.dp)
                            Text(equipped.name, color = Color.White, fontSize = 9.sp, maxLines = 1)
                        } else {
                            Text(label, color = Color.Gray, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "Combat Lv: ${player.combatLevel} | Gear Bonus: +$totalBonus",
            color = Color(0xFF69F0AE),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
