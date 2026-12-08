package com.example.server.handlers

import com.example.server.RspsServerSource
import com.example.server.model.*
import com.example.server.network.AudioCueType
import com.example.server.network.FirestoreManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Authoritative Server-Side Handlers for Grand Exchange, Direct Trading, Magic Spells, and Player-Owned Houses.
 */
internal class ServerSocialAndMagicHandlers(
    private val server: RspsServerSource,
    private val scope: CoroutineScope,
    private val firestoreManager: FirestoreManager
) {
    fun postGeOffer(slotIndex: Int, item: Item, quantity: Int, pricePerUnit: Long, isBuyOffer: Boolean) {
        if (isBuyOffer) {
            val cost = (quantity * pricePerUnit).toInt()
            if (!server.removeInventoryItem(ItemCatalog.COINS.id, cost)) {
                server.emitGameMessage("You need $cost Coins to place that Buy offer.")
                return
            }
        } else {
            if (!server.removeInventoryItem(item.id, quantity)) {
                server.emitGameMessage("You don't have $quantity x ${item.name} in your inventory.")
                return
            }
        }
        val plr = server.currentPlayer.value
        val listing = MarketListing(
            slotIndex = slotIndex,
            sellerId = plr.id,
            sellerName = plr.name,
            itemId = item.id,
            itemName = item.name,
            quantity = quantity,
            pricePerUnit = pricePerUnit,
            isBuyOffer = isBuyOffer
        )
        scope.launch { firestoreManager.createMarketListing(listing) }
        server.emitAudioCue(AudioCueType.COIN_JINGLE)
        server.emitGameMessage("Grand Exchange ${if (isBuyOffer) "Buy" else "Sell"} offer posted: $quantity x ${item.name}.")
    }

    fun fulfillOrCollectGeListing(listing: MarketListing) {
        val item = ItemCatalog.ALL_TRADEABLE.find { it.id == listing.itemId } ?: ItemCatalog.LOGS
        if (listing.sellerId == server.currentPlayer.value.id) {
            if (listing.isBuyOffer) server.addInventoryItem(ItemCatalog.COINS, (listing.quantity * listing.pricePerUnit).toInt())
            else server.addInventoryItem(item, listing.quantity)
            scope.launch { firestoreManager.removeMarketListing(listing.id) }
            server.emitAudioCue(AudioCueType.COIN_JINGLE)
        } else {
            val total = (listing.quantity * listing.pricePerUnit).toInt()
            if (!listing.isBuyOffer) {
                if (!server.removeInventoryItem(ItemCatalog.COINS.id, total)) {
                    server.emitGameMessage("You need $total Coins to buy ${listing.itemName}.")
                    return
                }
                server.addInventoryItem(item, listing.quantity)
            } else {
                if (!server.removeInventoryItem(item.id, listing.quantity)) {
                    server.emitGameMessage("You need ${listing.quantity} x ${item.name} to fill this Buy offer.")
                    return
                }
                server.addInventoryItem(ItemCatalog.COINS, total)
            }
            scope.launch { firestoreManager.removeMarketListing(listing.id) }
            server.emitAudioCue(AudioCueType.COIN_JINGLE)
            server.emitGameMessage("Grand Exchange transaction complete for ${listing.quantity} x ${listing.itemName}!")
        }
    }

    fun addTradeOfferItem(item: Item) {
        val session = server.activeTrade.value ?: return
        if (!server.removeInventoryItem(item.id, 1)) return
        val updated = session.myOfferedItems.toMutableList()
        val idx = updated.indexOfFirst { it.first.id == item.id }
        if (idx != -1) updated[idx] = updated[idx].copy(second = updated[idx].second + 1)
        else updated.add(item to 1)
        server.setTradeSession(session.copy(myOfferedItems = updated, myAccepted = false))
    }

    fun removeTradeOfferItem(item: Item) {
        val session = server.activeTrade.value ?: return
        val updated = session.myOfferedItems.toMutableList()
        val idx = updated.indexOfFirst { it.first.id == item.id }
        if (idx == -1) return
        val qty = updated[idx].second
        if (qty > 1) updated[idx] = updated[idx].copy(second = qty - 1) else updated.removeAt(idx)
        server.addInventoryItem(item, 1)
        server.setTradeSession(session.copy(myOfferedItems = updated, itemRemovedWarning = true, myAccepted = false))
    }

    fun acceptTradeStep() {
        val session = server.activeTrade.value ?: return
        if (session.step == 1) {
            server.setTradeSession(session.copy(step = 2, itemRemovedWarning = false))
        } else {
            session.partnerOfferedItems.forEach { (it, qty) -> server.addInventoryItem(it, qty) }
            if (session.partnerOfferedGold > 0) server.addInventoryItem(ItemCatalog.COINS, session.partnerOfferedGold.toInt())
            server.setTradeSession(null)
            server.emitAudioCue(AudioCueType.COIN_JINGLE)
            server.emitGameMessage("Trade accepted with ${session.partnerName}!")
        }
    }

    fun declineTrade() {
        val session = server.activeTrade.value ?: return
        session.myOfferedItems.forEach { (it, qty) -> server.addInventoryItem(it, qty) }
        server.setTradeSession(null)
        server.emitGameMessage("Trade declined.")
    }

    fun castSpell(spell: SpellType) {
        when (spell) {
            SpellType.HOME_TELEPORT -> {
                scope.launch {
                    server.updatePlayer { it.copy(actionState = ActionState.TELEPORTING.name) }
                    server.emitAudioCue(AudioCueType.MAGIC_CAST)
                    server.emitGameMessage("Channeling Home Teleport...")
                    delay(1400L)
                    server.updateHouse { it.copy(inHouse = false) }
                    server.setWildernessTheme(false)
                    server.teleportPlayerDirect(0f, 0f)
                    server.emitGameMessage("You teleport back to the castle path.")
                }
            }
            SpellType.HIGH_ALCHEMY -> {
                val next = !server.highAlchPending.value
                server.setHighAlchPending(next)
                server.emitGameMessage(if (next) "Tap an item in your Inventory to cast High Level Alchemy." else "High Alchemy cancelled.")
            }
            SpellType.WIND_STRIKE, SpellType.FIRE_STRIKE -> {
                val target = server.resolveNearestCombatTarget()
                if (target == null) {
                    server.emitGameMessage("No enemy target in range.")
                    return
                }
                if (!server.removeInventoryItem(ItemCatalog.AIR_RUNE.id, 1)) {
                    server.emitGameMessage("You need 1 Air Rune to cast ${spell.displayName}.")
                    return
                }
                if (spell == SpellType.FIRE_STRIKE && !server.removeInventoryItem(ItemCatalog.FIRE_RUNE.id, 1)) {
                    server.addInventoryItem(ItemCatalog.AIR_RUNE, 1)
                    server.emitGameMessage("You need 1 Fire Rune to cast Fire Strike.")
                    return
                }
                server.setCombatTarget(target.id)
                server.emitAudioCue(AudioCueType.MAGIC_CAST)
                launchProjectile(spell, target)
            }
        }
    }

    private fun launchProjectile(spell: SpellType, target: WorldEntity) {
        val plr = server.currentPlayer.value
        val isFire = spell == SpellType.FIRE_STRIKE
        val projId = "proj_${System.currentTimeMillis()}"
        scope.launch {
            for (step in 1..10) {
                val prog = step / 10f
                server.setProjectiles(
                    listOf(
                        MagicProjectile(
                            id = projId,
                            startX = plr.x, startZ = plr.y,
                            targetX = target.x, targetZ = target.z,
                            colorR = if (isFire) 1.0f else 0.55f,
                            colorG = if (isFire) 0.35f else 0.88f,
                            colorB = if (isFire) 0.08f else 1.0f,
                            progress = prog
                        )
                    )
                )
                delay(35L)
            }
            server.setProjectiles(emptyList())
            val dmg = if (isFire) Random.nextInt(14, 28) else Random.nextInt(8, 18)
            server.applyMagicDamageToNpc(target.id, dmg, spell.xpReward)
        }
    }

    fun toggleEnterExitHouse() {
        val house = server.houseState.value
        if (!house.inHouse) {
            server.updateHouse { it.copy(inHouse = true) }
            server.teleportPlayerDirect(0f, 3.5f)
            server.setWildernessTheme(false)
            server.emitGameMessage("You step through the purple portal into your Player-Owned House.")
        } else {
            server.updateHouse { it.copy(inHouse = false) }
            server.teleportPlayerDirect(5.0f, 3.5f)
            server.emitGameMessage("You return to the town path.")
        }
    }

    fun handlePohAltarClick() {
        val house = server.houseState.value
        if (house.buildingMode && !house.hasAltar) {
            server.setBuildHotspot(WorldEntityType.POH_ALTAR_HOTSPOT)
        } else if (house.hasAltar) {
            server.updatePlayer { it.copy(prayer = it.maxPrayer) }
            server.emitAudioCue(AudioCueType.PRAYER_CHIME)
            if (server.removeInventoryItem(ItemCatalog.BONES.id, 1)) {
                server.awardXp(SkillType.PRAYER, 38)
                server.emitGameMessage("You offer Bones at your Altar for 2.5x Prayer XP and restore 100% Prayer!")
            } else {
                server.emitGameMessage("You pray at your Altar. Your Prayer points are restored to 100%.")
            }
        } else {
            server.emitGameMessage("Enable Building Mode in Settings to construct an Altar here.")
        }
    }

    fun handlePohLarderClick() {
        val house = server.houseState.value
        if (house.buildingMode && !house.hasLarder) {
            server.setBuildHotspot(WorldEntityType.POH_LARDER_HOTSPOT)
        } else if (house.hasLarder) {
            if (server.addInventoryItem(ItemCatalog.SHARK, 1)) {
                server.emitAudioCue(AudioCueType.EAT_FOOD)
                server.emitGameMessage("You take a fresh Shark from your Oak Larder.")
            }
        } else {
            server.emitGameMessage("Enable Building Mode in Settings to build an Oak Larder here.")
        }
    }

    fun handlePohPortalClick() {
        val house = server.houseState.value
        if (house.buildingMode && !house.hasPortalChamber) {
            server.setBuildHotspot(WorldEntityType.POH_PORTAL_HOTSPOT)
        } else if (house.hasPortalChamber) {
            server.setPortalChamberModal(true)
        } else {
            server.emitGameMessage("Enable Building Mode in Settings to construct a Portal Chamber here.")
        }
    }

    fun buildPohFurniture(type: WorldEntityType, gilded: Boolean) {
        val logsNeeded = when (type) {
            WorldEntityType.POH_ALTAR_HOTSPOT -> if (gilded) 5 else 3
            WorldEntityType.POH_LARDER_HOTSPOT -> 2
            else -> 4
        }
        val coinsNeeded = when (type) {
            WorldEntityType.POH_ALTAR_HOTSPOT -> if (gilded) 350 else 100
            WorldEntityType.POH_LARDER_HOTSPOT -> 80
            else -> 200
        }
        if (!server.removeInventoryItem(ItemCatalog.LOGS.id, logsNeeded)) {
            server.emitGameMessage("You need $logsNeeded Logs in your inventory to build this.")
            return
        }
        if (!server.removeInventoryItem(ItemCatalog.COINS.id, coinsNeeded)) {
            server.addInventoryItem(ItemCatalog.LOGS, logsNeeded)
            server.emitGameMessage("You need $coinsNeeded Coins to build this.")
            return
        }
        server.setBuildHotspot(null)
        scope.launch {
            server.updatePlayer { it.copy(actionState = ActionState.BUILDING.name) }
            repeat(2) {
                server.emitAudioCue(AudioCueType.HAMMER_BUILD)
                delay(450L)
            }
            server.updateHouse {
                when (type) {
                    WorldEntityType.POH_ALTAR_HOTSPOT -> it.copy(hasAltar = true, isGildedAltar = gilded)
                    WorldEntityType.POH_LARDER_HOTSPOT -> it.copy(hasLarder = true)
                    else -> it.copy(hasPortalChamber = true)
                }
            }
            server.updatePlayer { it.copy(actionState = ActionState.IDLE.name) }
            server.awardXp(SkillType.CONSTRUCTION, if (gilded) 240 else 120)
            server.emitGameMessage("Furniture constructed!")
        }
    }

    fun teleportFromPortalChamber(toWildernessEdge: Boolean) {
        server.setPortalChamberModal(false)
        server.updateHouse { it.copy(inHouse = false) }
        val destZ = if (toWildernessEdge) -26.5f else -15.5f
        server.teleportPlayerDirect(0f, destZ)
        server.emitAudioCue(AudioCueType.MAGIC_CAST)
        server.emitGameMessage(if (toWildernessEdge) "Teleported to the Wilderness Edge!" else "Teleported to the Castle Courtyard!")
    }
}
