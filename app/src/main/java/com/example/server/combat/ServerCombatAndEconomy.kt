package com.example.server.combat

import com.example.server.model.*
import kotlin.random.Random

/**
 * Authoritative Server-Side Combat Formulas, Inventory Stacking, and XP Progression Engine.
 */
object ServerCombatCalculator {
    fun rollPlayerMeleeHit(
        weaponBonus: Int,
        strengthLevel: Int,
        activePrayers: Set<PrayerType>
    ): Int {
        val prayerMult = when {
            activePrayers.contains(PrayerType.PIETY) -> 1.25f
            activePrayers.contains(PrayerType.BURST_OF_STRENGTH) -> 1.12f
            else -> 1.0f
        }
        val maxHit = (((strengthLevel + weaponBonus) * 0.45f) * prayerMult).toInt().coerceAtLeast(6)
        return if (Random.nextFloat() < 0.15f) 0 else Random.nextInt(1, maxHit + 1)
    }

    fun rollEnemyCounterHit(
        isBoss: Boolean,
        isCleaveSlam: Boolean,
        activePrayers: Set<PrayerType>
    ): Int {
        val protectMelee = activePrayers.contains(PrayerType.PROTECT_FROM_MELEE)
        val raw = when {
            isBoss && isCleaveSlam -> Random.nextInt(26, 42)
            isBoss -> Random.nextInt(8, 20)
            else -> Random.nextInt(0, 9)
        }
        val defenceMult = when {
            protectMelee -> 0.40f
            activePrayers.contains(PrayerType.PIETY) -> 0.78f
            activePrayers.contains(PrayerType.THICK_SKIN) -> 0.90f
            else -> 1.0f
        }
        return (raw * defenceMult).toInt()
    }

    fun calculateCombatLevel(skills: Map<SkillType, SkillProgress>): Int {
        val atk = skills[SkillType.ATTACK]?.baseLevel ?: 1
        val str = skills[SkillType.STRENGTH]?.baseLevel ?: 1
        val def = skills[SkillType.DEFENCE]?.baseLevel ?: 1
        val hp = skills[SkillType.HITPOINTS]?.baseLevel ?: 10
        val pr = skills[SkillType.PRAYER]?.baseLevel ?: 1
        val mag = skills[SkillType.MAGIC]?.baseLevel ?: 1
        val base = 0.25 * (def + hp + pr / 2)
        val melee = 0.325 * (atk + str)
        val magic = 0.325 * (mag * 1.5)
        return (base + maxOf(melee, magic)).toInt().coerceAtLeast(3)
    }
}

object ServerInventoryOps {
    fun addItem(
        current: List<InventorySlot>,
        item: Item,
        quantity: Int
    ): Pair<Boolean, List<InventorySlot>> {
        val list = current.toMutableList()
        if (item.stackable) {
            val existingIdx = list.indexOfFirst { it.item?.id == item.id }
            if (existingIdx != -1) {
                val existing = list[existingIdx]
                list[existingIdx] = existing.copy(quantity = existing.quantity + quantity)
                return true to list
            }
        }
        val emptyIdx = list.indexOfFirst { it.item == null }
        if (emptyIdx == -1) return false to current
        list[emptyIdx] = InventorySlot(emptyIdx, item, quantity)
        return true to list
    }

    fun removeItem(
        current: List<InventorySlot>,
        itemId: String,
        quantity: Int
    ): Pair<Boolean, List<InventorySlot>> {
        val list = current.toMutableList()
        val total = list.filter { it.item?.id == itemId }.sumOf { it.quantity }
        if (total < quantity) return false to current

        var remaining = quantity
        for (i in list.indices) {
            val slot = list[i]
            if (slot.item?.id == itemId && remaining > 0) {
                val take = remaining.coerceAtMost(slot.quantity)
                val left = slot.quantity - take
                list[i] = if (left > 0) slot.copy(quantity = left) else InventorySlot(i, null, 0)
                remaining -= take
            }
        }
        return true to list
    }

    fun totalCoins(inventory: List<InventorySlot>): Long {
        return inventory.filter { it.item?.id == ItemCatalog.COINS.id }.sumOf { it.quantity.toLong() }
    }
}
