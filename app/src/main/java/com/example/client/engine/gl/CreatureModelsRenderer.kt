package com.example.client.engine.gl

import android.opengl.Matrix
import com.example.server.model.WorldEntityType
import kotlin.math.abs
import kotlin.math.sin

/**
 * Renders articulated 3D creature and monster models across Eldergen biomes:
 * Briar Goblins, Ashen Skeletons, Moss Giants, Obsidian Gargoyles, Shadow Wyverns, and Crimson Drakes.
 */
internal class CreatureModelsRenderer(
    private val cubeMesh: MeshData,
    private val cylinderMesh: MeshData,
    private val coneMesh: MeshData,
    private val sphereMesh: MeshData,
    private val discMesh: MeshData,
    private val prismMesh: MeshData,
    private val boulderMesh: MeshData,
    private val modelMatrix: FloatArray,
    private val drawSubmitted: (MeshData, Float, Float, Float, Float, Int) -> Unit
) {
    fun drawMonster(type: WorldEntityType, x: Float, z: Float, elapsedTime: Float, isSelectedTarget: Boolean) {
        if (isSelectedTarget) {
            val pulse = 0.92f + 0.14f * sin(elapsedTime * 7f)
            val radius = when (type) {
                WorldEntityType.CRIMSON_DRAKE, WorldEntityType.DARK_KNIGHT_BOSS -> 2.15f
                WorldEntityType.SHADOW_WYVERN, WorldEntityType.MOSS_GIANT -> 1.75f
                else -> 1.35f
            }
            drawPart(discMesh, x, 0.03f, z, 0f, 0f, radius * pulse, 1f, radius * pulse, 1.0f, 0.84f, 0.18f, 0.70f)
        }

        when (type) {
            WorldEntityType.BRIAR_GOBLIN -> drawBriarGoblin(x, z, elapsedTime)
            WorldEntityType.ASHEN_SKELETON -> drawAshenSkeleton(x, z, elapsedTime)
            WorldEntityType.MOSS_GIANT -> drawMossGiant(x, z, elapsedTime)
            WorldEntityType.OBSIDIAN_GARGOYLE -> drawObsidianGargoyle(x, z, elapsedTime)
            WorldEntityType.SHADOW_WYVERN -> drawWingedDrake(x, z, elapsedTime, isCrimson = false)
            WorldEntityType.CRIMSON_DRAKE -> drawWingedDrake(x, z, elapsedTime, isCrimson = true)
            else -> Unit
        }
    }

    private fun drawBriarGoblin(x: Float, z: Float, elapsedTime: Float) {
        val bob = abs(sin(elapsedTime * 3.2f)) * 0.05f
        drawPart(discMesh, x, 0.02f, z, 0f, 0f, 0.85f, 1f, 0.85f, 0.08f, 0.09f, 0.06f)
        // Compact green legs & brown wrap tunic
        drawPart(cylinderMesh, x - 0.12f, 0.30f, z, 0f, 0f, 0.18f, 0.58f, 0.18f, 0.34f, 0.56f, 0.22f)
        drawPart(cylinderMesh, x + 0.12f, 0.30f, z, 0f, 0f, 0.18f, 0.58f, 0.18f, 0.34f, 0.56f, 0.22f)
        drawPart(cubeMesh, x, 0.72f + bob, z, 0f, 0f, 0.44f, 0.48f, 0.30f, 0.45f, 0.31f, 0.16f, mat = 7)
        // Big head + pointed goblin ears + spiked wood club
        drawPart(sphereMesh, x, 1.12f + bob, z, 0f, 0f, 0.38f, 0.36f, 0.38f, 0.38f, 0.64f, 0.24f)
        drawPart(coneMesh, x - 0.24f, 1.16f + bob, z, 0f, 58f, 0.14f, 0.26f, 0.14f, 0.38f, 0.64f, 0.24f)
        drawPart(coneMesh, x + 0.24f, 1.16f + bob, z, 0f, -58f, 0.14f, 0.26f, 0.14f, 0.38f, 0.64f, 0.24f)
        drawPart(cylinderMesh, x + 0.34f, 0.82f + bob, z + 0.16f, 35f, 0f, 0.12f, 0.65f, 0.12f, 0.44f, 0.28f, 0.14f, mat = 5)
    }

    private fun drawAshenSkeleton(x: Float, z: Float, elapsedTime: Float) {
        val bob = abs(sin(elapsedTime * 2.4f)) * 0.04f
        drawPart(discMesh, x, 0.02f, z, 0f, 0f, 0.95f, 1f, 0.95f, 0.08f, 0.09f, 0.06f)
        val boneR = 0.88f
        val boneG = 0.87f
        val boneB = 0.82f
        drawPart(cylinderMesh, x - 0.15f, 0.38f, z, 0f, 0f, 0.14f, 0.76f, 0.14f, boneR, boneG, boneB)
        drawPart(cylinderMesh, x + 0.15f, 0.38f, z, 0f, 0f, 0.14f, 0.76f, 0.14f, boneR, boneG, boneB)
        // Ribcage slats
        drawPart(cylinderMesh, x, 1.08f + bob, z, 0f, 0f, 0.14f, 0.68f, 0.14f, boneR, boneG, boneB)
        drawPart(cubeMesh, x, 1.16f + bob, z, 0f, 0f, 0.46f, 0.12f, 0.26f, boneR, boneG, boneB)
        drawPart(cubeMesh, x, 0.98f + bob, z, 0f, 0f, 0.42f, 0.10f, 0.24f, boneR, boneG, boneB)
        // Skull & glowing ember eyes
        drawPart(sphereMesh, x, 1.56f + bob, z, 0f, 0f, 0.40f, 0.42f, 0.40f, boneR, boneG, boneB)
        drawPart(sphereMesh, x - 0.09f, 1.58f + bob, z + 0.16f, 0f, 0f, 0.08f, 0.08f, 0.08f, 1.0f, 0.35f, 0.10f)
        drawPart(sphereMesh, x + 0.09f, 1.58f + bob, z + 0.16f, 0f, 0f, 0.08f, 0.08f, 0.08f, 1.0f, 0.35f, 0.10f)
        // Ashen Scimitar & Buckler
        drawPart(cubeMesh, x + 0.38f, 1.05f + bob, z + 0.24f, 40f, 0f, 0.08f, 0.72f, 0.06f, 0.64f, 0.70f, 0.76f)
        drawPart(cylinderMesh, x - 0.38f, 1.05f + bob, z + 0.10f, 0f, 0f, 0.10f, 0.50f, 0.50f, 0.34f, 0.36f, 0.40f)
    }

    private fun drawMossGiant(x: Float, z: Float, elapsedTime: Float) {
        val sway = sin(elapsedTime * 1.8f) * 0.05f
        drawPart(discMesh, x, 0.02f, z, 0f, 0f, 1.65f, 1f, 1.65f, 0.08f, 0.09f, 0.06f)
        // Thick mossy legs & bark torso
        drawPart(cylinderMesh, x - 0.28f, 0.58f, z, 0f, 0f, 0.36f, 1.16f, 0.36f, 0.38f, 0.26f, 0.14f, mat = 5)
        drawPart(cylinderMesh, x + 0.28f, 0.58f, z, 0f, 0f, 0.36f, 1.16f, 0.36f, 0.38f, 0.26f, 0.14f, mat = 5)
        drawPart(cubeMesh, x, 1.68f + sway, z, 0f, 0f, 0.96f, 1.08f, 0.62f, 0.34f, 0.42f, 0.20f, mat = 5)
        // Faceted mossy foliage shoulders & head crown
        drawPart(boulderMesh, x - 0.58f, 2.02f + sway, z, 0f, 0f, 0.58f, 0.50f, 0.54f, 0.24f, 0.46f, 0.12f, mat = 5)
        drawPart(boulderMesh, x + 0.58f, 2.02f + sway, z, 0f, 0f, 0.58f, 0.50f, 0.54f, 0.24f, 0.46f, 0.12f, mat = 5)
        drawPart(boulderMesh, x, 2.52f + sway, z, 0f, 0f, 0.72f, 0.64f, 0.70f, 0.22f, 0.44f, 0.11f, mat = 5)
        // Giant Greatclub
        drawPart(cylinderMesh, x + 0.68f, 1.38f + sway, z + 0.25f, 28f, 0f, 0.24f, 1.45f, 0.24f, 0.44f, 0.29f, 0.15f, mat = 5)
    }

    private fun drawObsidianGargoyle(x: Float, z: Float, elapsedTime: Float) {
        val hover = 0.28f + 0.16f * sin(elapsedTime * 3.8f)
        val flap = sin(elapsedTime * 6.5f) * 24f
        drawPart(discMesh, x, 0.02f, z, 0f, 0f, 1.25f, 1f, 1.25f, 0.08f, 0.09f, 0.06f)
        drawPart(cubeMesh, x, 1.12f + hover, z, 0f, 0f, 0.66f, 0.84f, 0.42f, 0.24f, 0.26f, 0.32f, mat = 3)
        drawPart(sphereMesh, x, 1.72f + hover, z + 0.08f, 0f, 0f, 0.44f, 0.44f, 0.44f, 0.22f, 0.24f, 0.29f)
        // Twin volcanic horns & purple eyes
        drawPart(coneMesh, x - 0.18f, 2.05f + hover, z + 0.05f, 0f, 22f, 0.14f, 0.36f, 0.14f, 0.52f, 0.28f, 0.76f)
        drawPart(coneMesh, x + 0.18f, 2.05f + hover, z + 0.05f, 0f, -22f, 0.14f, 0.36f, 0.14f, 0.52f, 0.28f, 0.76f)
        // Swept Stone Wings
        drawPart(prismMesh, x - 0.76f, 1.42f + hover, z - 0.12f, 0f, 24f + flap, 0.92f, 0.58f, 0.12f, 0.26f, 0.28f, 0.36f)
        drawPart(prismMesh, x + 0.76f, 1.42f + hover, z - 0.12f, 0f, -24f - flap, 0.92f, 0.58f, 0.12f, 0.26f, 0.28f, 0.36f)
    }

    private fun drawWingedDrake(x: Float, z: Float, elapsedTime: Float, isCrimson: Boolean) {
        val hover = 0.42f + 0.20f * sin(elapsedTime * 3.4f)
        val flap = sin(elapsedTime * 5.8f) * 28f
        val mainR = if (isCrimson) 0.72f else 0.24f
        val mainG = if (isCrimson) 0.12f else 0.16f
        val mainB = if (isCrimson) 0.14f else 0.52f
        val accentR = if (isCrimson) 0.96f else 0.28f
        val accentG = if (isCrimson) 0.68f else 0.80f
        val accentB = if (isCrimson) 0.14f else 0.96f

        drawPart(discMesh, x, 0.02f, z, 0f, 0f, 2.0f, 1f, 2.0f, 0.08f, 0.06f, 0.06f)
        // Dragon body, neck, horned snout & barbed tail
        drawPart(cubeMesh, x, 1.25f + hover, z, 0f, 0f, 0.88f, 0.72f, 1.45f, mainR, mainG, mainB, mat = 5)
        drawPart(cylinderMesh, x, 1.75f + hover, z + 0.68f, -28f, 0f, 0.42f, 0.82f, 0.42f, mainR, mainG, mainB)
        drawPart(cubeMesh, x, 2.12f + hover, z + 1.02f, 0f, 0f, 0.48f, 0.38f, 0.64f, mainR * 1.1f, mainG * 1.1f, mainB * 1.1f)
        // Horns & glowing eyes
        drawPart(coneMesh, x - 0.18f, 2.42f + hover, z + 0.84f, -35f, 18f, 0.14f, 0.42f, 0.14f, accentR, accentG, accentB)
        drawPart(coneMesh, x + 0.18f, 2.42f + hover, z + 0.84f, -35f, -18f, 0.14f, 0.42f, 0.14f, accentR, accentG, accentB)
        drawPart(sphereMesh, x - 0.14f, 2.18f + hover, z + 1.28f, 0f, 0f, 0.10f, 0.10f, 0.10f, accentR, accentG, accentB)
        drawPart(sphereMesh, x + 0.14f, 2.18f + hover, z + 1.28f, 0f, 0f, 0.10f, 0.10f, 0.10f, accentR, accentG, accentB)
        // Tail
        drawPart(coneMesh, x, 1.10f + hover, z - 1.15f, -75f, 0f, 0.34f, 1.35f, 0.34f, mainR * 0.9f, mainG * 0.9f, mainB * 0.9f)
        // Animated Swept Wings
        drawPart(prismMesh, x - 1.25f, 1.65f + hover, z, 0f, 18f + flap, 1.65f, 0.72f, 0.14f, mainR * 0.85f, mainG * 0.85f, mainB * 0.85f)
        drawPart(prismMesh, x + 1.25f, 1.65f + hover, z, 0f, -18f - flap, 1.65f, 0.72f, 0.14f, mainR * 0.85f, mainG * 0.85f, mainB * 0.85f)
    }

    private fun drawPart(
        mesh: MeshData,
        tx: Float, ty: Float, tz: Float,
        rotX: Float, rotZ: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        alpha: Float = 1.0f,
        mat: Int = 0
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawSubmitted(mesh, r, g, b, alpha, mat)
    }
}
