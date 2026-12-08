package com.example.client.plugins

import com.example.server.model.HudLayoutMode
import com.example.server.model.RenderVisualStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PluginCategory(val label: String) {
    RENDERING("Rendering"),
    COMBAT("Combat"),
    UTILITY("Utility"),
    INTERFACE("Interface")
}

data class ClientPluginDefinition(
    val id: String,
    val name: String,
    val category: PluginCategory,
    val description: String,
    val defaultEnabled: Boolean = true
)

/**
 * Modular 2020+ Client Plugin Hub & HUD Frame Controller for Eldergen-Shattered-Realms.
 */
object PluginRegistry {
    val ALL_PLUGINS = listOf(
        ClientPluginDefinition(
            id = "gpu_hd_lighting",
            name = "2020+ Specular HD Lighting",
            category = PluginCategory.RENDERING,
            description = "Adds dynamic sunlight rim lighting, water shimmer ripples, and distant sky fog.",
            defaultEnabled = true
        ),
        ClientPluginDefinition(
            id = "tile_markers",
            name = "Destination & True Tile Markers",
            category = PluginCategory.UTILITY,
            description = "Projects glowing ground destination rings and target collision indicators.",
            defaultEnabled = true
        ),
        ClientPluginDefinition(
            id = "entity_outlines",
            name = "Creature Target Rings & Nameplates",
            category = PluginCategory.COMBAT,
            description = "Displays overhead health bars, level badges, and combat target rings in 3D.",
            defaultEnabled = true
        ),
        ClientPluginDefinition(
            id = "loot_beams",
            name = "Rare Loot Beams & Drop Tags",
            category = PluginCategory.UTILITY,
            description = "Projects vertical golden light pillars above valuable drops and tracks GP totals.",
            defaultEnabled = true
        ),
        ClientPluginDefinition(
            id = "xp_tracker",
            name = "Live XP/hr & Session Analyzer",
            category = PluginCategory.UTILITY,
            description = "Calculates rolling XP per hour, actions remaining, and drops floating XP pills.",
            defaultEnabled = true
        ),
        ClientPluginDefinition(
            id = "low_hp_notifier",
            name = "Low HP & Prayer Pulse Alert",
            category = PluginCategory.COMBAT,
            description = "Flashes a subtle crimson warning vignette when Hitpoints drop below 30%.",
            defaultEnabled = true
        ),
        ClientPluginDefinition(
            id = "atmospheric_particles",
            name = "Ambient Fireflies & Dust Embers",
            category = PluginCategory.RENDERING,
            description = "Renders drifting meadow fireflies in town and ember sparks in the Wilderness.",
            defaultEnabled = true
        ),
        ClientPluginDefinition(
            id = "performance_hud",
            name = "FPS, Tick & Cache Telemetry Pill",
            category = PluginCategory.INTERFACE,
            description = "Shows live frame rate, 600ms server tick pulse, and verified binary cache stats.",
            defaultEnabled = true
        )
    )

    private val _enabledMap = MutableStateFlow(ALL_PLUGINS.associate { it.id to it.defaultEnabled })
    val enabledMap: StateFlow<Map<String, Boolean>> = _enabledMap.asStateFlow()

    private val _hudLayoutMode = MutableStateFlow(HudLayoutMode.MODERN_RIBBON)
    val hudLayoutMode: StateFlow<HudLayoutMode> = _hudLayoutMode.asStateFlow()

    private val _visualStyle = MutableStateFlow(RenderVisualStyle.VIBRANT_HD_2020)
    val visualStyle: StateFlow<RenderVisualStyle> = _visualStyle.asStateFlow()

    private val _hudOpacity = MutableStateFlow(0.88f)
    val hudOpacity: StateFlow<Float> = _hudOpacity.asStateFlow()

    private val _interfaceLocked = MutableStateFlow(true)
    val interfaceLocked: StateFlow<Boolean> = _interfaceLocked.asStateFlow()

    fun isEnabled(pluginId: String): Boolean = _enabledMap.value[pluginId] ?: false

    fun togglePlugin(pluginId: String, enabled: Boolean) {
        _enabledMap.value = _enabledMap.value.toMutableMap().apply { this[pluginId] = enabled }
    }

    fun setHudLayoutMode(mode: HudLayoutMode) {
        _hudLayoutMode.value = mode
    }

    fun setVisualStyle(style: RenderVisualStyle) {
        _visualStyle.value = style
    }

    fun setHudOpacity(alpha: Float) {
        _hudOpacity.value = alpha.coerceIn(0.45f, 0.98f)
    }

    fun setInterfaceLocked(locked: Boolean) {
        _interfaceLocked.value = locked
    }
}
