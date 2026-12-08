package com.example.client.renderer

/**
 * Immutable per-frame snapshot supplied to modular [Renderer] implementations.
 */
data class RenderFrameContext(
    val elapsedTimeSec: Float,
    val deltaTimeSec: Float,
    val viewportWidth: Int,
    val viewportHeight: Int,
    val viewProjectionMatrix: FloatArray,
    val isDarkMode: Boolean
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RenderFrameContext) return false
        return elapsedTimeSec == other.elapsedTimeSec &&
            deltaTimeSec == other.deltaTimeSec &&
            viewportWidth == other.viewportWidth &&
            viewportHeight == other.viewportHeight &&
            viewProjectionMatrix.contentEquals(other.viewProjectionMatrix) &&
            isDarkMode == other.isDarkMode
    }

    override fun hashCode(): Int {
        var result = elapsedTimeSec.hashCode()
        result = 31 * result + deltaTimeSec.hashCode()
        result = 31 * result + viewportWidth
        result = 31 * result + viewportHeight
        result = 31 * result + viewProjectionMatrix.contentHashCode()
        result = 31 * result + isDarkMode.hashCode()
        return result
    }
}

/**
 * Renderer interface for OpenGL ES 2.0 scene renderers and modular custom game asset layers.
 */
interface Renderer {
    fun onContextCreated()
    fun onViewportChanged(width: Int, height: Int)
    fun onDrawFrame(frameContext: RenderFrameContext)
    fun onContextLost()
    fun release()
}
