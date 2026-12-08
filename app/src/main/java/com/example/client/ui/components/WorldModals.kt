package com.example.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.client.ui.viewmodel.GameViewModel
import com.example.server.model.DialogueState
import com.example.server.model.WorldEntityType
import kotlinx.coroutines.delay

@Composable
fun DialogueBox(dialogue: DialogueState, modifier: Modifier = Modifier) {
    var visibleChars by remember(dialogue.message) { mutableStateOf(0) }
    LaunchedEffect(dialogue.message) {
        visibleChars = 0
        for (i in 1..dialogue.message.length) {
            visibleChars = i
            delay(14L)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xF0DFC9A1), RoundedCornerShape(10.dp))
            .border(3.dp, Color(0xFF5D4037), RoundedCornerShape(10.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color(0xFF4E342E))
                .border(2.dp, Color(0xFFFFD54F), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Face, contentDescription = dialogue.npcName, tint = Color(0xFFFFD54F), modifier = Modifier.size(36.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dialogue.npcName,
                color = Color(0xFF8D1E1E),
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Serif,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dialogue.message.take(visibleChars),
                color = Color(0xFF2B1B12),
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            dialogue.options.forEach { (label, action) ->
                Text(
                    text = label,
                    color = Color(0xFF0D47A1),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { action() }
                        .padding(vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun QuestCompleteBanner(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFE3CEA6),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = Color(0xFFB7791F))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Quest Complete!", color = Color(0xFF3E2723), fontFamily = FontFamily.Serif, fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Congratulations! You have completed:", color = Color(0xFF4E342E), fontWeight = FontWeight.Bold)
                Text("The Castle Gate Threat", color = Color(0xFF8D1E1E), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(6.dp))
                Text("You are awarded:", color = Color(0xFF3E2723), fontWeight = FontWeight.Bold)
                Text("• 1 Quest Point", color = Color(0xFF3E2723))
                Text("• 500 Gold Coins", color = Color(0xFF3E2723))
                Text("• +250 Attack XP & +250 Strength XP", color = Color(0xFF3E2723))
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Awesome!")
            }
        }
    )
}

@Composable
fun HouseBuildModal(hotspot: WorldEntityType, viewModel: GameViewModel) {
    AlertDialog(
        onDismissRequest = { viewModel.closeModals() },
        containerColor = Color(0xFF28211A),
        title = { Text("Construction Workbench", color = Color(0xFFFFD54F), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (hotspot) {
                    WorldEntityType.POH_ALTAR_HOTSPOT -> {
                        Button(onClick = { viewModel.buildPohFurniture(hotspot, gilded = false) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Build Oak Altar (3 Logs, 100 GP)")
                        }
                        Button(onClick = { viewModel.buildPohFurniture(hotspot, gilded = true) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Build Gilded Altar (5 Logs, 350 GP)")
                        }
                    }
                    WorldEntityType.POH_LARDER_HOTSPOT -> {
                        Button(onClick = { viewModel.buildPohFurniture(hotspot) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Build Oak Larder (2 Logs, 80 GP)")
                        }
                    }
                    WorldEntityType.POH_PORTAL_HOTSPOT -> {
                        Button(onClick = { viewModel.buildPohFurniture(hotspot) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Build Portal Chamber (4 Logs, 200 GP)")
                        }
                    }
                    else -> {}
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.closeModals() }) { Text("Cancel", color = Color.LightGray) }
        }
    )
}

@Composable
fun PortalChamberModal(viewModel: GameViewModel) {
    AlertDialog(
        onDismissRequest = { viewModel.closeModals() },
        containerColor = Color(0xFF28211A),
        title = { Text("POH Portal Chamber", color = Color(0xFF80DEEA), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.teleportFromPortalChamber(toWildernessEdge = false) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Teleport to Castle Courtyard")
                }
                Button(onClick = { viewModel.teleportFromPortalChamber(toWildernessEdge = true) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Teleport to Wilderness Edge")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { viewModel.closeModals() }) { Text("Cancel", color = Color.LightGray) }
        }
    )
}

@Composable
fun WildernessWarningDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF2B1212),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Wilderness Warning!", color = Color(0xFFFF8A80), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Text(
                text = "You have crossed the Wilderness Ditch! Other players within your level range can attack you here. Magic Trees & Runite Rocks lie ahead.",
                color = Color.White,
                fontSize = 13.sp
            )
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))) {
                Text("Proceed Carefully")
            }
        }
    )
}
