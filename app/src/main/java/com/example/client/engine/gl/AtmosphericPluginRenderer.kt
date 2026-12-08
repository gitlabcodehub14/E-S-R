package com.example.client.engine.gl

import com.example.client.renderer.RenderFrameContext
import com.example.client.renderer.Renderer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom [Renderer] plugin registered with [RenderManager] that renders drifting
 * meadow fireflies in Eldergen Village and ember sparks in the Dark Realm / Wilderness.
 */
internal class AtmosphericPluginRenderer(
    private val sphereMesh: MeshData,
    private val drawParticle: (MeshData, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit
) : Renderer {

    @Volatile
    var enabled: Boolean = true

    override fun onContextCreated() = Unit

    override fun onViewportChanged(width: Int, height: Int) = Unit

    override fun onDrawFrame(frameContext: RenderFrameContext) {
        if (!enabled) return
        val t = frameContext.elapsedTimeSec
        val isDark = frameContext.isDarkMode
        for (i in 0 until 14) {
            val seed = i * 1.73f
            val px = -9.5f + ((i * 2.1f + sin(t * 0.45f + seed) * 1.8f) % 19f)
            val pz = (if (isDark) -38f else -8f) + cos(t * 0.35f + seed * 1.3f) * 6.5f
            val py = 0.85f + 0.65f * absSin(t * 1.4f + seed)
            val size = 0.08f + 0.03f * sin(t * 4f + seed)
            if (isDark) {
                drawParticle(sphereMesh, px, py, pz, size, 1.0f, 0.45f, 0.14f, 0.82f)
            } else {
                drawParticle(sphereMesh, px, py, pz, size, 0.88f, 0.96f, 0.40f, 0.78f)
            }
        }
    }

    override fun onContextLost() = Unit

    override fun release() = Unit

    private fun absSin(v: Float): Float {
        val s = sin(v)
        return if (s < 0f) -s else s
    }
}
