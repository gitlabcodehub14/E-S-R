package com.example.client.cache

import com.example.shared.CacheArchive
import com.example.shared.CacheArchive.ArchiveGroup
import com.example.shared.CacheArchive.CacheEntry
import com.example.shared.CacheArchive.CacheManifest
import com.example.server.model.ItemCatalog
import com.example.server.world.BestiaryCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets

data class CacheSnapshotSummary(
    val revision: Int = 2026,
    val entryCount: Int = 0,
    val rawBytes: Long = 0L,
    val compressedBytes: Long = 0L,
    val crcVerified: Boolean = false,
    val groupCounts: Map<ArchiveGroup, Int> = emptyMap(),
    val entries: List<CacheEntry> = emptyList()
)

/**
 * Runtime binary Cache Archive manager powered by `:shared` [CacheArchive].
 * Packs, compresses, CRC32-verifies, and exposes indexed Eldergen models,
 * textures, shader profiles, creature definitions, UI layouts, and world sectors.
 */
object AssetCacheManager {
    private val _summary = MutableStateFlow(CacheSnapshotSummary())
    val summary: StateFlow<CacheSnapshotSummary> = _summary.asStateFlow()

    @Volatile
    private var initialized = false

    fun ensureInitialized(): CacheSnapshotSummary {
        if (initialized) return _summary.value
        val entries = mutableListOf<CacheEntry>()
        var nextId = 1

        // 0. Models group
        listOf(
            "cube_flat_v2", "cylinder_12seg", "cone_12seg", "sphere_lowpoly",
            "gable_prism_v1", "faceted_boulder_v2", "cross_grass_tuft",
            "dragon_wing_mesh", "gargoyle_horn_mesh", "shield_kite_mesh"
        ).forEach { meshKey ->
            entries += CacheEntry(
                ArchiveGroup.MODELS, nextId++, meshKey, 2026, true,
                "ELDERGEN_MESH::$meshKey::TRI_NORMALS_V2".toByteArray(StandardCharsets.UTF_8)
            )
        }

        // 1. Procedural Textures & Material LUT group
        listOf(
            "mat_olive_meadow", "mat_taupe_road", "mat_ashlar_stone",
            "mat_pond_water", "mat_oak_planks", "mat_shingle_roof",
            "mat_tudor_plaster", "mat_checkerboard_tile", "mat_horizon_mist"
        ).forEach { matKey ->
            entries += CacheEntry(
                ArchiveGroup.TEXTURES, nextId++, matKey, 2026, true,
                "ELDERGEN_TEX_LUT::$matKey".toByteArray(StandardCharsets.UTF_8)
            )
        }

        // 2. Items index
        ItemCatalog.ALL_ITEMS.forEach { item ->
            entries += CacheEntry(
                ArchiveGroup.ITEMS, nextId++, item.id, 2026, true,
                "${item.name}|${item.category}|${item.value}|${item.statBonus}".toByteArray(StandardCharsets.UTF_8)
            )
        }

        // 3. Creatures / Bestiary index
        BestiaryCatalog.CREATURES.forEach { c ->
            entries += CacheEntry(
                ArchiveGroup.CREATURES, nextId++, c.type.name.lowercase(), 2026, true,
                "${c.name}|lv=${c.combatLevel}|hp=${c.maxHp}|weak=${c.weakness}".toByteArray(StandardCharsets.UTF_8)
            )
        }

        // 4. Shaders & Render Styles
        listOf("shader_2020_vibrant_hd", "shader_classic_meadow", "shader_citadel_dusk", "shader_arcane_twilight")
            .forEach { sh ->
                entries += CacheEntry(
                    ArchiveGroup.SHADERS, nextId++, sh, 2026, false,
                    "GLES20_PROGRAM::$sh".toByteArray(StandardCharsets.UTF_8)
                )
            }

        // 5. Interfaces / HUD Frames
        listOf("hud_modern_ribbon", "hud_classic_stone", "hud_minimal_focus", "modal_bestiary", "modal_hero_profile", "modal_plugin_hub", "modal_world_map")
            .forEach { ui ->
                entries += CacheEntry(
                    ArchiveGroup.INTERFACES, nextId++, ui, 2026, true,
                    "ELDERGEN_UI_FRAME::$ui".toByteArray(StandardCharsets.UTF_8)
                )
            }

        val manifest = CacheManifest(2026, entries)
        val encoded = CacheArchive.encodeArchive(manifest)
        val verified = CacheArchive.decodeArchive(encoded)

        val snapshot = CacheSnapshotSummary(
            revision = verified.cacheRevision,
            entryCount = verified.entries.size,
            rawBytes = verified.totalRawBytes(),
            compressedBytes = encoded.size.toLong(),
            crcVerified = true,
            groupCounts = verified.entries.groupingBy { it.group }.eachCount(),
            entries = verified.entries
        )
        _summary.value = snapshot
        initialized = true
        return snapshot
    }
}
