package com.example.client.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ItemVectorIcon(iconKey: String, size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        when (iconKey) {
            "coins" -> {
                drawOval(Color(0xFFD4AF37), Offset(w * 0.15f, h * 0.45f), Size(w * 0.5f, h * 0.35f))
                drawOval(Color(0xFFFFD54F), Offset(w * 0.35f, h * 0.25f), Size(w * 0.5f, h * 0.35f))
                drawOval(Color(0xFFFFF176), Offset(w * 0.25f, h * 0.55f), Size(w * 0.5f, h * 0.32f))
            }
            "shark" -> {
                val body = Path().apply {
                    moveTo(w * 0.1f, h * 0.55f)
                    quadraticTo(w * 0.5f, h * 0.20f, w * 0.9f, h * 0.52f)
                    quadraticTo(w * 0.5f, h * 0.78f, w * 0.1f, h * 0.55f)
                    close()
                }
                drawPath(body, Color(0xFF78909C))
                val fin = Path().apply {
                    moveTo(w * 0.45f, h * 0.35f)
                    lineTo(w * 0.36f, h * 0.12f)
                    lineTo(w * 0.58f, h * 0.36f)
                    close()
                }
                drawPath(fin, Color(0xFF546E7A))
            }
            "scimitar_bronze", "scimitar_rune", "scimitar_dragon" -> {
                val bladeCol = when (iconKey) {
                    "scimitar_dragon" -> Color(0xFFD32F2F)
                    "scimitar_rune" -> Color(0xFF26C6DA)
                    else -> Color(0xFFCD7F32)
                }
                val blade = Path().apply {
                    moveTo(w * 0.28f, h * 0.72f)
                    quadraticTo(w * 0.72f, h * 0.55f, w * 0.85f, h * 0.14f)
                    quadraticTo(w * 0.58f, h * 0.42f, w * 0.22f, h * 0.64f)
                    close()
                }
                drawPath(blade, bladeCol)
                drawLine(Color(0xFFFFD54F), Offset(w * 0.16f, h * 0.60f), Offset(w * 0.38f, h * 0.80f), strokeWidth = 4f)
                drawLine(Color(0xFF5D4037), Offset(w * 0.26f, h * 0.70f), Offset(w * 0.12f, h * 0.86f), strokeWidth = 4f)
            }
            "platebody" -> {
                val torso = Path().apply {
                    moveTo(w * 0.22f, h * 0.18f)
                    lineTo(w * 0.78f, h * 0.18f)
                    lineTo(w * 0.88f, h * 0.42f)
                    lineTo(w * 0.72f, h * 0.84f)
                    lineTo(w * 0.28f, h * 0.84f)
                    lineTo(w * 0.12f, h * 0.42f)
                    close()
                }
                drawPath(torso, Color(0xFF90A4AE))
                drawPath(torso, Color(0xFF37474F), style = Stroke(width = 2f))
            }
            "logs", "magic_logs" -> {
                val bark = if (iconKey == "magic_logs") Color(0xFF5E35B1) else Color(0xFF6D4C41)
                val ring = if (iconKey == "magic_logs") Color(0xFF80DEEA) else Color(0xFFD7CCC8)
                drawRect(bark, Offset(w * 0.16f, h * 0.32f), Size(w * 0.68f, h * 0.36f))
                drawCircle(ring, w * 0.16f, Offset(w * 0.20f, h * 0.50f))
            }
            "iron_ore", "runite_ore" -> {
                val oreCol = if (iconKey == "runite_ore") Color(0xFF26C6DA) else Color(0xFFA15C38)
                drawCircle(Color(0xFF607D8B), w * 0.34f, Offset(w * 0.5f, h * 0.54f))
                drawCircle(oreCol, w * 0.11f, Offset(w * 0.38f, h * 0.42f))
                drawCircle(oreCol, w * 0.10f, Offset(w * 0.62f, h * 0.56f))
            }
            "rune_law", "rune_fire", "rune_air" -> {
                drawCircle(Color(0xFFB0BEC5), w * 0.38f, Offset(w * 0.5f, h * 0.5f))
                val symCol = when (iconKey) {
                    "rune_fire" -> Color(0xFFFF5722)
                    "rune_law" -> Color(0xFF2962FF)
                    else -> Color(0xFFECEFF1)
                }
                drawCircle(symCol, w * 0.16f, Offset(w * 0.5f, h * 0.5f))
            }
            "bones" -> {
                drawLine(Color(0xFFEFEBE9), Offset(w * 0.24f, h * 0.74f), Offset(w * 0.76f, h * 0.26f), strokeWidth = 6f)
                drawCircle(Color(0xFFEFEBE9), w * 0.10f, Offset(w * 0.22f, h * 0.72f))
                drawCircle(Color(0xFFEFEBE9), w * 0.10f, Offset(w * 0.28f, h * 0.78f))
                drawCircle(Color(0xFFEFEBE9), w * 0.10f, Offset(w * 0.72f, h * 0.22f))
                drawCircle(Color(0xFFEFEBE9), w * 0.10f, Offset(w * 0.78f, h * 0.28f))
            }
            "loot_key" -> {
                drawCircle(Color(0xFFFFD54F), w * 0.18f, Offset(w * 0.32f, h * 0.34f), style = Stroke(width = 4f))
                drawLine(Color(0xFFFFD54F), Offset(w * 0.44f, h * 0.46f), Offset(w * 0.80f, h * 0.82f), strokeWidth = 4f)
            }
            else -> {
                drawCircle(Color(0xFFBDBDBD), w * 0.32f, Offset(w * 0.5f, h * 0.5f))
            }
        }
    }
}
