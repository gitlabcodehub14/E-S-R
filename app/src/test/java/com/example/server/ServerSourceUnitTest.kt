package com.example.server

import com.example.client.engine.gl.RS3Renderer
import com.example.client.ui.components.worldToMinimapOffset
import com.example.server.combat.ServerCombatCalculator
import com.example.server.combat.ServerInventoryOps
import com.example.server.model.InventorySlot
import com.example.server.model.ItemCatalog
import com.example.server.model.PrayerType
import com.example.server.world.CollisionWorldMap
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class ServerSourceUnitTest {
    @Test
    fun collisionPathfinder_routesThroughGatehouseArchway() {
        val map = CollisionWorldMap()
        val path = map.findPath(startX = -5f, startZ = -5f, goalX = -5f, goalZ = -18f, inHouse = false)
        assertTrue(path.isNotEmpty())
        // Must cross z = -12 through the open gatehouse arch (-1..1) rather than clipping through wall at x = -5
        val gateCrossing = path.filter { kotlin.math.round(it.second).toInt() == -12 }
        assertTrue(gateCrossing.all { abs(it.first) <= 1.5f })
    }

    @Test
    fun minimapRotation_alignsWithCameraYaw() {
        val p0 = worldToMinimapOffset(0f, -5f, 0f, 0f, 100f, 100f, 2.6f, 0.0)
        assertEquals(100f, p0.x, 0.01f)
        assertEquals(100f - 13f, p0.y, 0.01f)

        // At 90 degrees camera yaw (camera on +X looking West toward -X), North (-Z) moves to minimap Right (+X)
        val p90 = worldToMinimapOffset(0f, -5f, 0f, 0f, 100f, 100f, 2.6f, Math.toRadians(90.0))
        assertEquals(100f + 13f, p90.x, 0.01f)
        assertEquals(100f, p90.y, 0.01f)
    }

    @Test
    fun rendererOrbitAndReset_updatesTargetSmoothly() {
        val renderer = RS3Renderer()
        renderer.orbitCamera(deltaYaw = 45f, deltaPitch = 10f, zoomFactor = 1.2f)
        assertEquals(45f, renderer.targetCameraAngle, 0.01f)
        assertEquals(52f, renderer.targetCameraPitch, 0.01f)
        assertTrue(renderer.targetCameraDistance < 16.97f)

        renderer.resetCamera()
        assertEquals(0f, renderer.targetCameraAngle, 0.01f)
        assertEquals(42f, renderer.targetCameraPitch, 0.01f)
        assertEquals(16.97f, renderer.targetCameraDistance, 0.01f)
    }

    @Test
    fun serverInventoryAndCombat_enforceCapacityAndMitigation() {
        val fullInv = List(28) { InventorySlot(it, ItemCatalog.LOGS, 1) }
        val (added, _) = ServerInventoryOps.addItem(fullInv, ItemCatalog.IRON_ORE, 1)
        assertFalse(added)

        val unmitigated = ServerCombatCalculator.rollEnemyCounterHit(isBoss = true, isCleaveSlam = true, activePrayers = emptySet())
        val mitigated = ServerCombatCalculator.rollEnemyCounterHit(isBoss = true, isCleaveSlam = true, activePrayers = setOf(PrayerType.PROTECT_FROM_MELEE))
        assertTrue(unmitigated >= 26)
        assertTrue(mitigated <= 17)
    }
}
