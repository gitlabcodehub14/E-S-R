package com.example.server.model

import kotlin.math.floor
import kotlin.math.pow

enum class GameMode {
    MATURE_18_PLUS,
    PG_13_ADVENTURE
}

enum class ScreenFlowState {
    LOGIN,
    LOADING,
    IN_GAME
}

enum class ActionState {
    IDLE,
    WALKING,
    FIGHTING,
    SKILLING,
    BUILDING,
    TELEPORTING
}

enum class CombatStyle(val title: String, val bonusLabel: String) {
    ACCURATE("Accurate", "+Attack XP"),
    AGGRESSIVE("Aggressive", "+Strength XP"),
    DEFENSIVE("Defensive", "+Defence XP")
}

enum class SkillType(val displayName: String) {
    ATTACK("Attack"),
    STRENGTH("Strength"),
    DEFENCE("Defence"),
    HITPOINTS("Hitpoints"),
    PRAYER("Prayer"),
    MAGIC("Magic"),
    WOODCUTTING("Woodcutting"),
    MINING("Mining"),
    CONSTRUCTION("Construction")
}

object XpCurve {
    fun xpForLevel(level: Int): Long {
        if (level <= 1) return 0L
        var points = 0.0
        for (lvl in 1 until level) {
            points += floor(lvl + 300.0 * 2.0.pow(lvl / 7.0))
        }
        return floor(points / 4.0).toLong()
    }

    fun levelForXp(xp: Long): Int {
        for (lvl in 99 downTo 1) {
            if (xp >= xpForLevel(lvl)) return lvl
        }
        return 1
    }

    fun nextLevelXp(currentLevel: Int): Long {
        return if (currentLevel >= 99) xpForLevel(99) else xpForLevel(currentLevel + 1)
    }
}

data class SkillProgress(
    val type: SkillType,
    val currentLevel: Int,
    val baseLevel: Int,
    val xp: Long,
    val lastLevelUpAt: Long = 0L
)

data class Player(
    val id: String = "",
    val name: String = "Adventurer",
    val x: Float = 0f,
    val y: Float = 0f, // Maps to 3D Z coordinate
    val yaw: Float = 0f,
    val hp: Int = 100,
    val maxHp: Int = 100,
    val prayer: Int = 30,
    val maxPrayer: Int = 30,
    val runEnergy: Int = 100,
    val specialAttack: Int = 100,
    val gold: Long = 500L,
    val combatLevel: Int = 12,
    val equippedWeapon: String = "Bronze Scimitar",
    val equippedArmor: String = "Iron Platebody",
    val activePrayer: String = "",
    val actionState: String = "IDLE",
    val lastActiveTimestamp: Long = System.currentTimeMillis(),
    val isSkulled: Boolean = false,
    val skullExpiresAt: Long = 0L,
    val publicChatText: String = "",
    val publicChatTimestamp: Long = 0L,
    val mode: String = "PG_13"
)

enum class ItemCategory {
    WEAPON, ARMOR, CONSUMABLE, MATERIAL, RUNE, CURRENCY, BONES, KEY
}

enum class EquipmentSlot {
    NONE, WEAPON, SHIELD, HELMET, BODY, LEGS, CAPE, RING
}

data class Item(
    val id: String,
    val name: String,
    val description: String,
    val category: ItemCategory,
    val value: Long,
    val iconKey: String = "default",
    val stackable: Boolean = false,
    val isEquippable: Boolean = false,
    val slot: EquipmentSlot = EquipmentSlot.NONE,
    val statBonus: Int = 0
)

object ItemCatalog {
    val COINS = Item("coins", "Coins", "Lovely gold coins.", ItemCategory.CURRENCY, 1L, "coins", stackable = true)
    val SHARK = Item("shark", "Shark", "Restores 20 Hitpoints when eaten.", ItemCategory.CONSUMABLE, 180L, "shark")
    val BRONZE_SCIMITAR = Item("bronze_scimitar", "Bronze Scimitar", "A curved bronze blade.", ItemCategory.WEAPON, 60L, "scimitar_bronze", isEquippable = true, slot = EquipmentSlot.WEAPON, statBonus = 12)
    val RUNE_SCIMITAR = Item("rune_scimitar", "Rune Scimitar", "A razor-sharp runite scimitar.", ItemCategory.WEAPON, 1200L, "scimitar_rune", isEquippable = true, slot = EquipmentSlot.WEAPON, statBonus = 36)
    val DRAGON_SCIMITAR = Item("dragon_scimitar", "Dragon Scimitar", "A legendary crimson dragon blade.", ItemCategory.WEAPON, 6500L, "scimitar_dragon", isEquippable = true, slot = EquipmentSlot.WEAPON, statBonus = 68)
    val OBSIDIAN_EDGE = Item("obsidian_edge", "Obsidian Greatedge", "Heavy volcanic shard blade forged in the Dark Citadel.", ItemCategory.WEAPON, 8400L, "scimitar_dragon", isEquippable = true, slot = EquipmentSlot.WEAPON, statBonus = 76)
    val IRON_PLATEBODY = Item("iron_platebody", "Iron Platebody", "Sturdy torso armor.", ItemCategory.ARMOR, 220L, "platebody", isEquippable = true, slot = EquipmentSlot.BODY, statBonus = 18)
    val CITADEL_KITESHIELD = Item("citadel_kiteshield", "Citadel Kiteshield", "Crested oak-and-steel heater shield.", ItemCategory.ARMOR, 950L, "platebody", isEquippable = true, slot = EquipmentSlot.SHIELD, statBonus = 24)
    val VANGUARD_HELM = Item("vanguard_helm", "Vanguard Greathelm", "Riveted steel helm worn by Eldergen Wardens.", ItemCategory.ARMOR, 640L, "platebody", isEquippable = true, slot = EquipmentSlot.HELMET, statBonus = 16)
    val TRAVELER_CLOAK = Item("traveler_cloak", "Gold-Trimmed Cloak", "Emerald and gold adventurer mantle.", ItemCategory.ARMOR, 450L, "platebody", isEquippable = true, slot = EquipmentSlot.CAPE, statBonus = 10)
    val LOGS = Item("logs", "Logs", "Freshly chopped oak logs.", ItemCategory.MATERIAL, 25L, "logs")
    val MAGIC_LOGS = Item("magic_logs", "Magic Logs", "Shimmering arcane timber from the Wilderness.", ItemCategory.MATERIAL, 240L, "magic_logs")
    val IRON_ORE = Item("iron_ore", "Iron Ore", "Raw iron ore mined from rocks.", ItemCategory.MATERIAL, 40L, "iron_ore")
    val RUNITE_ORE = Item("runite_ore", "Runite Ore", "High-grade cyan ore from the Wilderness.", ItemCategory.MATERIAL, 420L, "runite_ore")
    val WYVERN_SCALE = Item("wyvern_scale", "Shadow Wyvern Scale", "Midnight scale prized by citadel armorsmiths.", ItemCategory.MATERIAL, 780L, "runite_ore")
    val DRAKE_FANG = Item("drake_fang", "Crimson Drake Fang", "Searing draconic trophy from deep Northlands.", ItemCategory.MATERIAL, 1650L, "loot_key")
    val LAW_RUNE = Item("law_rune", "Law Rune", "Used for teleportation spells.", ItemCategory.RUNE, 45L, "rune_law", stackable = true)
    val FIRE_RUNE = Item("fire_rune", "Fire Rune", "Used for elemental fire spells.", ItemCategory.RUNE, 12L, "rune_fire", stackable = true)
    val AIR_RUNE = Item("air_rune", "Air Rune", "Used for wind and strike spells.", ItemCategory.RUNE, 10L, "rune_air", stackable = true)
    val BONES = Item("bones", "Bones", "Bury for +15 Prayer XP or offer at an Altar.", ItemCategory.BONES, 15L, "bones")
    val LOOT_KEY = Item("loot_key", "Loot Key", "Redeem at the Loot Chest near the Bank.", ItemCategory.KEY, 1000L, "loot_key")

    val ALL_TRADEABLE = listOf(
        RUNE_SCIMITAR, DRAGON_SCIMITAR, OBSIDIAN_EDGE, SHARK, BRONZE_SCIMITAR,
        IRON_PLATEBODY, CITADEL_KITESHIELD, VANGUARD_HELM, TRAVELER_CLOAK,
        LOGS, MAGIC_LOGS, IRON_ORE, RUNITE_ORE, WYVERN_SCALE, DRAKE_FANG,
        LAW_RUNE, FIRE_RUNE, AIR_RUNE, BONES
    )

    val ALL_ITEMS = ALL_TRADEABLE + listOf(COINS, LOOT_KEY)

    fun findById(id: String): Item? = ALL_ITEMS.find { it.id == id }
}

data class InventorySlot(
    val index: Int,
    val item: Item? = null,
    val quantity: Int = 0
)

data class BankItem(
    val item: Item,
    val quantity: Int
)

enum class WorldEntityType {
    OAK_TREE,
    MAGIC_TREE,
    IRON_ROCK,
    RUNITE_ROCK,
    CASTLE_GUARD,
    DARK_KNIGHT_BOSS,
    BRIAR_GOBLIN,
    ASHEN_SKELETON,
    MOSS_GIANT,
    SHADOW_WYVERN,
    OBSIDIAN_GARGOYLE,
    CRIMSON_DRAKE,
    SHOPKEEPER,
    CAPTAIN_ROWAN,
    BANK_BOOTH,
    GE_BOOTH,
    LOOT_CHEST,
    HOUSE_PORTAL,
    WILDERNESS_DITCH,
    GROUND_LOOT,
    POH_ALTAR_HOTSPOT,
    POH_LARDER_HOTSPOT,
    POH_PORTAL_HOTSPOT
}

data class WorldEntity(
    val id: String,
    val name: String,
    val type: WorldEntityType,
    val x: Float,
    val z: Float,
    val level: Int = 0,
    val hp: Int = 100,
    val maxHp: Int = 100,
    val isDepleted: Boolean = false,
    val respawnAt: Long = 0L,
    val actionLabel: String = "Interact",
    val lootItems: List<Pair<Item, Int>> = emptyList(),
    val isRareBeam: Boolean = false,
    val bossAttackCount: Int = 0,
    val cleaveWarningUntil: Long = 0L,
    val shoutText: String = "",
    val shoutUntil: Long = 0L
)

data class HitSplat(
    val id: String,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
    val damage: Int,
    val isBlock: Boolean,
    val isHeal: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class XpDrop(
    val id: String,
    val skill: SkillType,
    val amount: Int,
    val createdAt: Long = System.currentTimeMillis()
)

data class MagicProjectile(
    val id: String,
    val startX: Float,
    val startZ: Float,
    val targetX: Float,
    val targetZ: Float,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val progress: Float = 0f
)

enum class PrayerType(
    val displayName: String,
    val drainPerTick: Float,
    val description: String
) {
    THICK_SKIN("Thick Skin", 0.20f, "+10% Defence"),
    BURST_OF_STRENGTH("Burst of Strength", 0.25f, "+10% Strength"),
    PROTECT_FROM_MELEE("Protect from Melee", 0.45f, "Blocks 60% melee & boss cleave"),
    PIETY("Piety", 0.65f, "+25% Attack, Strength & Defence")
}

enum class SpellType(
    val displayName: String,
    val runeCostDesc: String,
    val xpReward: Int
) {
    WIND_STRIKE("Wind Strike", "1 Air Rune", 18),
    FIRE_STRIKE("Fire Strike", "1 Air + 1 Fire Rune", 35),
    HOME_TELEPORT("Home Teleport", "Free (0 Runes)", 0),
    HIGH_ALCHEMY("High Level Alchemy", "3 Fire Runes", 65)
}

enum class QuestState {
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED
}

data class QuestProgress(
    val title: String = "The Castle Gate Threat",
    val state: QuestState = QuestState.NOT_STARTED,
    val logsGathered: Int = 0,
    val logsRequired: Int = 3,
    val oreMined: Int = 0,
    val oreRequired: Int = 2,
    val guardsDefeated: Int = 0,
    val guardsRequired: Int = 2,
    val questPoints: Int = 0
)

enum class ChatChannel(val label: String) {
    ALL("All"),
    GAME("Game"),
    PUBLIC("Public"),
    PRIVATE("Private"),
    CLAN("Clan")
}

data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val message: String = "",
    val channel: ChatChannel = ChatChannel.GAME,
    val timestamp: Long = System.currentTimeMillis()
)

data class MarketListing(
    val id: String = "",
    val slotIndex: Int = 0,
    val sellerId: String = "",
    val sellerName: String = "",
    val itemId: String = "",
    val itemName: String = "",
    val quantity: Int = 1,
    val pricePerUnit: Long = 0L,
    val isBuyOffer: Boolean = false,
    val isCompleted: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class HouseState(
    val inHouse: Boolean = false,
    val buildingMode: Boolean = false,
    val hasAltar: Boolean = false,
    val isGildedAltar: Boolean = false,
    val hasLarder: Boolean = false,
    val hasPortalChamber: Boolean = false
)

data class TradeSession(
    val partnerId: String,
    val partnerName: String,
    val myOfferedItems: List<Pair<Item, Int>> = emptyList(),
    val myOfferedGold: Long = 0L,
    val partnerOfferedItems: List<Pair<Item, Int>> = emptyList(),
    val partnerOfferedGold: Long = 0L,
    val step: Int = 1, // 1 = Offer Screen, 2 = Confirm Screen
    val myAccepted: Boolean = false,
    val partnerAccepted: Boolean = true,
    val itemRemovedWarning: Boolean = false
)

data class DialogueState(
    val npcName: String,
    val message: String,
    val options: List<Pair<String, () -> Unit>>
)

enum class HudLayoutMode(val label: String, val subtitle: String) {
    MODERN_RIBBON("2020+ Ribbon", "Floating obsidian docks & top ribbon bar"),
    CLASSIC_STONE("Classic Stone", "Traditional framed bottom-right tablet bar"),
    MINIMAL_FOCUS("Minimal Arena", "Compact bossing/PvP telemetry overlay")
}

enum class RenderVisualStyle(
    val title: String,
    val shaderStyleCode: Int,
    val description: String
) {
    VIBRANT_HD_2020("2020+ Enhanced HD", 1, "Specular rim highlights, water shimmer & crisp shadows"),
    CLASSIC_EARTHY("Classic Meadow", 0, "Warm flat-shaded nostalgia with clean horizon"),
    CITADEL_DUSK("Citadel Dusk", 2, "Warm torch amber lighting & deeper slate ambient"),
    ARCANE_TWILIGHT("Arcane Twilight", 3, "Cool astral rim glow & high-contrast wilderness depth")
}

data class CreatureBestiaryEntry(
    val type: WorldEntityType,
    val name: String,
    val combatLevel: Int,
    val maxHp: Int,
    val maxHit: Int,
    val weakness: String,
    val biome: String,
    val aggressive: Boolean,
    val description: String,
    val rareDropName: String,
    val primaryColorHex: Long,
    val accentColorHex: Long
)

data class SlayerTaskState(
    val monsterType: WorldEntityType = WorldEntityType.BRIAR_GOBLIN,
    val monsterName: String = "Briar Goblin",
    val remaining: Int = 5,
    val total: Int = 5,
    val streak: Int = 0,
    val slayerPoints: Int = 15
)

data class LootDropEntry(
    val id: String,
    val sourceName: String,
    val itemName: String,
    val quantity: Int,
    val estimatedGp: Long,
    val isRare: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

data class ClanMemberEntry(
    val name: String,
    val rank: String,
    val worldLabel: String,
    val combatLevel: Int,
    val isOnline: Boolean
)

data class RealmWorldEntry(
    val worldNumber: Int,
    val name: String,
    val region: String,
    val population: Int,
    val pingMs: Int,
    val activity: String
)

data class AchievementMilestone(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val current: Int,
    val target: Int,
    val rewardPoints: Int
)

data class EngineTelemetrySnapshot(
    val fps: Float = 60f,
    val serverTickNumber: Long = 0L,
    val cacheEntriesLoaded: Int = 0,
    val cacheRevision: Int = 2026,
    val packetCount: Long = 0L,
    val activeStyle: RenderVisualStyle = RenderVisualStyle.VIBRANT_HD_2020
)

