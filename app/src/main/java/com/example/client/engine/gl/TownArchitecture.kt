package com.example.client.engine.gl

import android.opengl.Matrix
import kotlin.math.sin

/**
 * Modular medieval town architecture & environmental prop renderer matching
 * a classic low-poly fantasy village (cutaway stone bank, Tudor cottages with
 * pitched shingle roofs, market stall canopy, wooden post-and-rail fences,
 * anvil/crates/barrels, and tufted meadow foliage).
 */
internal class TownArchitecture(
    private val cubeMesh: MeshData,
    private val cylinderMesh: MeshData,
    private val coneMesh: MeshData,
    private val sphereMesh: MeshData,
    private val prismMesh: MeshData,
    private val boulderMesh: MeshData,
    private val grassTuftMesh: MeshData,
    private val modelMatrix: FloatArray,
    private val drawSubmitted: (MeshData, Float, Float, Float, Float, Int) -> Unit
) {
    fun drawTownBuildingsAndProps(elapsedTime: Float, isDarkMode: Boolean) {
        drawBankCutawayBuilding(elapsedTime)
        drawTudorCottage(x = -7.0f, z = -10.5f, width = 3.5f, depth = 2.6f, yaw = 14f, hasPorch = true, isDarkMode = isDarkMode)
        drawTudorCottage(x = 7.2f, z = -10.3f, width = 3.6f, depth = 2.7f, yaw = -12f, hasPorch = false, isDarkMode = isDarkMode)
        drawGothicStoneHall(x = 11.2f, z = -4.2f, yaw = -18f)
        drawMarketStall(x = -3.5f, z = 1.5f)
        drawWoodenFences()
        drawWroughtIronBoundaryFence()
        drawMeadowForegroundDetails()
    }

    private fun drawBankCutawayBuilding(elapsedTime: Float) {
        // Cutaway bank floor (checkerboard stone tiles, materialType = 10)
        drawBox(tx = -6.3f, ty = -0.22f, tz = -4.2f, sx = 6.2f, sy = 0.52f, sz = 4.8f, r = 1f, g = 1f, b = 1f, mat = 10)

        // Back (-Z), Left (-X), Front (+Z) & partial East (+X) ashlar stone walls
        val wallH = 2.35f
        val wallY = 1.17f
        drawBox(tx = -6.3f, ty = wallY, tz = -6.5f, sx = 6.4f, sy = wallH, sz = 0.42f, r = 1f, g = 1f, b = 1f, mat = 3)
        drawBox(tx = -9.3f, ty = wallY, tz = -4.2f, sx = 0.42f, sy = wallH, sz = 4.8f, r = 1f, g = 1f, b = 1f, mat = 3)
        drawBox(tx = -6.3f, ty = wallY, tz = -1.9f, sx = 6.4f, sy = wallH, sz = 0.42f, r = 1f, g = 1f, b = 1f, mat = 3)
        // East wall split into north/south segments for doorway opening at z = -4.0
        drawBox(tx = -3.2f, ty = wallY, tz = -5.55f, sx = 0.42f, sy = wallH, sz = 1.9f, r = 1f, g = 1f, b = 1f, mat = 3)
        drawBox(tx = -3.2f, ty = wallY, tz = -2.65f, sx = 0.42f, sy = wallH, sz = 1.5f, r = 1f, g = 1f, b = 1f, mat = 3)

        // Pair of round stone columns flanking doorway opening
        for (cz in listOf(-4.7f, -3.25f)) {
            drawCylinder(tx = -2.9f, ty = 1.25f, tz = cz, sx = 0.42f, sy = 2.5f, sz = 0.42f, r = 0.62f, g = 0.61f, b = 0.58f, mat = 3)
            drawBox(tx = -2.9f, ty = 2.55f, tz = cz, sx = 0.56f, sy = 0.16f, sz = 0.56f, r = 0.68f, g = 0.67f, b = 0.63f, mat = 3)
        }

        // Open heavy oak door swung inward + gold ring knockers
        drawRotatedBox(tx = -3.65f, ty = 1.0f, tz = -3.22f, sx = 0.95f, sy = 2.0f, sz = 0.12f, yaw = -28f, r = 0.46f, g = 0.30f, b = 0.14f, mat = 7)
        drawSphere(tx = -3.55f, ty = 1.02f, tz = -3.14f, sx = 0.14f, sy = 0.14f, sz = 0.14f, r = 0.92f, g = 0.76f, b = 0.18f)

        // Bank back-wall wooden cabinet shelves + books/ledgers
        drawBox(tx = -8.6f, ty = 1.15f, tz = -5.75f, sx = 0.7f, sy = 2.1f, sz = 1.1f, r = 0.45f, g = 0.30f, b = 0.16f, mat = 7)
        drawBox(tx = -8.2f, ty = 1.45f, tz = -5.75f, sx = 0.15f, sy = 0.25f, sz = 0.6f, r = 0.72f, g = 0.25f, b = 0.18f)
        drawBox(tx = -8.2f, ty = 0.95f, tz = -5.75f, sx = 0.18f, sy = 0.22f, sz = 0.5f, r = 0.78f, g = 0.68f, b = 0.32f)

        // Glowing Wall Torch inside bank wall
        drawBox(tx = -7.2f, ty = 1.85f, tz = -6.2f, sx = 0.12f, sy = 0.42f, sz = 0.12f, r = 0.25f, g = 0.18f, b = 0.12f)
        val flicker = 0.9f + 0.2f * sin(elapsedTime * 11f)
        drawSphere(tx = -7.2f, ty = 2.16f, tz = -6.2f, sx = 0.22f * flicker, sy = 0.32f * flicker, sz = 0.22f * flicker, r = 1.0f, g = 0.62f, b = 0.12f)

        // Window frames on back stone wall
        for (wx in listOf(-7.8f, -4.8f)) {
            drawBox(tx = wx, ty = 1.4f, tz = -6.5f, sx = 0.85f, sy = 0.85f, sz = 0.52f, r = 0.30f, g = 0.22f, b = 0.14f)
            drawBox(tx = wx, ty = 1.4f, tz = -6.5f, sx = 0.65f, sy = 0.65f, sz = 0.55f, r = 0.68f, g = 0.62f, b = 0.44f)
        }
    }

    private fun drawTudorCottage(
        x: Float,
        z: Float,
        width: Float,
        depth: Float,
        yaw: Float,
        hasPorch: Boolean,
        isDarkMode: Boolean
    ) {
        // Stone Ground Story (materialType = 3)
        drawRotatedBox(x, 0.9f, z, width, 1.8f, depth, yaw, 1f, 1f, 1f, 3)

        // Cream Tudor Plaster Upper Story (materialType = 9)
        drawRotatedBox(x, 2.55f, z, width * 1.04f, 1.55f, depth * 1.04f, yaw, 1f, 1f, 1f, 9)

        // Dark Oak Timber Beams (corner posts, waist sill & roof eave collar)
        val beamR = 0.25f
        val beamG = 0.17f
        val beamB = 0.11f
        drawRotatedBox(x, 1.78f, z, width * 1.07f, 0.14f, depth * 1.07f, yaw, beamR, beamG, beamB)
        drawRotatedBox(x, 3.30f, z, width * 1.07f, 0.14f, depth * 1.07f, yaw, beamR, beamG, beamB)
        // Corner vertical timbers on upper floor
        val rad = Math.toRadians(yaw.toDouble())
        val cosA = kotlin.math.cos(rad).toFloat()
        val sinA = kotlin.math.sin(rad).toFloat()
        val hw = width * 0.51f
        val hd = depth * 0.51f
        for (sxSign in listOf(-1f, 1f)) {
            for (szSign in listOf(-1f, 1f)) {
                val lx = sxSign * hw
                val lz = szSign * hd
                val wx = x + lx * cosA + lz * sinA
                val wz = z - lx * sinA + lz * cosA
                drawRotatedBox(wx, 2.55f, wz, 0.16f, 1.58f, 0.16f, yaw, beamR, beamG, beamB)
            }
        }
        // Center Tudor vertical & leaded window mullions facing south
        val frontX = x + (hd + 0.05f) * sinA
        val frontZ = z + (hd + 0.05f) * cosA
        drawRotatedBox(frontX, 2.55f, frontZ, 0.14f, 1.55f, 0.12f, yaw, beamR, beamG, beamB)
        // Heavy oak front door
        drawRotatedBox(frontX, 0.72f, frontZ, 0.78f, 1.42f, 0.14f, yaw, 0.42f, 0.28f, 0.14f, 7)

        // Pitched Shingle Gable Roof (materialType = 8)
        drawRotatedPrism(x, 4.18f, z, width * 1.18f, 1.72f, depth * 1.16f, yaw, 1f, 1f, 1f, if (isDarkMode) 5 else 8)

        if (hasPorch) {
            val porchX = x + (hd + 0.62f) * sinA + 0.9f * cosA
            val porchZ = z + (hd + 0.62f) * cosA - 0.9f * sinA
            drawRotatedPrism(porchX, 1.75f, porchZ, 1.55f, 0.65f, 1.25f, yaw, 1f, 1f, 1f, 8)
            drawCylinder(porchX - 0.55f, 0.75f, porchZ + 0.45f, 0.12f, 1.5f, 0.12f, beamR, beamG, beamB)
            drawCylinder(porchX + 0.55f, 0.75f, porchZ + 0.45f, 0.12f, 1.5f, 0.12f, beamR, beamG, beamB)
            // Workshop Anvil & Wooden Barrel near porch
            drawBox(porchX + 0.85f, 0.28f, porchZ + 0.45f, 0.62f, 0.52f, 0.36f, 0.25f, 0.27f, 0.30f, 5)
            drawCylinder(porchX - 0.85f, 0.36f, porchZ + 0.30f, 0.48f, 0.72f, 0.48f, 0.46f, 0.31f, 0.17f, 7)
        }
    }

    private fun drawGothicStoneHall(x: Float, z: Float, yaw: Float) {
        drawRotatedBox(x, 1.35f, z, 3.6f, 2.7f, 4.2f, yaw, 1f, 1f, 1f, 3)
        drawRotatedPrism(x, 3.55f, z, 4.0f, 1.75f, 4.6f, yaw, 1f, 1f, 1f, 8)
        // Arched dark window trim facing courtyard
        val rad = Math.toRadians(yaw.toDouble())
        val wx = x - 1.82f * kotlin.math.cos(rad).toFloat()
        val wz = z + 1.82f * kotlin.math.sin(rad).toFloat()
        drawRotatedBox(wx, 1.45f, wz, 0.16f, 1.15f, 0.68f, yaw, 0.16f, 0.15f, 0.18f)
    }

    private fun drawMarketStall(x: Float, z: Float) {
        // Wooden table & display counter placed cleanly behind Shopkeeper NPC
        val sx = x - 1.25f
        val sz = z - 0.90f
        drawBox(sx, 0.52f, sz, 1.95f, 0.16f, 1.15f, 0.46f, 0.32f, 0.18f, 7)
        for (ox in listOf(-0.85f, 0.85f)) {
            for (oz in listOf(-0.48f, 0.48f)) {
                drawCylinder(sx + ox, 0.98f, sz + oz, 0.10f, 1.96f, 0.10f, 0.40f, 0.26f, 0.14f)
            }
        }
        // Draped cream canvas canopy tent roof
        drawRotatedPrism(sx, 2.18f, sz, 2.25f, 0.78f, 1.45f, 12f, 0.88f, 0.84f, 0.74f, 5)

        // Clay pottery jars & golden produce on table
        drawCylinder(sx - 0.55f, 0.76f, sz + 0.12f, 0.28f, 0.32f, 0.28f, 0.58f, 0.54f, 0.22f)
        drawCylinder(sx + 0.15f, 0.80f, sz - 0.05f, 0.34f, 0.40f, 0.34f, 0.48f, 0.45f, 0.18f)
        drawSphere(sx + 0.62f, 0.72f, sz + 0.18f, 0.26f, 0.22f, 0.26f, 0.88f, 0.74f, 0.20f)

        // Stacked wooden crates beside market stall (clear of Shopkeeper standing spot)
        drawBox(sx - 1.45f, 0.35f, sz + 0.25f, 0.68f, 0.70f, 0.68f, 1f, 1f, 1f, 7)
        drawBox(sx - 1.95f, 0.30f, sz - 0.35f, 0.60f, 0.60f, 0.60f, 1f, 1f, 1f, 7)
    }

    private fun drawWoodenFences() {
        val woodR = 0.43f
        val woodG = 0.29f
        val woodB = 0.15f
        // Front-left meadow wooden fence angling along the dirt road
        val segments = listOf(
            Triple(-7.2f, 3.6f, 18f),
            Triple(-5.4f, 3.0f, 18f),
            Triple(-3.6f, 2.4f, 18f),
            Triple(-2.7f, -0.5f, 88f),
            Triple(-2.7f, -2.1f, 88f)
        )
        segments.forEach { (fx, fz, fyaw) ->
            val rad = Math.toRadians(fyaw.toDouble())
            val cosA = kotlin.math.cos(rad).toFloat()
            val sinA = kotlin.math.sin(rad).toFloat()
            drawCylinder(fx - 0.75f * cosA, 0.46f, fz + 0.75f * sinA, 0.14f, 0.92f, 0.14f, woodR, woodG, woodB, 7)
            drawCylinder(fx + 0.75f * cosA, 0.46f, fz - 0.75f * sinA, 0.14f, 0.92f, 0.14f, woodR, woodG, woodB, 7)
            drawRotatedBox(fx, 0.72f, fz, 1.7f, 0.11f, 0.08f, fyaw, woodR * 1.1f, woodG * 1.1f, woodB * 1.1f, 7)
            drawRotatedBox(fx, 0.40f, fz, 1.7f, 0.11f, 0.08f, fyaw, woodR * 1.1f, woodG * 1.1f, woodB * 1.1f, 7)
        }
    }

    private fun drawWroughtIronBoundaryFence() {
        for (iz in -6..2 step 1) {
            drawCylinder(-11.4f, 0.85f, iz.toFloat(), 0.08f, 1.7f, 0.08f, 0.16f, 0.17f, 0.19f)
            drawCone(-11.4f, 1.82f, iz.toFloat(), 0.12f, 0.26f, 0.12f, 0.16f, 0.17f, 0.19f)
        }
        drawBox(-11.4f, 1.35f, -2.0f, 0.06f, 0.08f, 8.5f, 0.16f, 0.17f, 0.19f)
        drawBox(-11.4f, 0.45f, -2.0f, 0.06f, 0.08f, 8.5f, 0.16f, 0.17f, 0.19f)
    }

    private fun drawMeadowForegroundDetails() {
        // Foreground faceted grey boulder cluster matching reference screenshot foreground
        drawBoulder(tx = 1.6f, ty = 0.44f, tz = 4.9f, sx = 1.25f, sy = 1.05f, sz = 1.15f, r = 0.48f, g = 0.50f, b = 0.52f)
        drawBoulder(tx = 0.65f, ty = 0.24f, tz = 4.65f, sx = 0.58f, sy = 0.48f, sz = 0.52f, r = 0.42f, g = 0.44f, b = 0.46f)
        drawBoulder(tx = 2.35f, ty = 0.20f, tz = 5.45f, sx = 0.44f, sy = 0.36f, sz = 0.42f, r = 0.44f, g = 0.46f, b = 0.48f)

        // 3D Grass Blade Tufts scattered around trees, boulders, fences, and pond shore
        val tufts = listOf(
            -6.8f to 3.9f, -5.0f to 3.4f, -3.4f to 2.8f,
            1.1f to 5.4f, 2.2f to 4.3f, 2.7f to 5.1f, 3.6f to 4.0f,
            4.8f to 5.4f, 5.2f to 6.8f, -4.1f to 5.9f, -5.0f to 5.1f,
            7.2f to 2.2f, 7.6f to 3.4f, 8.2f to 1.2f, 3.8f to -0.8f
        )
        tufts.forEach { (gx, gz) ->
            drawGrassTuft(tx = gx, tz = gz, scale = 0.85f)
        }
    }

    private fun drawBox(tx: Float, ty: Float, tz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, mat: Int = 0) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawSubmitted(cubeMesh, r, g, b, 1f, mat)
    }

    private fun drawRotatedBox(tx: Float, ty: Float, tz: Float, sx: Float, sy: Float, sz: Float, yaw: Float, r: Float, g: Float, b: Float, mat: Int = 0) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        if (yaw != 0f) Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawSubmitted(cubeMesh, r, g, b, 1f, mat)
    }

    private fun drawRotatedPrism(tx: Float, ty: Float, tz: Float, sx: Float, sy: Float, sz: Float, yaw: Float, r: Float, g: Float, b: Float, mat: Int = 0) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        if (yaw != 0f) Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawSubmitted(prismMesh, r, g, b, 1f, mat)
    }

    private fun drawCylinder(tx: Float, ty: Float, tz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, mat: Int = 0) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawSubmitted(cylinderMesh, r, g, b, 1f, mat)
    }

    private fun drawCone(tx: Float, ty: Float, tz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, mat: Int = 0) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawSubmitted(coneMesh, r, g, b, 1f, mat)
    }

    private fun drawSphere(tx: Float, ty: Float, tz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float, mat: Int = 0) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawSubmitted(sphereMesh, r, g, b, 1f, mat)
    }

    private fun drawBoulder(tx: Float, ty: Float, tz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawSubmitted(boulderMesh, r, g, b, 1f, 5)
    }

    private fun drawGrassTuft(tx: Float, tz: Float, scale: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, 0f, tz)
        Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        drawSubmitted(grassTuftMesh, 0.39f, 0.49f, 0.14f, 1f, 5)
    }
}
