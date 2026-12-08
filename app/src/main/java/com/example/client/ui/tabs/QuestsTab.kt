package com.example.client.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.QuestState

@Composable
fun QuestsTab(viewModel: GameViewModel) {
    val quest by viewModel.quest.collectAsState()
    var showJournal by remember { mutableStateOf(false) }

    val statusColor = when (quest.state) {
        QuestState.NOT_STARTED -> Color(0xFFFF5252)
        QuestState.IN_PROGRESS -> Color(0xFFFFEB3B)
        QuestState.COMPLETED -> Color(0xFF69F0AE)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Quest Points: ${quest.questPoints}",
            color = Color(0xFFFFD54F),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF28211A), RoundedCornerShape(6.dp))
                .border(1.dp, Color(0xFF5D4838), RoundedCornerShape(6.dp))
                .clickable { showJournal = true }
                .padding(10.dp)
        ) {
            Text(
                text = quest.title,
                color = statusColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Tap to open Quest Journal",
                color = Color(0xFFD7CCC8),
                fontSize = 10.sp
            )
        }
    }

    if (showJournal) {
        AlertDialog(
            onDismissRequest = { showJournal = false },
            containerColor = Color(0xFFDCC7A1),
            title = {
                Text(
                    text = quest.title,
                    color = Color(0xFF3E2723),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = when (quest.state) {
                            QuestState.NOT_STARTED -> "Speak to Captain Rowan near the Castle Gatehouse to begin this quest."
                            QuestState.IN_PROGRESS -> "Captain Rowan needs supplies and help defending the Castle Gate:"
                            QuestState.COMPLETED -> "You defeated the Castle Gate Threat and earned Captain Rowan's gratitude!"
                        },
                        color = Color(0xFF4E342E),
                        fontSize = 13.sp
                    )
                    if (quest.state != QuestState.NOT_STARTED) {
                        Text("• Chop Logs: ${quest.logsGathered}/${quest.logsRequired}", color = Color(0xFF3E2723), fontWeight = FontWeight.Bold)
                        Text("• Mine Iron Ore: ${quest.oreMined}/${quest.oreRequired}", color = Color(0xFF3E2723), fontWeight = FontWeight.Bold)
                        Text("• Defeat Castle Guards: ${quest.guardsDefeated}/${quest.guardsRequired}", color = Color(0xFF3E2723), fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Reward: 500 Coins, +250 Attack XP, +250 Strength XP, 1 Quest Point",
                        color = Color(0xFF5D4037),
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showJournal = false }) {
                    Text("Close Journal")
                }
            }
        )
    }
}
