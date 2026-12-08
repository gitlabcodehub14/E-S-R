package com.example.server.handlers

import com.example.server.RspsServerSource
import com.example.server.model.*
import com.example.server.network.AudioCueType

/**
 * Authoritative Server-Side Handlers for Banking, Shop, GE, Direct Trading, Quests, and POH Construction.
 */
internal class ServerFeatureHandlers(private val server: RspsServerSource) {

    fun handleInventoryTap(slotIndex: Int) {
        val inv = server.inventory.value
        val slot = inv.getOrNull(slotIndex) ?: return
        val item = slot.item ?: return

        if (server.highAlchPending.value) {
            server.setHighAlchPending(false)
            if (item.id == ItemCatalog.COINS.id) {
                server.emitGameMessage("You cannot alchemize gold coins.")
                return
            }
            if (!server.removeInventoryItem(ItemCatalog.FIRE_RUNE.id, 3)) {
                server.emitGameMessage("You need 3 Fire Runes to cast High Level Alchemy.")
                return
            }
            server.decrementOrClearSlot(slotIndex)
            val alchGold = (item.value * 0.6f).toInt().coerceAtLeast(15)
            server.addInventoryItem(ItemCatalog.COINS, alchGold)
            server.awardXp(SkillType.MAGIC, SpellType.HIGH_ALCHEMY.xpReward)
            server.emitAudioCue(AudioCueType.COIN_JINGLE)
            server.emitGameMessage("High Alchemy turns ${item.name} into $alchGold Coins!")
            return
        }

        when {
            item.category == ItemCategory.CONSUMABLE -> eatFood(slotIndex)
            item.category == ItemCategory.BONES -> buryBones(slotIndex)
            item.isEquippable -> toggleEquip(slotIndex)
            else -> server.emitGameMessage("${item.name}: ${item.description} (Value: ${item.value} GP)")
        }
    }

    fun eatFood(slotIndex: Int) {
        val slot = server.inventory.value.getOrNull(slotIndex) ?: return
        val item = slot.item ?: return
        if (item.category != ItemCategory.CONSUMABLE || slot.quantity <= 0) return

        val plr = server.currentPlayer.value
        val healed = (plr.hp + 20).coerceAtMost(plr.maxHp)
        server.updatePlayer { it.copy(hp = healed) }
        server.spawnHitSplat(plr.x, 2.3f, plr.y, 20, isBlock = false, isHeal = true)
        server.emitAudioCue(AudioCueType.EAT_FOOD)
        server.emitGameMessage("You eat the ${item.name}. It restores 20 Hitpoints.")
        server.decrementOrClearSlot(slotIndex)
    }

    private fun buryBones(slotIndex: Int) {
        val slot = server.inventory.value.getOrNull(slotIndex) ?: return
        if (slot.item?.category != ItemCategory.BONES) return
        server.decrementOrClearSlot(slotIndex)

        server.updatePlayer { it.copy(prayer = (it.prayer + 8).coerceAtMost(it.maxPrayer)) }
        server.awardXp(SkillType.PRAYER, 15)
        server.emitAudioCue(AudioCueType.PRAYER_CHIME)
        server.emitGameMessage("You bury the bones. You feel a surge of Prayer energy.")
    }

    private fun toggleEquip(slotIndex: Int) {
        val list = server.inventory.value.toMutableList()
        val slot = list.getOrNull(slotIndex) ?: return
        val item = slot.item ?: return
        if (!item.isEquippable) return

        val equipMap = server.equipment.value.toMutableMap()
        val oldEquipped = equipMap[item.slot]
        equipMap[item.slot] = item
        list[slotIndex] = if (oldEquipped != null) InventorySlot(slotIndex, oldEquipped, 1) else InventorySlot(slotIndex, null, 0)

        server.setEquipmentAndInventory(equipMap, list)
        server.updatePlayer {
            when (item.slot) {
                EquipmentSlot.WEAPON -> it.copy(equippedWeapon = item.name)
                EquipmentSlot.BODY -> it.copy(equippedArmor = item.name)
                else -> it
            }
        }
        server.emitGameMessage("You equip the ${item.name}.")
    }

    fun unequipSlot(slot: EquipmentSlot) {
        val equipMap = server.equipment.value.toMutableMap()
        val item = equipMap[slot] ?: return
        if (server.addInventoryItem(item, 1)) {
            equipMap[slot] = null
            server.setEquipmentMap(equipMap)
            if (slot == EquipmentSlot.WEAPON) {
                server.updatePlayer { it.copy(equippedWeapon = "") }
            }
            server.emitGameMessage("You unequip ${item.name}.")
        }
    }

    fun depositAllToBank() {
        val list = server.inventory.value.toMutableList()
        val bank = server.bankItems.value.toMutableList()
        var any = false
        for (i in list.indices) {
            val slot = list[i]
            val item = slot.item ?: continue
            val bIdx = bank.indexOfFirst { it.item.id == item.id }
            if (bIdx != -1) {
                bank[bIdx] = bank[bIdx].copy(quantity = bank[bIdx].quantity + slot.quantity)
            } else {
                bank.add(BankItem(item, slot.quantity))
            }
            list[i] = InventorySlot(i, null, 0)
            any = true
        }
        server.setInventoryAndBank(list, bank)
        if (any) {
            server.emitAudioCue(AudioCueType.COIN_JINGLE)
            server.emitGameMessage("All inventory items deposited into your Bank.")
        }
    }

    fun withdrawFromBank(itemId: String, qty: Int) {
        val bank = server.bankItems.value.toMutableList()
        val idx = bank.indexOfFirst { it.item.id == itemId }
        if (idx == -1) return
        val bankItem = bank[idx]
        val amount = qty.coerceAtMost(bankItem.quantity)
        if (amount <= 0) return
        if (!server.addInventoryItem(bankItem.item, amount)) return

        val left = bank[idx].quantity - amount
        if (left > 0) bank[idx] = bank[idx].copy(quantity = left) else bank.removeAt(idx)
        server.setBank(bank)
    }

    fun buyShopItem(item: Item) {
        if (!server.removeInventoryItem(ItemCatalog.COINS.id, item.value.toInt())) {
            server.emitGameMessage("Not enough Coins! Need ${item.value} GP.")
            return
        }
        if (server.addInventoryItem(item, 1)) {
            server.emitAudioCue(AudioCueType.COIN_JINGLE)
            server.emitGameMessage("Purchased ${item.name} for ${item.value} Coins.")
        } else {
            server.addInventoryItem(ItemCatalog.COINS, item.value.toInt())
        }
    }

    fun sellShopSlot(slotIndex: Int) {
        val slot = server.inventory.value.getOrNull(slotIndex) ?: return
        val item = slot.item ?: return
        if (item.id == ItemCatalog.COINS.id) return
        val sellPrice = (item.value * 0.6f).toInt().coerceAtLeast(5)
        if (server.removeInventoryItem(item.id, 1)) {
            server.addInventoryItem(ItemCatalog.COINS, sellPrice)
            server.emitAudioCue(AudioCueType.COIN_JINGLE)
            server.emitGameMessage("Sold ${item.name} for $sellPrice Coins.")
        }
    }

    fun redeemLootKeys() {
        if (!server.removeInventoryItem(ItemCatalog.LOOT_KEY.id, 1)) {
            server.emitGameMessage("You need a Wilderness Loot Key to open the Loot Chest.")
            return
        }
        server.addInventoryItem(ItemCatalog.COINS, 1200)
        server.addInventoryItem(ItemCatalog.RUNE_SCIMITAR, 1)
        server.emitAudioCue(AudioCueType.COIN_JINGLE)
        server.emitGameMessage("You unlock the Loot Chest and claim 1,200 Coins & a Rune Scimitar!")
    }

    fun openCaptainRowanDialogue() {
        val q = server.quest.value
        val dialogue = when (q.state) {
            QuestState.NOT_STARTED -> DialogueState(
                npcName = "Captain Rowan",
                message = "Hail, adventurer! The Dark Knight's guards are massing near our Castle Gate. Will you help defend the realm by gathering 3 Logs, mining 2 Iron Ore, and defeating 2 Castle Guards?",
                options = listOf(
                    "1. Yes, I'll help defend the castle." to {
                        server.updateQuest { it.copy(state = QuestState.IN_PROGRESS) }
                        server.clearDialogue()
                        server.emitGameMessage("Quest Started: The Castle Gate Threat!")
                    },
                    "2. Not right now." to { server.clearDialogue() }
                )
            )
            QuestState.IN_PROGRESS -> {
                val done = q.logsGathered >= q.logsRequired && q.oreMined >= q.oreRequired && q.guardsDefeated >= q.guardsRequired
                if (done) {
                    DialogueState(
                        npcName = "Captain Rowan",
                        message = "Magnificent work! You've gathered the supplies and driven back the Castle Guards. Accept these 500 Coins and combat training!",
                        options = listOf(
                            "Claim Quest Reward" to {
                                server.clearDialogue()
                                server.completeStarterQuest()
                            }
                        )
                    )
                } else {
                    DialogueState(
                        npcName = "Captain Rowan",
                        message = "How goes the defense? Progress: Logs ${q.logsGathered}/${q.logsRequired}, Iron Ore ${q.oreMined}/${q.oreRequired}, Guards ${q.guardsDefeated}/${q.guardsRequired}.",
                        options = listOf("I'll keep working on it." to { server.clearDialogue() })
                    )
                }
            }
            QuestState.COMPLETED -> DialogueState(
                npcName = "Captain Rowan",
                message = "Thanks again for securing the Castle Gate, hero! Beware the Dark Knight Commander inside the courtyard.",
                options = listOf("Farewell, Captain." to { server.clearDialogue() })
            )
        }
        server.setDialogue(dialogue)
    }
}
