package com.example.client

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.BuildConfig
import com.example.R
import com.example.client.cache.AssetCacheManager
import com.example.client.plugins.PluginRegistry
import com.example.server.model.HudLayoutMode
import com.example.server.model.RenderVisualStyle
import com.example.server.model.WorldEntityType
import com.example.server.network.ClientPacket
import com.example.server.network.PacketProtocolBridge
import com.example.server.world.BestiaryCatalog
import com.example.shared.CacheArchive
import com.example.shared.Protocol
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModernSystemsTest {

    @Test
    fun assetCacheManager_buildsAndVerifiesBinaryArchive() {
        val summary = AssetCacheManager.ensureInitialized()
        assertEquals(BuildConfig.ELDERGEN_CACHE_REVISION, summary.revision)
        assertTrue(summary.crcVerified)
        assertTrue(summary.entryCount >= 25)
        assertTrue(summary.compressedBytes > 0L)
        assertTrue(summary.groupCounts.containsKey(CacheArchive.ArchiveGroup.CREATURES))
        assertTrue(summary.groupCounts.containsKey(CacheArchive.ArchiveGroup.SHADERS))
        assertTrue(summary.groupCounts.containsKey(CacheArchive.ArchiveGroup.INTERFACES))
    }

    @Test
    fun bestiaryAndRealmsCatalog_coverAllCustomCreatures() {
        assertTrue(BestiaryCatalog.CREATURES.size >= 8)
        assertTrue(BestiaryCatalog.REALM_WORLDS.size >= 4)
        assertTrue(BestiaryCatalog.isCombatCreature(WorldEntityType.CRIMSON_DRAKE))
        assertTrue(BestiaryCatalog.isCombatCreature(WorldEntityType.SHADOW_WYVERN))
        assertFalse(BestiaryCatalog.isCombatCreature(WorldEntityType.BANK_BOOTH))
        BestiaryCatalog.CREATURES.forEach { entry ->
            assertTrue(entry.name.isNotBlank())
            assertTrue(entry.maxHp > 0)
            assertFalse(entry.name.contains("RuneScape", ignoreCase = true))
        }
    }

    @Test
    fun pluginRegistry_updatesTogglesLayoutsAndShaders() {
        val prevOpacity = PluginRegistry.hudOpacity.value
        val prevMode = PluginRegistry.hudLayoutMode.value
        val prevStyle = PluginRegistry.visualStyle.value

        try {
            PluginRegistry.togglePlugin("loot_beams", false)
            assertFalse(PluginRegistry.isEnabled("loot_beams"))
            PluginRegistry.togglePlugin("loot_beams", true)
            assertTrue(PluginRegistry.isEnabled("loot_beams"))

            PluginRegistry.setHudLayoutMode(HudLayoutMode.MINIMAL_FOCUS)
            assertEquals(HudLayoutMode.MINIMAL_FOCUS, PluginRegistry.hudLayoutMode.value)

            PluginRegistry.setVisualStyle(RenderVisualStyle.ARCANE_TWILIGHT)
            assertEquals(RenderVisualStyle.ARCANE_TWILIGHT, PluginRegistry.visualStyle.value)

            PluginRegistry.setHudOpacity(0.72f)
            assertEquals(0.72f, PluginRegistry.hudOpacity.value, 0.001f)
        } finally {
            PluginRegistry.setHudOpacity(prevOpacity)
            PluginRegistry.setHudLayoutMode(prevMode)
            PluginRegistry.setVisualStyle(prevStyle)
        }
    }

    @Test
    fun packetProtocolBridge_mapsModernPacketsToSharedProtocol() {
        assertEquals(Protocol.PROTOCOL_VERSION, BuildConfig.ELDERGEN_PROTOCOL_VERSION)

        val pluginPacket = PacketProtocolBridge.toSharedPacket(
            ClientPacket.SyncPluginPacket("gpu_hd_lighting", true)
        )
        assertTrue(pluginPacket is Protocol.PluginSyncPacket)

        val layoutPacket = PacketProtocolBridge.toSharedPacket(
            ClientPacket.SwitchHudLayoutPacket(HudLayoutMode.MODERN_RIBBON)
        )
        assertTrue(layoutPacket is Protocol.UiFrameCommandPacket)

        val worldPacket = PacketProtocolBridge.toSharedPacket(
            ClientPacket.SwitchRealmWorldPacket(4)
        )
        assertTrue(worldPacket is Protocol.ClanEventPacket)
    }

    @Test
    fun resourcesAndBuildConfig_preserveCustomEldergenIdentity() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Eldergen-Shattered-Realms", context.getString(R.string.app_name))
        assertEquals("Bestiary", context.getString(R.string.hud_ribbon_bestiary))
        assertEquals("Plugins", context.getString(R.string.hud_ribbon_plugins))
        assertTrue(context.resources.getDimension(R.dimen.hud_action_touch_target) > 0f)
        assertEquals("ELDERGEN_GLES2_HD_2020", BuildConfig.ELDERGEN_ENGINE_PROFILE)
    }
}
