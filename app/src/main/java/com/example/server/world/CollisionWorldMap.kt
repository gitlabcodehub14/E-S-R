package com.example.server.world

import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Authoritative Server-Side 2D Tile Collision Grid + BFS/A* Pathfinding Engine.
 * Mirrors Eldergen's server-side tile clipping & route calculation.
 */
class CollisionWorldMap {
    private val minX = -12
    private val maxX = 12
    private val minZ = -44
    private val maxZ = 12

    private val width = maxX - minX + 1
    private val height = maxZ - minZ + 1
    private val walkableGrid = Array(width) { BooleanArray(height) { true } }

    init {
        buildMainWorldCollision()
    }

    private fun buildMainWorldCollision() {
        // Castle gatehouse curtain walls at z = -12, leaving open archway at x in -1..1
        for (x in minX..maxX) {
            if (abs(x) >= 2) {
                setTileWalkable(x, -12, false)
            }
        }
        // Courtyard perimeter walls enclosing boss arena (z in -26..-13)
        for (z in -26..-13) {
            setTileWalkable(-10, z, false)
            setTileWalkable(-11, z, false)
            setTileWalkable(10, z, false)
            setTileWalkable(11, z, false)
        }
        // Water stream along east bank (x in 9..11, z in -10..10)
        for (z in -10..10) {
            setTileWalkable(10, z, false)
        }
    }

    fun setTileWalkable(worldX: Int, worldZ: Int, walkable: Boolean) {
        val gx = worldX - minX
        val gz = worldZ - minZ
        if (gx in 0 until width && gz in 0 until height) {
            walkableGrid[gx][gz] = walkable
        }
    }

    fun isWalkable(worldX: Int, worldZ: Int, inHouse: Boolean): Boolean {
        if (inHouse) {
            return worldX in -6..6 && worldZ in -6..6
        }
        val gx = worldX - minX
        val gz = worldZ - minZ
        if (gx !in 0 until width || gz !in 0 until height) return false
        return walkableGrid[gx][gz]
    }

    /**
     * Computes a collision-aware path from (startX, startZ) to (goalX, goalZ)
     * using server-side BFS fallback + A* search.
     */
    fun findPath(
        startX: Float,
        startZ: Float,
        goalX: Float,
        goalZ: Float,
        inHouse: Boolean
    ): List<Pair<Float, Float>> {
        if (inHouse) {
            return listOf(goalX.coerceIn(-6.2f, 6.2f) to goalZ.coerceIn(-6.2f, 6.2f))
        }

        val sx = startX.roundToInt().coerceIn(minX, maxX)
        val sz = startZ.roundToInt().coerceIn(minZ, maxZ)
        var tx = goalX.roundToInt().coerceIn(minX, maxX)
        var tz = goalZ.roundToInt().coerceIn(minZ, maxZ)

        // If tapped directly onto a clipped wall/river tile, use BFS to snap to closest walkable tile
        if (!isWalkable(tx, tz, false)) {
            val snapped = findNearestWalkableBfs(tx, tz)
            if (snapped != null) {
                tx = snapped.first
                tz = snapped.second
            }
        }

        if (sx == tx && sz == tz) {
            return listOf(goalX.coerceIn(-11.5f, 11.5f) to goalZ.coerceIn(-43f, 11.5f))
        }

        val openSet = PriorityQueue<TileNode>()
        val closedSet = HashSet<Pair<Int, Int>>()
        val bestCost = HashMap<Pair<Int, Int>, Float>()

        val startKey = sx to sz
        openSet.add(TileNode(sx, sz, 0f, heuristic(sx, sz, tx, tz), null))
        bestCost[startKey] = 0f

        val dirs = arrayOf(
            0 to 1, 1 to 0, 0 to -1, -1 to 0,
            1 to 1, -1 to 1, 1 to -1, -1 to -1
        )

        var goalNode: TileNode? = null
        var iterations = 0
        while (openSet.isNotEmpty() && iterations < 1800) {
            iterations++
            val current = openSet.poll() ?: break
            if (current.x == tx && current.z == tz) {
                goalNode = current
                break
            }
            val cKey = current.x to current.z
            if (!closedSet.add(cKey)) continue

            for ((dx, dz) in dirs) {
                val nx = current.x + dx
                val nz = current.z + dz
                if (!isWalkable(nx, nz, false)) continue
                // Prevent diagonal corner cutting through walls
                if (dx != 0 && dz != 0) {
                    if (!isWalkable(current.x + dx, current.z, false) ||
                        !isWalkable(current.x, current.z + dz, false)
                    ) continue
                }

                val nKey = nx to nz
                if (closedSet.contains(nKey)) continue

                val stepCost = if (dx != 0 && dz != 0) 1.414f else 1.0f
                val g = current.g + stepCost
                val prevBest = bestCost[nKey]
                if (prevBest == null || g < prevBest) {
                    bestCost[nKey] = g
                    openSet.add(TileNode(nx, nz, g, heuristic(nx, nz, tx, tz), current))
                }
            }
        }

        if (goalNode == null) {
            return listOf(goalX.coerceIn(-11.5f, 11.5f) to goalZ.coerceIn(-43f, 11.5f))
        }

        val waypoints = mutableListOf<Pair<Float, Float>>()
        var curr: TileNode? = goalNode
        while (curr != null) {
            waypoints.add(curr.x.toFloat() to curr.z.toFloat())
            curr = curr.parent
        }
        waypoints.reverse()
        // Drop starting tile and refine final sub-tile coordinate if walkable
        if (waypoints.size > 1) waypoints.removeAt(0)
        if (waypoints.isNotEmpty() && isWalkable(goalX.roundToInt(), goalZ.roundToInt(), false)) {
            waypoints[waypoints.lastIndex] = goalX.coerceIn(-11.5f, 11.5f) to goalZ.coerceIn(-43f, 11.5f)
        }
        return waypoints
    }

    private fun findNearestWalkableBfs(originX: Int, originZ: Int): Pair<Int, Int>? {
        val queue = ArrayDeque<Pair<Int, Int>>()
        val visited = HashSet<Pair<Int, Int>>()
        queue.add(originX to originZ)
        visited.add(originX to originZ)
        val dirs = arrayOf(0 to 1, 1 to 0, 0 to -1, -1 to 0)

        while (queue.isNotEmpty()) {
            val (cx, cz) = queue.removeFirst()
            if (isWalkable(cx, cz, false)) return cx to cz
            for ((dx, dz) in dirs) {
                val nx = (cx + dx).coerceIn(minX, maxX)
                val nz = (cz + dz).coerceIn(minZ, maxZ)
                val key = nx to nz
                if (visited.add(key)) queue.add(key)
            }
        }
        return null
    }

    private fun heuristic(x1: Int, z1: Int, x2: Int, z2: Int): Float {
        val dx = (x1 - x2).toFloat()
        val dz = (z1 - z2).toFloat()
        return sqrt(dx * dx + dz * dz)
    }

    private data class TileNode(
        val x: Int,
        val z: Int,
        val g: Float,
        val h: Float,
        val parent: TileNode?
    ) : Comparable<TileNode> {
        override fun compareTo(other: TileNode): Int = (g + h).compareTo(other.g + other.h)
    }
}
