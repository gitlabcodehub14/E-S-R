package com.example.client.engine.gl

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MeshData(
    val vertexBuffer: FloatBuffer,
    val normalBuffer: FloatBuffer,
    val colorBuffer: FloatBuffer,
    val vertexCount: Int
)

object MeshBuilder {
    private fun buildMesh(
        vertices: FloatArray,
        normals: FloatArray,
        r: Float = 1f,
        g: Float = 1f,
        b: Float = 1f,
        a: Float = 1f
    ): MeshData {
        val count = vertices.size / 3
        val colors = FloatArray(count * 4) { i ->
            when (i % 4) {
                0 -> r
                1 -> g
                2 -> b
                else -> a
            }
        }
        return MeshData(
            ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(vertices); position(0) },
            ByteBuffer.allocateDirect(normals.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(normals); position(0) },
            ByteBuffer.allocateDirect(colors.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(colors); position(0) },
            count
        )
    }

    private fun computeFaceNormal(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float
    ): Triple<Float, Float, Float> {
        val ux = bx - ax
        val uy = by - ay
        val uz = bz - az
        val vx = cx - ax
        val vy = cy - ay
        val vz = cz - az
        val nx = uy * vz - uz * vy
        val ny = uz * vx - ux * vz
        val nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        return Triple(nx / len, ny / len, nz / len)
    }

    private fun appendFlatTriangle(
        verts: MutableList<Float>,
        norms: MutableList<Float>,
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float
    ) {
        val (nx, ny, nz) = computeFaceNormal(ax, ay, az, bx, by, bz, cx, cy, cz)
        verts.addAll(listOf(ax, ay, az, bx, by, bz, cx, cy, cz))
        norms.addAll(listOf(nx, ny, nz, nx, ny, nz, nx, ny, nz))
    }

    fun createCube(size: Float = 1f, r: Float = 1f, g: Float = 1f, b: Float = 1f): MeshData {
        val hs = size / 2f
        val vertices = floatArrayOf(
            // Front (+Z)
            -hs, -hs, hs,  hs, -hs, hs,  hs,  hs, hs,
            -hs, -hs, hs,  hs,  hs, hs, -hs,  hs, hs,
            // Back (-Z)
            -hs, -hs, -hs, -hs,  hs, -hs,  hs,  hs, -hs,
            -hs, -hs, -hs,  hs,  hs, -hs,  hs, -hs, -hs,
            // Left (-X)
            -hs, -hs, -hs, -hs, -hs,  hs, -hs,  hs,  hs,
            -hs, -hs, -hs, -hs,  hs,  hs, -hs,  hs, -hs,
            // Right (+X)
             hs, -hs, -hs,  hs,  hs, -hs,  hs,  hs,  hs,
             hs, -hs, -hs,  hs,  hs,  hs,  hs, -hs,  hs,
            // Top (+Y)
            -hs,  hs, -hs, -hs,  hs,  hs,  hs,  hs,  hs,
            -hs,  hs, -hs,  hs,  hs,  hs,  hs,  hs, -hs,
            // Bottom (-Y)
            -hs, -hs, -hs,  hs, -hs, -hs,  hs, -hs,  hs,
            -hs, -hs, -hs,  hs, -hs,  hs, -hs, -hs,  hs
        )

        val normals = floatArrayOf(
            0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,
            0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f,
            -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f,
             1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,
            0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f,
            0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f
        )

        return buildMesh(vertices, normals, r, g, b)
    }

    /**
     * Creates a pitched roof triangular prism centered around origin with ridge along the Z-axis.
     */
    fun createTriangularPrism(width: Float = 1f, height: Float = 1f, depth: Float = 1f): MeshData {
        val hw = width * 0.5f
        val hh = height * 0.5f
        val hd = depth * 0.5f
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()

        // Front gable (+Z)
        appendFlatTriangle(verts, norms, -hw, -hh, hd, hw, -hh, hd, 0f, hh, hd)
        // Back gable (-Z)
        appendFlatTriangle(verts, norms, hw, -hh, -hd, -hw, -hh, -hd, 0f, hh, -hd)
        // Left pitched slope (-X)
        appendFlatTriangle(verts, norms, -hw, -hh, -hd, -hw, -hh, hd, 0f, hh, hd)
        appendFlatTriangle(verts, norms, -hw, -hh, -hd, 0f, hh, hd, 0f, hh, -hd)
        // Right pitched slope (+X)
        appendFlatTriangle(verts, norms, hw, -hh, hd, hw, -hh, -hd, 0f, hh, -hd)
        appendFlatTriangle(verts, norms, hw, -hh, hd, 0f, hh, -hd, 0f, hh, hd)
        // Bottom cap
        appendFlatTriangle(verts, norms, -hw, -hh, -hd, hw, -hh, -hd, hw, -hh, hd)
        appendFlatTriangle(verts, norms, -hw, -hh, -hd, hw, -hh, hd, -hw, -hh, hd)

        return buildMesh(verts.toFloatArray(), norms.toFloatArray())
    }

    /**
     * Low-poly flat-shaded asymmetric boulder mesh matching classic RPG rock clusters.
     */
    fun createFacetedBoulder(radius: Float = 0.5f): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        val stacks = 4
        val slices = 7

        fun boulderPoint(i: Int, j: Int): Triple<Float, Float, Float> {
            val phi = (Math.PI * i / stacks - Math.PI / 2.0).toFloat()
            val theta = (2.0 * Math.PI * j / slices).toFloat()
            val jitter = if (i == 0 || i == stacks) 1f else {
                0.78f + 0.34f * (((i * 19 + j * 31) % 7) / 6f)
            }
            val squashY = if (phi < 0f) 0.72f else 0.96f
            return Triple(
                cos(phi) * cos(theta) * radius * jitter,
                sin(phi) * radius * squashY * jitter,
                cos(phi) * sin(theta) * radius * jitter
            )
        }

        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val p00 = boulderPoint(i, j)
                val p10 = boulderPoint(i + 1, j)
                val p11 = boulderPoint(i + 1, (j + 1) % slices)
                val p01 = boulderPoint(i, (j + 1) % slices)
                appendFlatTriangle(
                    verts, norms,
                    p00.first, p00.second, p00.third,
                    p10.first, p10.second, p10.third,
                    p11.first, p11.second, p11.third
                )
                appendFlatTriangle(
                    verts, norms,
                    p00.first, p00.second, p00.third,
                    p11.first, p11.second, p11.third,
                    p01.first, p01.second, p01.third
                )
            }
        }
        return buildMesh(verts.toFloatArray(), norms.toFloatArray())
    }

    /**
     * Crossed 3D meadow grass blade tuft for shoreline/fence/tree detail.
     */
    fun createCrossGrassTuft(width: Float = 0.5f, height: Float = 0.45f): MeshData {
        val hw = width * 0.5f
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()

        // Two crossed tapered blade triangles/quads in X and Z diagonals
        appendFlatTriangle(verts, norms, -hw, 0f, -hw * 0.4f, hw, 0f, hw * 0.4f, 0f, height, 0f)
        appendFlatTriangle(verts, norms, hw, 0f, hw * 0.4f, -hw, 0f, -hw * 0.4f, 0f, height, 0f)
        appendFlatTriangle(verts, norms, -hw * 0.4f, 0f, hw, hw * 0.4f, 0f, -hw, -0.08f, height * 0.88f, 0.06f)
        appendFlatTriangle(verts, norms, hw * 0.4f, 0f, -hw, -hw * 0.4f, 0f, hw, -0.08f, height * 0.88f, 0.06f)
        appendFlatTriangle(verts, norms, -hw * 0.3f, 0f, 0f, hw * 0.3f, 0f, 0f, 0.10f, height * 0.72f, 0.08f)

        return buildMesh(verts.toFloatArray(), norms.toFloatArray())
    }

    fun createCylinder(segments: Int = 12, radius: Float = 0.5f, height: Float = 1.0f): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        val halfH = height / 2f

        for (i in 0 until segments) {
            val a0 = (2.0 * Math.PI * i / segments).toFloat()
            val a1 = (2.0 * Math.PI * (i + 1) / segments).toFloat()
            val x0 = cos(a0) * radius
            val z0 = sin(a0) * radius
            val x1 = cos(a1) * radius
            val z1 = sin(a1) * radius

            val nx0 = cos(a0)
            val nz0 = sin(a0)
            val nx1 = cos(a1)
            val nz1 = sin(a1)

            // Side quad (2 triangles)
            verts.addAll(listOf(x0, -halfH, z0, x1, -halfH, z1, x1, halfH, z1))
            norms.addAll(listOf(nx0, 0f, nz0, nx1, 0f, nz1, nx1, 0f, nz1))

            verts.addAll(listOf(x0, -halfH, z0, x1, halfH, z1, x0, halfH, z0))
            norms.addAll(listOf(nx0, 0f, nz0, nx1, 0f, nz1, nx0, 0f, nz0))

            // Top cap
            verts.addAll(listOf(0f, halfH, 0f, x0, halfH, z0, x1, halfH, z1))
            norms.addAll(listOf(0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f))

            // Bottom cap
            verts.addAll(listOf(0f, -halfH, 0f, x1, -halfH, z1, x0, -halfH, z0))
            norms.addAll(listOf(0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f))
        }
        return buildMesh(verts.toFloatArray(), norms.toFloatArray())
    }

    fun createCone(segments: Int = 12, radius: Float = 0.5f, height: Float = 1.0f): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        val halfH = height / 2f
        val slopeY = radius / height

        for (i in 0 until segments) {
            val a0 = (2.0 * Math.PI * i / segments).toFloat()
            val a1 = (2.0 * Math.PI * (i + 1) / segments).toFloat()
            val aMid = (a0 + a1) * 0.5f

            val x0 = cos(a0) * radius
            val z0 = sin(a0) * radius
            val x1 = cos(a1) * radius
            val z1 = sin(a1) * radius

            fun normVec(angle: Float): Triple<Float, Float, Float> {
                val nx = cos(angle)
                val nz = sin(angle)
                val len = sqrt(nx * nx + slopeY * slopeY + nz * nz)
                return Triple(nx / len, slopeY / len, nz / len)
            }

            val n0 = normVec(a0)
            val n1 = normVec(a1)
            val nMid = normVec(aMid)

            // Side triangle
            verts.addAll(listOf(0f, halfH, 0f, x1, -halfH, z1, x0, -halfH, z0))
            norms.addAll(listOf(nMid.first, nMid.second, nMid.third, n1.first, n1.second, n1.third, n0.first, n0.second, n0.third))

            // Base cap
            verts.addAll(listOf(0f, -halfH, 0f, x0, -halfH, z0, x1, -halfH, z1))
            norms.addAll(listOf(0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f))
        }
        return buildMesh(verts.toFloatArray(), norms.toFloatArray())
    }

    fun createSphere(stacks: Int = 6, slices: Int = 10, radius: Float = 0.5f): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()

        for (i in 0 until stacks) {
            val phi0 = (Math.PI * i / stacks - Math.PI / 2.0).toFloat()
            val phi1 = (Math.PI * (i + 1) / stacks - Math.PI / 2.0).toFloat()

            for (j in 0 until slices) {
                val theta0 = (2.0 * Math.PI * j / slices).toFloat()
                val theta1 = (2.0 * Math.PI * (j + 1) / slices).toFloat()

                fun point(phi: Float, theta: Float): Triple<Float, Float, Float> {
                    val x = cos(phi) * cos(theta)
                    val y = sin(phi)
                    val z = cos(phi) * sin(theta)
                    return Triple(x, y, z)
                }

                val p00 = point(phi0, theta0)
                val p10 = point(phi1, theta0)
                val p11 = point(phi1, theta1)
                val p01 = point(phi0, theta1)

                verts.addAll(listOf(
                    p00.first * radius, p00.second * radius, p00.third * radius,
                    p10.first * radius, p10.second * radius, p10.third * radius,
                    p11.first * radius, p11.second * radius, p11.third * radius,

                    p00.first * radius, p00.second * radius, p00.third * radius,
                    p11.first * radius, p11.second * radius, p11.third * radius,
                    p01.first * radius, p01.second * radius, p01.third * radius
                ))
                norms.addAll(listOf(
                    p00.first, p00.second, p00.third,
                    p10.first, p10.second, p10.third,
                    p11.first, p11.second, p11.third,

                    p00.first, p00.second, p00.third,
                    p11.first, p11.second, p11.third,
                    p01.first, p01.second, p01.third
                ))
            }
        }
        return buildMesh(verts.toFloatArray(), norms.toFloatArray())
    }

    fun createDisc(segments: Int = 16, radius: Float = 0.5f): MeshData {
        val verts = ArrayList<Float>()
        val norms = ArrayList<Float>()
        for (i in 0 until segments) {
            val a0 = (2.0 * Math.PI * i / segments).toFloat()
            val a1 = (2.0 * Math.PI * (i + 1) / segments).toFloat()
            verts.addAll(listOf(
                0f, 0f, 0f,
                cos(a1) * radius, 0f, sin(a1) * radius,
                cos(a0) * radius, 0f, sin(a0) * radius
            ))
            norms.addAll(listOf(0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f))
        }
        return buildMesh(verts.toFloatArray(), norms.toFloatArray())
    }
}
