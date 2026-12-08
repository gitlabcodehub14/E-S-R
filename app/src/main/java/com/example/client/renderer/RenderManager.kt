package com.example.client.renderer

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import java.util.concurrent.CopyOnWriteArrayList
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Manages the OpenGL ES context lifecycle and orchestrates modular [Renderer] plugins
 * for future custom 3D game asset drawing, shader reloads, and EGL context-loss recovery.
 */
class RenderManager(
    private val glOperationsEnabled: Boolean = true
) : GLSurfaceView.Renderer {

    enum class ContextState {
        UNINITIALIZED,
        CREATED,
        READY,
        PAUSED,
        LOST,
        RELEASED
    }

    private data class Entry(
        val id: String,
        val renderer: Renderer,
        @Volatile var contextInitialized: Boolean = false
    )

    @Volatile
    var contextState: ContextState = ContextState.UNINITIALIZED
        private set

    @Volatile
    var viewportWidth: Int = 1
        private set

    @Volatile
    var viewportHeight: Int = 1
        private set

    @Volatile
    var contextGeneration: Int = 0
        private set

    private val entries = CopyOnWriteArrayList<Entry>()
    private val initializedIdentityMatrix = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f
    )
    private var attachedSurfaceView: GLSurfaceView? = null
    private var lastFrameNanos: Long = System.nanoTime()
    private var elapsedSec: Float = 0f

    @Volatile
    var isDarkMode: Boolean = false

    /**
     * Attaches this manager directly to a [GLSurfaceView] configured for OpenGL ES 2.0.
     */
    fun attachSurfaceView(surfaceView: GLSurfaceView) {
        attachedSurfaceView = surfaceView
        surfaceView.setEGLContextClientVersion(2)
        surfaceView.preserveEGLContextOnPause = true
        surfaceView.setRenderer(this)
        surfaceView.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
    }

    /**
     * Registers a custom game asset [Renderer]. If the GL context is already active,
     * its initialization callbacks will be invoked before its first draw pass.
     */
    fun registerRenderer(id: String, renderer: Renderer) {
        unregisterRenderer(id)
        entries.add(Entry(id = id, renderer = renderer, contextInitialized = false))
    }

    fun unregisterRenderer(id: String) {
        val iterator = entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.id == id) {
                entries.remove(entry)
                if (entry.contextInitialized) {
                    entry.renderer.release()
                }
            }
        }
    }

    fun getRegisteredIds(): List<String> = entries.map { it.id }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        handleContextCreated()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        handleViewportChanged(width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (glOperationsEnabled) {
            GLES20.glClearColor(0.4f, 0.7f, 1.0f, 1.0f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        }
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now
        elapsedSec += dt

        val ctx = RenderFrameContext(
            elapsedTimeSec = elapsedSec,
            deltaTimeSec = dt,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            viewProjectionMatrix = initializedIdentityMatrix,
            isDarkMode = isDarkMode
        )
        drawRegisteredAssets(ctx)
    }

    /**
     * Lifecycle hook when an OpenGL ES context is created or recreated after context loss.
     */
    fun handleContextCreated() {
        val wasLost = contextState == ContextState.LOST || contextState == ContextState.CREATED || contextState == ContextState.READY
        if (wasLost) {
            entries.forEach { entry ->
                if (entry.contextInitialized) {
                    entry.renderer.onContextLost()
                    entry.contextInitialized = false
                }
            }
        }
        contextGeneration++
        contextState = ContextState.CREATED
        lastFrameNanos = System.nanoTime()

        if (glOperationsEnabled) {
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            GLES20.glDepthFunc(GLES20.GL_LEQUAL)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        }

        entries.forEach { entry ->
            entry.renderer.onContextCreated()
            entry.contextInitialized = true
        }
    }

    /**
     * Lifecycle hook when the OpenGL ES surface dimensions change.
     */
    fun handleViewportChanged(width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        if (glOperationsEnabled) {
            GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
        }
        if (contextState == ContextState.CREATED || contextState == ContextState.PAUSED) {
            contextState = ContextState.READY
        } else if (contextState == ContextState.UNINITIALIZED) {
            contextState = ContextState.READY
        }
        entries.forEach { entry ->
            if (!entry.contextInitialized) {
                entry.renderer.onContextCreated()
                entry.contextInitialized = true
            }
            entry.renderer.onViewportChanged(viewportWidth, viewportHeight)
        }
    }

    /**
     * Executes custom asset draw passes using the active scene's [RenderFrameContext].
     */
    fun drawRegisteredAssets(frameContext: RenderFrameContext) {
        if (contextState == ContextState.PAUSED || contextState == ContextState.LOST || contextState == ContextState.RELEASED) {
            return
        }
        entries.forEach { entry ->
            if (!entry.contextInitialized) {
                entry.renderer.onContextCreated()
                entry.renderer.onViewportChanged(frameContext.viewportWidth, frameContext.viewportHeight)
                entry.contextInitialized = true
            }
            entry.renderer.onDrawFrame(frameContext)
        }
    }

    fun onPause() {
        attachedSurfaceView?.onPause()
        if (contextState == ContextState.READY || contextState == ContextState.CREATED) {
            contextState = ContextState.PAUSED
        }
    }

    fun onResume() {
        attachedSurfaceView?.onResume()
        if (contextState == ContextState.PAUSED) {
            contextState = ContextState.READY
        }
    }

    fun onContextLost() {
        contextState = ContextState.LOST
        entries.forEach { entry ->
            if (entry.contextInitialized) {
                entry.renderer.onContextLost()
                entry.contextInitialized = false
            }
        }
    }

    fun release() {
        entries.forEach { entry ->
            entry.renderer.release()
            entry.contextInitialized = false
        }
        entries.clear()
        attachedSurfaceView = null
        contextState = ContextState.RELEASED
    }
}
