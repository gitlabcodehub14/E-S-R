package com.example.client.engine.gl

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.server.model.*
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

sealed class RaycastResult {
    data class EntityHit(val entity: WorldEntity) : RaycastResult()
    data class RemotePlayerHit(val player: Player) : RaycastResult()
    data class GroundHit(val x: Float, val z: Float) : RaycastResult()
}

data class ScreenProjection(val x: Float, val y: Float, val visible: Boolean)

class RS3Renderer : GLSurfaceView.Renderer {
    private var program = 0
    private val projectionMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val invVpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(16)
    private val tempInvertMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    @Volatile var isLoginPreview = false
    @Volatile var cameraAngle = 0f
    @Volatile var cameraDistance = 16.97f
    @Volatile var cameraPitch = 42f

    // Target camera values updated by touch gestures / compass reset and smoothly lerped
    @Volatile var targetCameraAngle = 0f
    @Volatile var targetCameraDistance = 16.97f
    @Volatile var targetCameraPitch = 42f

    private var smoothedFocusX = 0f
    private var smoothedFocusZ = 0f

    // Player state synced from ViewModel
    @Volatile var playerX = 0f
    @Volatile var playerZ = 0f
    @Volatile var playerYaw = 0f
    @Volatile var playerActionState = ActionState.IDLE
    @Volatile var equippedWeapon = "Bronze Scimitar"
    @Volatile var isDarkMode = false
    @Volatile var houseState = HouseState()
    @Volatile var worldEntities: List<WorldEntity> = emptyList()
    @Volatile var remotePlayers: List<Player> = emptyList()
    @Volatile var projectiles: List<MagicProjectile> = emptyList()

    // Click indicator (red X on ground)
    @Volatile var clickMarkerX = 0f
    @Volatile var clickMarkerZ = 0f
    @Volatile var clickMarkerUntil = 0L

    private var elapsedTime = 0f
    private var lastFrameNanos = System.nanoTime()

    // Smoothed remote player positions
    private val smoothedRemotePos = mutableMapOf<String, Pair<Float, Float>>()

    @Volatile private var viewportWidth = 1
    @Volatile private var viewportHeight = 1
    private val matrixLock = Any()

    // Shader locations
    private var mvpLoc = 0
    private var modelLoc = 0
    private var normalMatLoc = 0
    private var colorTintLoc = 0
    private var materialTypeLoc = 0
    private var darkModeLoc = 0
    private var timeLoc = 0
    private var posLoc = 0
    private var normLoc = 0
    private var colorLoc = 0

    // 3D Geometric Meshes
    private lateinit var cubeMesh: MeshData
    private lateinit var cylinderMesh: MeshData
    private lateinit var coneMesh: MeshData
    private lateinit var sphereMesh: MeshData
    private lateinit var discMesh: MeshData

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.4f, 0.7f, 1.0f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = ShaderUtils.createProgram(ShaderUtils.VERTEX_SHADER, ShaderUtils.FRAGMENT_SHADER)
        if (program != 0) {
            mvpLoc = GLES20.glGetUniformLocation(program, "u_MVPMatrix")
            modelLoc = GLES20.glGetUniformLocation(program, "u_ModelMatrix")
            normalMatLoc = GLES20.glGetUniformLocation(program, "u_NormalMatrix")
            colorTintLoc = GLES20.glGetUniformLocation(program, "u_ColorTint")
            materialTypeLoc = GLES20.glGetUniformLocation(program, "u_MaterialType")
            darkModeLoc = GLES20.glGetUniformLocation(program, "u_DarkMode")
            timeLoc = GLES20.glGetUniformLocation(program, "u_Time")

            posLoc = GLES20.glGetAttribLocation(program, "a_Position")
            normLoc = GLES20.glGetAttribLocation(program, "a_Normal")
            colorLoc = GLES20.glGetAttribLocation(program, "a_Color")
        }

        cubeMesh = MeshBuilder.createCube(1.0f)
        cylinderMesh = MeshBuilder.createCylinder(14, 0.5f, 1.0f)
        coneMesh = MeshBuilder.createCone(14, 0.5f, 1.0f)
        sphereMesh = MeshBuilder.createSphere(8, 12, 0.5f)
        discMesh = MeshBuilder.createDisc(18, 0.5f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        val ratio = viewportWidth.toFloat() / viewportHeight.toFloat()
        synchronized(matrixLock) {
            Matrix.perspectiveM(projectionMatrix, 0, 45f, ratio, 0.1f, 500f)
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        val inWilderness = !houseState.inHouse && playerZ < -28f
        when {
            houseState.inHouse -> GLES20.glClearColor(0.08f, 0.09f, 0.14f, 1.0f)
            inWilderness || isDarkMode -> GLES20.glClearColor(0.11f, 0.06f, 0.08f, 1.0f)
            else -> GLES20.glClearColor(0.4f, 0.7f, 1.0f, 1.0f)
        }
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (program == 0) return

        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now
        elapsedTime += dt

        val focusX: Float
        val focusZ: Float
        val camX: Float
        val camY: Float
        val camZ: Float

        if (isLoginPreview) {
            // Scenic animated camera orbiting castle gatehouse & courtyard
            val previewAngle = elapsedTime * 12f
            val rad = Math.toRadians(previewAngle.toDouble())
            focusX = 0f
            focusZ = -7f
            camX = (14f * sin(rad)).toFloat()
            camY = 8.5f
            camZ = -7f + (14f * cos(rad)).toFloat()
        } else {
            updateCameraSmoothing(dt)
            focusX = smoothedFocusX
            focusZ = smoothedFocusZ
            val yawRad = Math.toRadians(cameraAngle.toDouble())
            val pitchRad = Math.toRadians(cameraPitch.toDouble())
            val horizDist = (cameraDistance * cos(pitchRad)).toFloat()
            camY = (cameraDistance * sin(pitchRad)).toFloat().coerceAtLeast(3f)
            camX = focusX + (horizDist * sin(yawRad)).toFloat()
            camZ = focusZ + (horizDist * cos(yawRad)).toFloat()
        }

        synchronized(matrixLock) {
            Matrix.setLookAtM(
                viewMatrix, 0,
                camX, camY, camZ,
                focusX, 0.8f, focusZ,
                0f, 1f, 0f
            )
            Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)
            Matrix.invertM(invVpMatrix, 0, vpMatrix, 0)
        }

        GLES20.glUseProgram(program)
        GLES20.glUniform1i(darkModeLoc, if (isDarkMode || inWilderness) 1 else 0)
        GLES20.glUniform1f(timeLoc, elapsedTime)

        if (houseState.inHouse) {
            drawPlayerOwnedHouse(dt)
        } else {
            drawMainWorld(dt)
        }
    }

    fun orbitCamera(deltaYaw: Float, deltaPitch: Float, zoomFactor: Float) {
        targetCameraAngle = normalizeAngle(targetCameraAngle + deltaYaw)
        targetCameraPitch = (targetCameraPitch + deltaPitch).coerceIn(22f, 70f)
        if (zoomFactor != 1f) {
            targetCameraDistance = (targetCameraDistance / zoomFactor).coerceIn(7f, 32f)
        }
    }

    fun resetCamera() {
        targetCameraAngle = 0f
        targetCameraPitch = 42f
        targetCameraDistance = 16.97f
    }

    private fun updateCameraSmoothing(dt: Float) {
        // Exponential lerp damping yields smooth, weighty inertia without frame-rate dependence
        val orbitAlpha = (1f - exp(-10.5f * dt)).coerceIn(0.01f, 1f)
        val followAlpha = (1f - exp(-12.0f * dt)).coerceIn(0.01f, 1f)

        cameraAngle = lerpAngle(cameraAngle, targetCameraAngle, orbitAlpha)
        cameraPitch = lerp(cameraPitch, targetCameraPitch, orbitAlpha)
        cameraDistance = lerp(cameraDistance, targetCameraDistance, orbitAlpha)
        smoothedFocusX = lerp(smoothedFocusX, playerX, followAlpha)
        smoothedFocusZ = lerp(smoothedFocusZ, playerZ, followAlpha)
    }

    private fun lerp(start: Float, end: Float, alpha: Float): Float {
        return start + (end - start) * alpha
    }

    private fun lerpAngle(currentDeg: Float, targetDeg: Float, alpha: Float): Float {
        var diff = (targetDeg - currentDeg) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return normalizeAngle(currentDeg + diff * alpha)
    }

    private fun normalizeAngle(angleDeg: Float): Float {
        var a = angleDeg % 360f
        if (a < 0f) a += 360f
        return a
    }

    private fun drawMainWorld(dt: Float) {
        drawMainTerrain()
        drawCastleGatehouse()
        drawWildernessDitch()

        // Draw dynamic world entities (trees, rocks, NPCs, boss, booths, loot)
        val entitiesSnapshot = worldEntities
        entitiesSnapshot.forEach { entity ->
            drawWorldEntity(entity)
        }

        // Draw red X click indicator if recently clicked
        if (System.currentTimeMillis() < clickMarkerUntil) {
            drawRedClickMarker(clickMarkerX, clickMarkerZ)
        }

        // Draw magic projectiles
        projectiles.forEach { proj ->
            val px = proj.startX + (proj.targetX - proj.startX) * proj.progress
            val pz = proj.startZ + (proj.targetZ - proj.startZ) * proj.progress
            drawPrimitive(
                sphereMesh,
                tx = px, ty = 1.25f, tz = pz,
                sx = 0.48f, sy = 0.48f, sz = 0.48f,
                r = proj.colorR, g = proj.colorG, b = proj.colorB
            )
        }

        // Draw remote multiplayer characters
        remotePlayers.forEach { remote ->
            val prev = smoothedRemotePos[remote.id] ?: (remote.x to remote.y)
            val sx = prev.first + (remote.x - prev.first) * (dt * 8f).coerceAtMost(1f)
            val sz = prev.second + (remote.y - prev.second) * (dt * 8f).coerceAtMost(1f)
            smoothedRemotePos[remote.id] = sx to sz

            val rAction = runCatching { ActionState.valueOf(remote.actionState) }.getOrDefault(ActionState.IDLE)
            val cycle = when (rAction) {
                ActionState.WALKING -> elapsedTime * 10f
                ActionState.FIGHTING, ActionState.SKILLING -> elapsedTime * 8f
                else -> 0f
            }
            drawArticulatedCharacter(
                x = sx, z = sz, yaw = remote.yaw,
                actionState = rAction, animPhase = cycle,
                armorR = 0.18f, armorG = 0.64f, armorB = 0.78f,
                capeR = 0.88f, capeG = 0.68f, capeB = 0.16f,
                weaponName = remote.equippedWeapon
            )
        }

        // Draw local player character (unless login preview)
        if (!isLoginPreview) {
            val animCycle = when (playerActionState) {
                ActionState.WALKING -> elapsedTime * 11f
                ActionState.FIGHTING, ActionState.SKILLING, ActionState.BUILDING -> elapsedTime * 9f
                ActionState.TELEPORTING -> elapsedTime * 14f
                ActionState.IDLE -> 0f
            }
            val armorCol = if (isDarkMode) Triple(0.24f, 0.22f, 0.25f) else Triple(0.18f, 0.36f, 0.68f)
            val capeCol = if (isDarkMode) Triple(0.68f, 0.08f, 0.10f) else Triple(0.82f, 0.14f, 0.16f)
            drawArticulatedCharacter(
                x = playerX, z = playerZ, yaw = playerYaw,
                actionState = playerActionState, animPhase = animCycle,
                armorR = armorCol.first, armorG = armorCol.second, armorB = armorCol.third,
                capeR = capeCol.first, capeG = capeCol.second, capeB = capeCol.third,
                weaponName = equippedWeapon
            )
        }
    }

    private fun drawPlayerOwnedHouse(dt: Float) {
        // Oak wood plank floor spanning (-8..8, -8..8)
        for (gx in -3..3) {
            for (gz in -3..3) {
                drawPrimitive(
                    cubeMesh,
                    tx = gx * 2.2f, ty = -0.25f, tz = gz * 2.2f,
                    sx = 2.2f, sy = 0.5f, sz = 2.2f,
                    r = 1f, g = 1f, b = 1f,
                    materialType = 7
                )
            }
        }

        // House exterior walls (stone + wood framing)
        drawPrimitive(cubeMesh, tx = 0f, ty = 1.6f, tz = -7.5f, sx = 15.2f, sy = 3.2f, sz = 0.6f, r = 1f, g = 1f, b = 1f, materialType = 3)
        drawPrimitive(cubeMesh, tx = -7.5f, ty = 1.6f, tz = 0f, sx = 0.6f, sy = 3.2f, sz = 15.2f, r = 1f, g = 1f, b = 1f, materialType = 3)
        drawPrimitive(cubeMesh, tx = 7.5f, ty = 1.6f, tz = 0f, sx = 0.6f, sy = 3.2f, sz = 15.2f, r = 1f, g = 1f, b = 1f, materialType = 3)
        // Interior room dividers
        drawPrimitive(cubeMesh, tx = -3.8f, ty = 1.2f, tz = -1.5f, sx = 0.35f, sy = 2.4f, sz = 8.0f, r = 0.45f, g = 0.30f, b = 0.18f, materialType = 5)
        drawPrimitive(cubeMesh, tx = 3.8f, ty = 1.2f, tz = -1.5f, sx = 0.35f, sy = 2.4f, sz = 8.0f, r = 0.45f, g = 0.30f, b = 0.18f, materialType = 5)

        // Exit Portal back to Town
        drawPortalMesh(0f, 5.5f, 0.25f, 0.65f, 0.95f)

        // Draw POH Hotspots / Built Furniture
        worldEntities.forEach { entity ->
            drawWorldEntity(entity)
        }

        if (System.currentTimeMillis() < clickMarkerUntil) {
            drawRedClickMarker(clickMarkerX, clickMarkerZ)
        }

        val animCycle = when (playerActionState) {
            ActionState.WALKING -> elapsedTime * 11f
            ActionState.BUILDING, ActionState.FIGHTING, ActionState.SKILLING -> elapsedTime * 10f
            else -> 0f
        }
        val armorCol = if (isDarkMode) Triple(0.24f, 0.22f, 0.25f) else Triple(0.18f, 0.36f, 0.68f)
        val capeCol = if (isDarkMode) Triple(0.68f, 0.08f, 0.10f) else Triple(0.82f, 0.14f, 0.16f)
        drawArticulatedCharacter(
            x = playerX, z = playerZ, yaw = playerYaw,
            actionState = playerActionState, animPhase = animCycle,
            armorR = armorCol.first, armorG = armorCol.second, armorB = armorCol.third,
            capeR = capeCol.first, capeG = capeCol.second, capeB = capeCol.third,
            weaponName = equippedWeapon
        )
    }

    private fun drawMainTerrain() {
        // Town + Castle Courtyard + Northern Wilderness
        for (gx in -6..6) {
            for (gz in -22..6) {
                val wx = gx * 2.0f
                val wz = gz * 2.0f
                val isWilderness = wz < -28f
                when {
                    isWilderness -> {
                        // Wilderness charred ash terrain
                        drawPrimitive(cubeMesh, tx = wx, ty = -0.25f, tz = wz, sx = 2.0f, sy = 0.5f, sz = 2.0f, r = 1f, g = 1f, b = 1f, materialType = 6)
                    }
                    gx == 0 && gz in -13..5 -> {
                        // Cobblestone dirt path through town & gatehouse into courtyard
                        drawPrimitive(cubeMesh, tx = wx, ty = -0.25f, tz = wz, sx = 2.4f, sy = 0.5f, sz = 2.0f, r = 1f, g = 1f, b = 1f, materialType = 2)
                    }
                    gx == 5 && gz in -5..5 -> {
                        // Shimmering Water Stream
                        drawPrimitive(cubeMesh, tx = wx, ty = -0.35f, tz = wz, sx = 2.0f, sy = 0.4f, sz = 2.0f, r = 1f, g = 1f, b = 1f, materialType = 4)
                    }
                    else -> {
                        // Grass terrain
                        drawPrimitive(cubeMesh, tx = wx, ty = -0.25f, tz = wz, sx = 2.0f, sy = 0.5f, sz = 2.0f, r = 1f, g = 1f, b = 1f, materialType = 1)
                    }
                }
            }
        }

        // Courtyard Stone Floor behind castle gatehouse (-14..-26)
        drawPrimitive(cubeMesh, tx = 0f, ty = -0.24f, tz = -20f, sx = 14f, sy = 0.5f, sz = 12f, r = 1f, g = 1f, b = 1f, materialType = 3)

        // Outer grassy hills
        val hills = listOf(
            Triple(-10.5f, -5.0f, 4.2f),
            Triple(-10.5f, 3.0f, 4.5f),
            Triple(10.5f, -3.5f, 4.5f),
            Triple(10.5f, 4.5f, 4.0f)
        )
        hills.forEach { (hx, hz, hs) ->
            drawPrimitive(cubeMesh, tx = hx, ty = 0.35f, tz = hz, sx = hs, sy = 0.8f, sz = hs, r = 1f, g = 1f, b = 1f, materialType = 1)
            drawPrimitive(cubeMesh, tx = hx, ty = 0.9f, tz = hz, sx = hs * 0.6f, sy = 0.5f, sz = hs * 0.6f, r = 1f, g = 1f, b = 1f, materialType = 1)
        }
    }

    private fun drawCastleGatehouse() {
        val gateZ = -12.0f
        val roofCol = if (isDarkMode) Triple(0.55f, 0.08f, 0.08f) else Triple(0.14f, 0.30f, 0.62f)

        // Left & Right Stone Curtain Walls
        drawPrimitive(cubeMesh, tx = -7.2f, ty = 1.8f, tz = gateZ, sx = 7.2f, sy = 3.6f, sz = 1.4f, r = 1f, g = 1f, b = 1f, materialType = 3)
        drawPrimitive(cubeMesh, tx = 7.2f, ty = 1.8f, tz = gateZ, sx = 7.2f, sy = 3.6f, sz = 1.4f, r = 1f, g = 1f, b = 1f, materialType = 3)
        // Courtyard side walls enclosing boss arena
        drawPrimitive(cubeMesh, tx = -10.5f, ty = 1.8f, tz = -19.5f, sx = 1.4f, sy = 3.6f, sz = 14.0f, r = 1f, g = 1f, b = 1f, materialType = 3)
        drawPrimitive(cubeMesh, tx = 10.5f, ty = 1.8f, tz = -19.5f, sx = 1.4f, sy = 3.6f, sz = 14.0f, r = 1f, g = 1f, b = 1f, materialType = 3)

        // Crenellations along gatehouse walls
        for (bx in listOf(-10.0f, -8.2f, -6.4f, -4.6f, 4.6f, 6.4f, 8.2f, 10.0f)) {
            drawPrimitive(cubeMesh, tx = bx, ty = 3.9f, tz = gateZ, sx = 0.85f, sy = 0.65f, sz = 1.45f, r = 1f, g = 1f, b = 1f, materialType = 3)
        }

        // Twin Gatehouse Towers flanking open gateway
        for (tx in listOf(-2.8f, 2.8f)) {
            drawPrimitive(cylinderMesh, tx = tx, ty = 2.6f, tz = gateZ, sx = 2.4f, sy = 5.2f, sz = 2.4f, r = 1f, g = 1f, b = 1f, materialType = 3)
            drawPrimitive(coneMesh, tx = tx, ty = 6.0f, tz = gateZ, sx = 2.8f, sy = 1.8f, sz = 2.8f, r = roofCol.first, g = roofCol.second, b = roofCol.third)
            drawPrimitive(sphereMesh, tx = tx * 0.72f, ty = 2.2f, tz = gateZ + 1.15f, sx = 0.35f, sy = 0.45f, sz = 0.35f, r = 1.0f, g = 0.58f, b = 0.12f)
        }

        // Gatehouse Arch Lintel (high enough for player & camera to walk cleanly underneath)
        drawPrimitive(cubeMesh, tx = 0f, ty = 4.1f, tz = gateZ, sx = 3.8f, sy = 1.2f, sz = 1.6f, r = 1f, g = 1f, b = 1f, materialType = 3)
        drawPrimitive(cubeMesh, tx = 0f, ty = 4.95f, tz = gateZ, sx = 0.9f, sy = 0.6f, sz = 1.65f, r = 1f, g = 1f, b = 1f, materialType = 3)
    }

    private fun drawWildernessDitch() {
        // Jagged rocky ditch boundary at z = -28
        for (dx in -12..12 step 2) {
            val jitter = ((dx * 37) % 3) * 0.15f
            drawPrimitive(cubeMesh, tx = dx.toFloat(), ty = -0.15f, tz = -28.0f + jitter, sx = 1.9f, sy = 0.4f, sz = 1.2f, r = 0.28f, g = 0.24f, b = 0.22f, materialType = 5)
            drawPrimitive(coneMesh, tx = dx.toFloat() + 0.4f, ty = 0.25f, tz = -28.2f, sx = 0.7f, sy = 0.65f, sz = 0.7f, r = 0.38f, g = 0.34f, b = 0.32f, materialType = 5)
        }
        // Wilderness warning stone pillars flanking center crossing
        drawPrimitive(cylinderMesh, tx = -1.8f, ty = 1.1f, tz = -27.8f, sx = 0.5f, sy = 2.2f, sz = 0.5f, r = 0.45f, g = 0.14f, b = 0.14f)
        drawPrimitive(cylinderMesh, tx = 1.8f, ty = 1.1f, tz = -27.8f, sx = 0.5f, sy = 2.2f, sz = 0.5f, r = 0.45f, g = 0.14f, b = 0.14f)
    }

    private fun drawWorldEntity(entity: WorldEntity) {
        when (entity.type) {
            WorldEntityType.OAK_TREE, WorldEntityType.MAGIC_TREE -> {
                val isMagic = entity.type == WorldEntityType.MAGIC_TREE
                drawPrimitive(discMesh, tx = entity.x, ty = 0.02f, tz = entity.z, sx = 1.7f, sy = 1f, sz = 1.7f, r = 0.08f, g = 0.10f, b = 0.08f)
                if (entity.isDepleted) {
                    // Tree Stump
                    drawPrimitive(cylinderMesh, tx = entity.x, ty = 0.35f, tz = entity.z, sx = 0.65f, sy = 0.7f, sz = 0.65f, r = 0.45f, g = 0.30f, b = 0.18f, materialType = 5)
                } else {
                    drawPrimitive(cylinderMesh, tx = entity.x, ty = 0.95f, tz = entity.z, sx = 0.48f, sy = 1.9f, sz = 0.48f, r = 0.42f, g = 0.27f, b = 0.16f, materialType = 5)
                    if (isMagic) {
                        val pulse = 0.85f + 0.15f * sin(elapsedTime * 3.5f)
                        drawPrimitive(sphereMesh, tx = entity.x, ty = 2.3f, tz = entity.z, sx = 2.0f, sy = 1.7f, sz = 2.0f, r = 0.26f * pulse, g = 0.38f * pulse, b = 0.88f, materialType = 5)
                        drawPrimitive(sphereMesh, tx = entity.x - 0.5f, ty = 2.0f, tz = entity.z + 0.4f, sx = 1.2f, sy = 1.1f, sz = 1.2f, r = 0.48f, g = 0.28f, b = 0.92f)
                    } else {
                        val g1 = if (isDarkMode) Triple(0.14f, 0.26f, 0.13f) else Triple(0.16f, 0.48f, 0.16f)
                        val g2 = if (isDarkMode) Triple(0.18f, 0.32f, 0.16f) else Triple(0.22f, 0.58f, 0.20f)
                        drawPrimitive(coneMesh, tx = entity.x, ty = 1.95f, tz = entity.z, sx = 2.0f, sy = 1.45f, sz = 2.0f, r = g1.first, g = g1.second, b = g1.third, materialType = 5)
                        drawPrimitive(coneMesh, tx = entity.x, ty = 2.75f, tz = entity.z, sx = 1.45f, sy = 1.25f, sz = 1.45f, r = g2.first, g = g2.second, b = g2.third, materialType = 5)
                        drawPrimitive(coneMesh, tx = entity.x, ty = 3.45f, tz = entity.z, sx = 0.95f, sy = 1.0f, sz = 0.95f, r = g2.first * 1.1f, g = g2.second * 1.1f, b = g2.third * 1.1f, materialType = 5)
                    }
                }
            }
            WorldEntityType.IRON_ROCK, WorldEntityType.RUNITE_ROCK -> {
                drawPrimitive(discMesh, tx = entity.x, ty = 0.02f, tz = entity.z, sx = 1.4f, sy = 1f, sz = 1.4f, r = 0.08f, g = 0.10f, b = 0.10f)
                drawPrimitive(sphereMesh, tx = entity.x, ty = 0.4f, tz = entity.z, sx = 1.35f, sy = 0.95f, sz = 1.2f, r = 0.46f, g = 0.50f, b = 0.54f, materialType = 5)
                drawPrimitive(cubeMesh, tx = entity.x + 0.35f, ty = 0.28f, tz = entity.z + 0.25f, sx = 0.65f, sy = 0.55f, sz = 0.6f, r = 0.38f, g = 0.42f, b = 0.46f, materialType = 5)
                if (!entity.isDepleted) {
                    val isRunite = entity.type == WorldEntityType.RUNITE_ROCK
                    val oreR = if (isRunite) 0.18f else 0.58f
                    val oreG = if (isRunite) 0.78f else 0.36f
                    val oreB = if (isRunite) 0.92f else 0.24f
                    drawPrimitive(cubeMesh, tx = entity.x - 0.18f, ty = 0.72f, tz = entity.z + 0.16f, sx = 0.34f, sy = 0.32f, sz = 0.34f, r = oreR, g = oreG, b = oreB)
                    drawPrimitive(cubeMesh, tx = entity.x + 0.22f, ty = 0.62f, tz = entity.z - 0.15f, sx = 0.26f, sy = 0.26f, sz = 0.26f, r = oreR, g = oreG, b = oreB)
                }
            }
            WorldEntityType.CASTLE_GUARD -> {
                if (!entity.isDepleted) {
                    drawArticulatedCharacter(
                        x = entity.x, z = entity.z, yaw = 180f,
                        actionState = ActionState.IDLE, animPhase = elapsedTime * 2f,
                        armorR = 0.62f, armorG = 0.65f, armorB = 0.70f,
                        capeR = 0.75f, capeG = 0.15f, capeB = 0.15f,
                        weaponName = "Bronze Scimitar"
                    )
                }
            }
            WorldEntityType.DARK_KNIGHT_BOSS -> {
                if (!entity.isDepleted) {
                    val now = System.currentTimeMillis()
                    if (now < entity.cleaveWarningUntil) {
                        // Red ground ring warning for Cleave Slam special attack
                        val pulse = 1.0f + 0.18f * sin(elapsedTime * 16f)
                        drawPrimitive(discMesh, tx = entity.x, ty = 0.04f, tz = entity.z, sx = 4.6f * pulse, sy = 1f, sz = 4.6f * pulse, r = 0.95f, g = 0.12f, b = 0.12f, alpha = 0.65f)
                    }
                    // Imposing Level-85 Boss Model (1.6x scale)
                    drawArticulatedCharacter(
                        x = entity.x, z = entity.z, yaw = 180f,
                        actionState = ActionState.FIGHTING, animPhase = elapsedTime * 4f,
                        armorR = 0.16f, armorG = 0.14f, armorB = 0.18f,
                        capeR = 0.85f, capeG = 0.08f, capeB = 0.10f,
                        weaponName = "Dragon Scimitar",
                        scale = 1.6f
                    )
                }
            }
            WorldEntityType.SHOPKEEPER -> {
                drawArticulatedCharacter(
                    x = entity.x, z = entity.z, yaw = 45f,
                    actionState = ActionState.IDLE, animPhase = 0f,
                    armorR = 0.22f, armorG = 0.52f, armorB = 0.26f,
                    capeR = 0.85f, capeG = 0.72f, capeB = 0.18f,
                    weaponName = ""
                )
            }
            WorldEntityType.CAPTAIN_ROWAN -> {
                drawArticulatedCharacter(
                    x = entity.x, z = entity.z, yaw = 195f,
                    actionState = ActionState.IDLE, animPhase = 0f,
                    armorR = 0.78f, armorG = 0.70f, armorB = 0.26f,
                    capeR = 0.14f, capeG = 0.32f, capeB = 0.76f,
                    weaponName = "Rune Scimitar"
                )
            }
            WorldEntityType.BANK_BOOTH -> {
                drawPrimitive(cubeMesh, tx = entity.x, ty = 0.6f, tz = entity.z, sx = 2.6f, sy = 1.2f, sz = 1.2f, r = 0.56f, g = 0.54f, b = 0.52f, materialType = 3)
                drawPrimitive(cubeMesh, tx = entity.x, ty = 1.25f, tz = entity.z, sx = 2.8f, sy = 0.18f, sz = 1.35f, r = 0.88f, g = 0.72f, b = 0.22f)
                // Banker NPC behind booth
                drawArticulatedCharacter(
                    x = entity.x, z = entity.z - 0.85f, yaw = 180f,
                    actionState = ActionState.IDLE, animPhase = 0f,
                    armorR = 0.28f, armorG = 0.22f, armorB = 0.45f,
                    capeR = 0.45f, capeG = 0.20f, capeB = 0.65f,
                    weaponName = ""
                )
            }
            WorldEntityType.GE_BOOTH -> {
                drawPrimitive(cylinderMesh, tx = entity.x, ty = 0.65f, tz = entity.z, sx = 2.8f, sy = 1.3f, sz = 2.8f, r = 0.48f, g = 0.45f, b = 0.42f, materialType = 3)
                drawPrimitive(cylinderMesh, tx = entity.x, ty = 1.35f, tz = entity.z, sx = 3.0f, sy = 0.18f, sz = 3.0f, r = 0.92f, g = 0.76f, b = 0.18f)
                drawArticulatedCharacter(
                    x = entity.x, z = entity.z, yaw = 180f,
                    actionState = ActionState.IDLE, animPhase = 0f,
                    armorR = 0.15f, armorG = 0.48f, armorB = 0.42f,
                    capeR = 0.92f, capeG = 0.78f, capeB = 0.20f,
                    weaponName = ""
                )
            }
            WorldEntityType.LOOT_CHEST -> {
                drawPrimitive(cubeMesh, tx = entity.x, ty = 0.35f, tz = entity.z, sx = 1.1f, sy = 0.7f, sz = 0.8f, r = 0.46f, g = 0.28f, b = 0.12f, materialType = 5)
                drawPrimitive(cubeMesh, tx = entity.x, ty = 0.72f, tz = entity.z, sx = 1.15f, sy = 0.14f, sz = 0.84f, r = 0.92f, g = 0.76f, b = 0.18f)
            }
            WorldEntityType.HOUSE_PORTAL -> {
                drawPortalMesh(entity.x, entity.z, 0.58f, 0.22f, 0.92f)
            }
            WorldEntityType.GROUND_LOOT -> {
                if (entity.isRareBeam) {
                    // Glowing rare loot beam
                    val pulse = 0.8f + 0.2f * sin(elapsedTime * 6f)
                    drawPrimitive(cylinderMesh, tx = entity.x, ty = 3.5f, tz = entity.z, sx = 0.38f * pulse, sy = 7.0f, sz = 0.38f * pulse, r = 1.0f, g = 0.78f, b = 0.16f, alpha = 0.48f)
                }
                drawPrimitive(cylinderMesh, tx = entity.x, ty = 0.15f, tz = entity.z, sx = 0.55f, sy = 0.22f, sz = 0.55f, r = 0.95f, g = 0.80f, b = 0.18f)
            }
            WorldEntityType.POH_ALTAR_HOTSPOT -> {
                if (houseState.hasAltar) {
                    val col = if (houseState.isGildedAltar) Triple(0.94f, 0.78f, 0.18f) else Triple(0.50f, 0.34f, 0.18f)
                    drawPrimitive(cubeMesh, tx = entity.x, ty = 0.55f, tz = entity.z, sx = 2.2f, sy = 1.1f, sz = 1.0f, r = col.first, g = col.second, b = col.third, materialType = 5)
                    drawPrimitive(cylinderMesh, tx = entity.x - 0.75f, ty = 1.28f, tz = entity.z, sx = 0.12f, sy = 0.38f, sz = 0.12f, r = 1f, g = 0.9f, b = 0.4f)
                    drawPrimitive(cylinderMesh, tx = entity.x + 0.75f, ty = 1.28f, tz = entity.z, sx = 0.12f, sy = 0.38f, sz = 0.12f, r = 1f, g = 0.9f, b = 0.4f)
                } else if (houseState.buildingMode) {
                    drawPrimitive(cubeMesh, tx = entity.x, ty = 0.55f, tz = entity.z, sx = 2.2f, sy = 1.1f, sz = 1.0f, r = 0.35f, g = 0.75f, b = 1.0f, alpha = 0.45f)
                }
            }
            WorldEntityType.POH_LARDER_HOTSPOT -> {
                if (houseState.hasLarder) {
                    drawPrimitive(cubeMesh, tx = entity.x, ty = 0.95f, tz = entity.z, sx = 1.4f, sy = 1.9f, sz = 0.9f, r = 0.48f, g = 0.32f, b = 0.16f, materialType = 5)
                } else if (houseState.buildingMode) {
                    drawPrimitive(cubeMesh, tx = entity.x, ty = 0.95f, tz = entity.z, sx = 1.4f, sy = 1.9f, sz = 0.9f, r = 0.35f, g = 0.75f, b = 1.0f, alpha = 0.45f)
                }
            }
            WorldEntityType.POH_PORTAL_HOTSPOT -> {
                if (houseState.hasPortalChamber) {
                    drawPortalMesh(entity.x, entity.z, 0.22f, 0.85f, 0.72f)
                } else if (houseState.buildingMode) {
                    drawPrimitive(cubeMesh, tx = entity.x, ty = 1.2f, tz = entity.z, sx = 1.6f, sy = 2.4f, sz = 0.5f, r = 0.35f, g = 0.75f, b = 1.0f, alpha = 0.45f)
                }
            }
            WorldEntityType.WILDERNESS_DITCH -> Unit
        }
    }

    private fun drawPortalMesh(x: Float, z: Float, r: Float, g: Float, b: Float) {
        drawPrimitive(cylinderMesh, tx = x - 0.85f, ty = 1.3f, tz = z, sx = 0.35f, sy = 2.6f, sz = 0.35f, r = 0.45f, g = 0.45f, b = 0.50f, materialType = 3)
        drawPrimitive(cylinderMesh, tx = x + 0.85f, ty = 1.3f, tz = z, sx = 0.35f, sy = 2.6f, sz = 0.35f, r = 0.45f, g = 0.45f, b = 0.50f, materialType = 3)
        drawPrimitive(cubeMesh, tx = x, ty = 2.65f, tz = z, sx = 2.1f, sy = 0.4f, sz = 0.45f, r = 0.45f, g = 0.45f, b = 0.50f, materialType = 3)
        val pulse = 0.85f + 0.15f * sin(elapsedTime * 5f)
        drawPrimitive(cubeMesh, tx = x, ty = 1.3f, tz = z, sx = 1.35f, sy = 2.3f, sz = 0.15f, r = r * pulse, g = g * pulse, b = b, alpha = 0.72f)
    }

    private fun drawRedClickMarker(x: Float, z: Float) {
        val pulse = 0.85f + 0.25f * sin(elapsedTime * 14f)
        drawPrimitive(discMesh, tx = x, ty = 0.03f, tz = z, sx = 0.72f * pulse, sy = 1f, sz = 0.72f * pulse, r = 0.95f, g = 0.16f, b = 0.16f, alpha = 0.85f)
    }

    private fun drawArticulatedCharacter(
        x: Float,
        z: Float,
        yaw: Float,
        actionState: ActionState,
        animPhase: Float,
        armorR: Float,
        armorG: Float,
        armorB: Float,
        capeR: Float,
        capeG: Float,
        capeB: Float,
        weaponName: String,
        scale: Float = 1.0f
    ) {
        val isSwinging = actionState == ActionState.FIGHTING || actionState == ActionState.SKILLING || actionState == ActionState.BUILDING
        val isWalking = actionState == ActionState.WALKING

        val legSwing = if (isWalking) sin(animPhase) * 32f else 0f
        val leftArmSwing = if (isWalking) -sin(animPhase) * 28f else 0f
        val rightArmSwing = when {
            isSwinging -> -45f + sin(animPhase) * 52f
            isWalking -> sin(animPhase) * 28f
            else -> 0f
        }
        val bob = if (isWalking) abs(sin(animPhase)) * 0.06f * scale else 0f

        // Ground Drop Shadow
        drawPrimitive(discMesh, tx = x, ty = 0.02f, tz = z, sx = 1.05f * scale, sy = 1f, sz = 1.05f * scale, r = 0.06f, g = 0.08f, b = 0.06f)

        // Teleport Channeling Glow Ring
        if (actionState == ActionState.TELEPORTING) {
            drawPrimitive(cylinderMesh, tx = x, ty = 1.2f * scale, tz = z, sx = 1.3f * scale, sy = 2.4f * scale, sz = 1.3f * scale, r = 0.25f, g = 0.78f, b = 1.0f, alpha = 0.42f)
        }

        // Legs
        drawCharacterPart(cylinderMesh, x, 0f, z, yaw, -0.15f * scale, 0.72f * scale, 0f, legSwing, -0.36f * scale, 0.22f * scale, 0.72f * scale, 0.24f * scale, 0.22f, 0.20f, 0.24f)
        drawCharacterPart(cylinderMesh, x, 0f, z, yaw, 0.15f * scale, 0.72f * scale, 0f, -legSwing, -0.36f * scale, 0.22f * scale, 0.72f * scale, 0.24f * scale, 0.22f, 0.20f, 0.24f)

        // Torso
        drawCharacterPart(cubeMesh, x, bob, z, yaw, 0f, 1.08f * scale, 0f, 0f, 0f, 0.56f * scale, 0.70f * scale, 0.34f * scale, armorR, armorG, armorB)

        // Back Cape
        val capeFlutter = 10f + (if (isWalking) abs(sin(animPhase)) * 14f else 0f)
        drawCharacterPart(cubeMesh, x, bob, z, yaw, 0f, 1.38f * scale, 0.22f * scale, capeFlutter, -0.45f * scale, 0.48f * scale, 0.90f * scale, 0.07f * scale, capeR, capeG, capeB)

        // Arms
        drawCharacterPart(cylinderMesh, x, bob, z, yaw, -0.38f * scale, 1.36f * scale, 0f, leftArmSwing, -0.28f * scale, 0.19f * scale, 0.62f * scale, 0.19f * scale, armorR * 0.9f, armorG * 0.9f, armorB * 0.9f)
        drawCharacterPart(cylinderMesh, x, bob, z, yaw, 0.38f * scale, 1.36f * scale, 0f, rightArmSwing, -0.28f * scale, 0.19f * scale, 0.62f * scale, 0.19f * scale, armorR * 0.9f, armorG * 0.9f, armorB * 0.9f)

        // Weapon in Right Hand
        if (weaponName.isNotBlank()) {
            val (bladeR, bladeG, bladeB) = when {
                weaponName.contains("Dragon", ignoreCase = true) -> Triple(0.88f, 0.16f, 0.18f)
                weaponName.contains("Rune", ignoreCase = true) -> Triple(0.24f, 0.76f, 0.88f)
                weaponName.contains("Bronze", ignoreCase = true) -> Triple(0.76f, 0.48f, 0.22f)
                else -> Triple(0.86f, 0.90f, 0.95f)
            }
            // Gold Crossguard
            drawCharacterPart(cubeMesh, x, bob, z, yaw, 0.40f * scale, 1.36f * scale, -0.18f * scale, rightArmSwing - 55f, -0.58f * scale, 0.22f * scale, 0.06f * scale, 0.08f * scale, 0.88f, 0.72f, 0.20f)
            // Blade
            drawCharacterPart(cubeMesh, x, bob, z, yaw, 0.40f * scale, 1.36f * scale, -0.18f * scale, rightArmSwing - 55f, -0.98f * scale, 0.09f * scale, 0.76f * scale, 0.05f * scale, bladeR, bladeG, bladeB)
        }

        // Head & Helmet Crest
        drawCharacterPart(sphereMesh, x, bob, z, yaw, 0f, 1.62f * scale, 0f, 0f, 0f, 0.40f * scale, 0.42f * scale, 0.40f * scale, 0.92f, 0.76f, 0.62f)
        drawCharacterPart(coneMesh, x, bob, z, yaw, 0f, 1.82f * scale, 0f, 0f, 0f, 0.44f * scale, 0.30f * scale, 0.44f * scale, armorR, armorG, armorB)
    }

    private fun drawCharacterPart(
        mesh: MeshData,
        baseX: Float, baseY: Float, baseZ: Float, yaw: Float,
        localX: Float, pivotY: Float, localZ: Float,
        pitch: Float, offsetFromPivotY: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, baseX, baseY, baseZ)
        Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, localX, pivotY, localZ)
        if (pitch != 0f) Matrix.rotateM(modelMatrix, 0, pitch, 1f, 0f, 0f)
        Matrix.translateM(modelMatrix, 0, 0f, offsetFromPivotY, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        submitDraw(mesh, r, g, b, alpha = 1.0f, materialType = 0)
    }

    private fun drawPrimitive(
        mesh: MeshData,
        tx: Float, ty: Float, tz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        alpha: Float = 1.0f,
        materialType: Int = 0
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        submitDraw(mesh, r, g, b, alpha, materialType)
    }

    private fun submitDraw(mesh: MeshData, r: Float, g: Float, b: Float, alpha: Float, materialType: Int) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        if (Matrix.invertM(tempInvertMatrix, 0, modelMatrix, 0)) {
            Matrix.transposeM(normalMatrix, 0, tempInvertMatrix, 0)
        } else {
            Matrix.setIdentityM(normalMatrix, 0)
        }

        GLES20.glUniformMatrix4fv(mvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(modelLoc, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(normalMatLoc, 1, false, normalMatrix, 0)
        GLES20.glUniform4f(colorTintLoc, r, g, b, alpha)
        GLES20.glUniform1i(materialTypeLoc, materialType)

        mesh.vertexBuffer.position(0)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.vertexBuffer)
        GLES20.glEnableVertexAttribArray(posLoc)

        mesh.normalBuffer.position(0)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, 0, mesh.normalBuffer)
        GLES20.glEnableVertexAttribArray(normLoc)

        mesh.colorBuffer.position(0)
        GLES20.glVertexAttribPointer(colorLoc, 4, GLES20.GL_FLOAT, false, 0, mesh.colorBuffer)
        GLES20.glEnableVertexAttribArray(colorLoc)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    /**
     * Converts touch (screenX, screenY) into either a 3D Entity Hitbox, Remote Player Hitbox, or Ground coordinate.
     */
    fun raycastTap(
        screenX: Float,
        screenY: Float,
        entities: List<WorldEntity>,
        remotes: List<Player>
    ): RaycastResult? {
        val inv = FloatArray(16)
        val w: Int
        val h: Int
        synchronized(matrixLock) {
            System.arraycopy(invVpMatrix, 0, inv, 0, 16)
            w = viewportWidth
            h = viewportHeight
        }
        if (w <= 0 || h <= 0) return null

        val ndcX = (2f * screenX / w.toFloat()) - 1f
        val ndcY = 1f - (2f * screenY / h.toFloat())

        val nearWorld = FloatArray(4)
        val farWorld = FloatArray(4)
        Matrix.multiplyMV(nearWorld, 0, inv, 0, floatArrayOf(ndcX, ndcY, -1f, 1f), 0)
        Matrix.multiplyMV(farWorld, 0, inv, 0, floatArrayOf(ndcX, ndcY, 1f, 1f), 0)
        if (nearWorld[3] == 0f || farWorld[3] == 0f) return null

        val ox = nearWorld[0] / nearWorld[3]
        val oy = nearWorld[1] / nearWorld[3]
        val oz = nearWorld[2] / nearWorld[3]
        val dx = (farWorld[0] / farWorld[3]) - ox
        val dy = (farWorld[1] / farWorld[3]) - oy
        val dz = (farWorld[2] / farWorld[3]) - oz

        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.0001f)
        val rx = dx / len
        val ry = dy / len
        val rz = dz / len

        // Check entity bounding spheres (center y = 1.2)
        var bestEntity: WorldEntity? = null
        var bestEntityT = Float.MAX_VALUE
        for (entity in entities) {
            if (entity.type == WorldEntityType.WILDERNESS_DITCH) continue
            val radius = when (entity.type) {
                WorldEntityType.DARK_KNIGHT_BOSS -> 1.85f
                WorldEntityType.BANK_BOOTH, WorldEntityType.GE_BOOTH, WorldEntityType.HOUSE_PORTAL -> 1.65f
                WorldEntityType.OAK_TREE, WorldEntityType.MAGIC_TREE -> 1.45f
                else -> 1.15f
            }
            val cy = if (entity.type == WorldEntityType.GROUND_LOOT) 0.45f else 1.2f
            val hitT = intersectRaySphere(ox, oy, oz, rx, ry, rz, entity.x, cy, entity.z, radius)
            if (hitT != null && hitT < bestEntityT) {
                bestEntityT = hitT
                bestEntity = entity
            }
        }

        // Check remote players
        var bestRemote: Player? = null
        var bestRemoteT = Float.MAX_VALUE
        for (remote in remotes) {
            val hitT = intersectRaySphere(ox, oy, oz, rx, ry, rz, remote.x, 1.0f, remote.y, 1.15f)
            if (hitT != null && hitT < bestRemoteT) {
                bestRemoteT = hitT
                bestRemote = remote
            }
        }

        if (bestRemote != null && bestRemoteT <= bestEntityT) {
            return RaycastResult.RemotePlayerHit(bestRemote)
        }
        if (bestEntity != null) {
            return RaycastResult.EntityHit(bestEntity)
        }

        // Fallback: intersect y = 0 ground plane
        if (abs(ry) < 0.0001f) return null
        val groundT = -oy / ry
        if (groundT <= 0f) return null
        val minZ = if (houseState.inHouse) -6.5f else -43f
        val maxZ = if (houseState.inHouse) 6.5f else 11.5f
        val minX = if (houseState.inHouse) -6.5f else -11.5f
        val maxX = if (houseState.inHouse) 6.5f else 11.5f
        val gx = (ox + groundT * rx).coerceIn(minX, maxX)
        val gz = (oz + groundT * rz).coerceIn(minZ, maxZ)
        return RaycastResult.GroundHit(gx, gz)
    }

    private fun intersectRaySphere(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, cy: Float, cz: Float,
        radius: Float
    ): Float? {
        val fx = ox - cx
        val fy = oy - cy
        val fz = oz - cz
        val b = 2f * (fx * dx + fy * dy + fz * dz)
        val c = fx * fx + fy * fy + fz * fz - radius * radius
        val disc = b * b - 4f * c
        if (disc < 0f) return null
        val t = (-b - sqrt(disc)) * 0.5f
        return if (t > 0f) t else null
    }

    fun projectWorldToScreen(worldX: Float, worldY: Float, worldZ: Float): ScreenProjection {
        val vp = FloatArray(16)
        val w: Int
        val h: Int
        synchronized(matrixLock) {
            System.arraycopy(vpMatrix, 0, vp, 0, 16)
            w = viewportWidth
            h = viewportHeight
        }
        val clip = FloatArray(4)
        Matrix.multiplyMV(clip, 0, vp, 0, floatArrayOf(worldX, worldY, worldZ, 1f), 0)
        if (clip[3] <= 0.01f) return ScreenProjection(0f, 0f, false)
        val ndcX = clip[0] / clip[3]
        val ndcY = clip[1] / clip[3]
        val sx = ((ndcX + 1f) * 0.5f) * w
        val sy = ((1f - ndcY) * 0.5f) * h
        return ScreenProjection(sx, sy, ndcX in -1.2f..1.2f && ndcY in -1.2f..1.2f)
    }
}
