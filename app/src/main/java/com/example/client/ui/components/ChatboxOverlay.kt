package com.example.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.server.model.ChatChannel
import com.example.server.model.ChatMessage

@Composable
fun ChatboxOverlay(
    messages: List<ChatMessage>,
    onSendMessage: (String, ChatChannel) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }
    var selectedChannel by remember { mutableStateOf(ChatChannel.ALL) }
    var chatInput by remember { mutableStateOf("") }
    var lastSendAt by remember { mutableLongStateOf(0L) }

    val filtered = remember(messages, selectedChannel) {
        if (selectedChannel == ChatChannel.ALL) messages
        else messages.filter { it.channel == selectedChannel }
    }

    val sendChat = {
        val now = System.currentTimeMillis()
        if (chatInput.isNotBlank() && now - lastSendAt >= 250L) {
            lastSendAt = now
            val targetCh = if (selectedChannel == ChatChannel.ALL || selectedChannel == ChatChannel.GAME) ChatChannel.PUBLIC else selectedChannel
            onSendMessage(chatInput, targetCh)
            chatInput = ""
        }
    }

    Column(
        modifier = modifier
            .background(Color(0xBD1D1813), RoundedCornerShape(8.dp))
            .border(1.5.dp, Color(0xFF6D5344), RoundedCornerShape(8.dp))
    ) {
        // Filter Tabs Header + Collapse Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xCC2B231B))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ChatChannel.entries.forEach { ch ->
                    val isSel = selectedChannel == ch
                    Text(
                        text = ch.label,
                        color = if (isSel) Color(0xFFFFD54F) else Color(0xFFD7CCC8),
                        fontSize = 10.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .clickable { selectedChannel = ch }
                            .background(
                                if (isSel) Color(0xFF4A3B2D) else Color.Transparent,
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
            IconButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.size(22.dp)
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                    contentDescription = "Toggle chatbox",
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (expanded) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                reverseLayout = true
            ) {
                items(filtered.reversed()) { msg ->
                    val nameColor = when (msg.channel) {
                        ChatChannel.GAME -> Color(0xFF69F0AE)
                        ChatChannel.PUBLIC -> Color(0xFF81D4FA)
                        ChatChannel.CLAN -> Color(0xFFCE93D8)
                        else -> Color(0xFFFFD54F)
                    }
                    Row(modifier = Modifier.padding(vertical = 1.dp)) {
                        Text(
                            text = "${msg.senderName}: ",
                            color = nameColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = msg.message,
                            color = if (msg.message.contains("Congratulations") || msg.message.contains("GLOBAL")) Color(0xFFFFD54F) else Color.White,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Standard OutlinedTextField chat input bar with 60ms duplicate-char guard
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC120E0B))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EldergenOutlinedTextField(
                    value = chatInput,
                    onValueChange = { chatInput = it },
                    placeholder = "Tap to chat...",
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Send,
                    fontSizeSp = 12,
                    containerColor = Color(0xFF1A140F),
                    onSubmit = { sendChat() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field")
                )
                IconButton(
                    onClick = { sendChat() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Chat",
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
