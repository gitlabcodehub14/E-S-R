package com.example.client.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.client.cache.CacheSnapshotSummary
import com.example.client.ui.viewmodel.ActiveSystemModal
import com.example.server.model.*
import com.example.server.world.BestiaryCatalog
import kotlin.math.roundToInt

private data class RibbonButtonSpec(
    val modal: ActiveSystemModal,
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

private val RIBBON_BUTTONS = listOf(
    RibbonButtonSpec(ActiveSystemModal.HERO_PROFILE, "Hero", Icons.Default.Person, Color(0xFF64B5F6)),
    RibbonButtonSpec(ActiveSystemModal.BESTIARY, "Bestiary", Icons.Default.Pets, Color(0xFFFF8A65)),
    RibbonButtonSpec(ActiveSystemModal.SLAYER_ACHIEVEMENTS, "Slayer", Icons.Default.MilitaryTech, Color(0xFFFFD54F)),
    RibbonButtonSpec(ActiveSystemModal.LOOT_XP_TRACKER, "XP/Loot", Icons.Default.Analytics, Color(0xFF69F0AE)),
    RibbonButtonSpec(ActiveSystemModal.WORLD_MAP, "Map", Icons.Default.Map, Color(0xFF81C784)),
    RibbonButtonSpec(ActiveSystemModal.CLAN_SOCIAL, "Clan", Icons.Default.Groups, Color(0xFF4DD0E1)),
    RibbonButtonSpec(ActiveSystemModal.PLUGIN_HUB, "Plugins", Icons.Default.Extension, Color(0xFFBA68C8)),
    RibbonButtonSpec(ActiveSystemModal.CACHE_INSPECTOR, "Engine", Icons.Default.Memory, Color(0xFFFFB74D))
)

/**
 * 2020+ Modular Floating Ribbon Bar with sleek obsidian glass styling.
 */
@Composable
fun ModernRibbonBar(
    activeModal: ActiveSystemModal,
    hudOpacity: Float,
    onSelectModal: (ActiveSystemModal) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = Brush.verticalGradient(
        listOf(
            Color(0xFF1A222E).copy(alpha = hudOpacity),
            Color(0xFF0E131B).copy(alpha = hudOpacity)
        )
    )
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .background(bgBrush, RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFF3A4D63), RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RIBBON_BUTTONS.forEach { spec ->
            val selected = activeModal == spec.modal
            Row(
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) Color(0xFF28374A) else Color(0x55121822))
                    .border(
                        width = 1.dp,
                        color = if (selected) spec.accent else Color(0xFF2A3646),
                        shape = RoundedCornerShape(7.dp)
                    )
                    .clickable {
                        onSelectModal(if (selected) ActiveSystemModal.NONE else spec.modal)
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("ribbon_${spec.modal.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.label,
                    tint = if (selected) spec.accent else Color(0xFFCFD8DC),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = spec.label,
                    color = if (selected) Color.White else Color(0xFFB0BEC5),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * 2020+ Target Frame displaying live enemy HP, combat level, weakness, and Bestiary link.
 */
@Composable
fun TargetInfoFrame(
    target: WorldEntity,
    hudOpacity: Float,
    onInspectBestiary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bestiary = BestiaryCatalog.findByType(target.type)
    val hpRatio = if (target.maxHp > 0) (target.hp.toFloat() / target.maxHp).coerceIn(0f, 1f) else 0f
    Column(
        modifier = modifier
            .widthIn(min = 165.dp, max = 215.dp)
            .background(Color(0xFF111822).copy(alpha = hudOpacity), RoundedCornerShape(8.dp))
            .border(1.2.dp, Color(0xFFC62828), RoundedCornerShape(8.dp))
            .clickable { onInspectBestiary() }
            .padding(horizontal = 9.dp, vertical = 6.dp)
            .testTag("target_info_frame"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = target.name,
                color = Color(0xFFFFD54F),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = "Lv ${target.level}",
                color = Color(0xFFFF8A80),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { hpRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = Color(0xFF4CAF50),
            trackColor = Color(0xFF5D1212)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${target.hp}/${target.maxHp} HP",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            if (bestiary != null) {
                Text(
                    text = bestiary.weakness,
                    color = Color(0xFF80DEEA),
                    fontSize = 9.sp
                )
            }
        }
    }
}

/**
 * 2020+ Live Buff Bar showing active Prayers, Slayer contract counter, and Low HP alerts.
 */
@Composable
fun BuffTrackerStrip(
    player: Player,
    activePrayers: Set<PrayerType>,
    slayerTask: SlayerTaskState,
    lowHpWarning: Boolean,
    onOpenSlayer: () -> Unit,
    onQuickProtect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (lowHpWarning) {
            BuffPill(
                label = "LOW HP!",
                color = Color(0xFFD50000),
                icon = Icons.Default.Favorite,
                onClick = {}
            )
        }
        activePrayers.forEach { prayer ->
            BuffPill(
                label = prayer.displayName.split(" ").first(),
                color = Color(0xFF00838F),
                icon = Icons.Default.AutoAwesome,
                onClick = onQuickProtect
            )
        }
        if (slayerTask.remaining > 0) {
            BuffPill(
                label = "${slayerTask.monsterName}: ${slayerTask.remaining}",
                color = Color(0xFF4E342E),
                icon = Icons.Default.Pets,
                onClick = onOpenSlayer
            )
        } else {
            BuffPill(
                label = "Slayer Ready",
                color = Color(0xFF2E7D32),
                icon = Icons.Default.EmojiEvents,
                onClick = onOpenSlayer
            )
        }
        Surface(
            color = Color(0xCC141B24),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .border(1.dp, Color(0xFF3E4C5E), RoundedCornerShape(12.dp))
                .clickable { onQuickProtect() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (player.activePrayer.isNotBlank()) Color(0xFF40C4FF) else Color.Gray)
                )
                Text(
                    text = "Quick-Pray",
                    color = Color(0xFFCFD8DC),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun BuffPill(
    label: String,
    color: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        color = color.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .border(1.dp, Color(0x88FFFFFF), RoundedCornerShape(12.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
            Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Live 2020+ Client Telemetry Pill (FPS, 600ms Tick Counter, Binary Cache Stats & World Number).
 */
@Composable
fun TelemetryStatsPill(
    fps: Float,
    serverTicks: Long,
    worldNumber: Int,
    cacheSummary: CacheSnapshotSummary,
    visualStyle: RenderVisualStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xBF0E141D),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
            .border(1.dp, Color(0xFF35475C), RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .testTag("telemetry_stats_pill")
    ) {
        Text(
            text = "W$worldNumber • ${fps.roundToInt()} FPS • T${serverTicks} • ${cacheSummary.entryCount} Cache • ${visualStyle.title.split(" ").first()}",
            color = Color(0xFF80DEEA),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
