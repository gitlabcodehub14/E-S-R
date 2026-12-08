package com.example.client

import com.example.client.renderer.RenderFrameContext
import com.example.client.renderer.RenderManager
import com.example.client.renderer.Renderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RenderManagerUnitTest {

    private class FakeAssetRenderer : Renderer {
        var createdCount = 0
        var viewportChanges = 0
        var drawCount = 0
        var lostCount = 0
        var releasedCount = 0
        var lastWidth = 0
        var lastHeight = 0

        override fun onContextCreated() {
            createdCount++
        }

        override fun onViewportChanged(width: Int, height: Int) {
            viewportChanges++
            lastWidth = width
            lastHeight = height
        }

        override fun onDrawFrame(frameContext: RenderFrameContext) {
            drawCount++
        }

        override fun onContextLost() {
            lostCount++
        }

        override fun release() {
            releasedCount++
        }
    }

    @Test
    fun renderManager_managesFullOpenGlContextLifecycleAndRecovery() {
        val manager = RenderManager(glOperationsEnabled = false)
        val asset = FakeAssetRenderer()
        manager.registerRenderer("custom_props", asset)

        assertEquals(RenderManager.ContextState.UNINITIALIZED, manager.contextState)

        manager.handleContextCreated()
        assertEquals(RenderManager.ContextState.CREATED, manager.contextState)
        assertEquals(1, asset.createdCount)

        manager.handleViewportChanged(1080, 1920)
        assertEquals(RenderManager.ContextState.READY, manager.contextState)
        assertEquals(1080, asset.lastWidth)
        assertEquals(1920, asset.lastHeight)

        val frame = RenderFrameContext(
            elapsedTimeSec = 1.0f,
            deltaTimeSec = 0.016f,
            viewportWidth = 1080,
            viewportHeight = 1920,
            viewProjectionMatrix = FloatArray(16),
            isDarkMode = false
        )
        manager.drawRegisteredAssets(frame)
        assertEquals(1, asset.drawCount)

        // Pause prevents drawing while paused, Resume re-enables drawing
        manager.onPause()
        assertEquals(RenderManager.ContextState.PAUSED, manager.contextState)
        manager.drawRegisteredAssets(frame)
        assertEquals(1, asset.drawCount)

        manager.onResume()
        assertEquals(RenderManager.ContextState.READY, manager.contextState)
        manager.drawRegisteredAssets(frame)
        assertEquals(2, asset.drawCount)

        // Context loss + recreation re-initializes asset renderer cleanly
        manager.onContextLost()
        assertEquals(RenderManager.ContextState.LOST, manager.contextState)
        assertEquals(1, asset.lostCount)

        manager.handleContextCreated()
        manager.handleViewportChanged(1080, 1920)
        assertEquals(2, asset.createdCount)
        assertEquals(2, manager.contextGeneration)

        manager.release()
        assertEquals(RenderManager.ContextState.RELEASED, manager.contextState)
        assertEquals(1, asset.releasedCount)
        assertTrue(manager.getRegisteredIds().isEmpty())
    }
}
