package com.example.server.world

import com.example.server.model.CreatureBestiaryEntry
import com.example.server.model.RealmWorldEntry
import com.example.server.model.WorldEntityType

/**
 * 100% Custom Eldergen-Shattered-Realms Bestiary, Combat Formulas, and Realm Directory.
 */
object BestiaryCatalog {
    val CREATURES: List<CreatureBestiaryEntry> = listOf(
        CreatureBestiaryEntry(
            type = WorldEntityType.BRIAR_GOBLIN,
            name = "Briar Goblin",
            combatLevel = 7,
            maxHp = 28,
            maxHit = 4,
            weakness = "Slash / Wind",
            biome = "Eldergen Meadow",
            aggressive = false,
            description = "Nimble green-skinned scavengers lurking beyond the wooden village fences.",
            rareDropName = "Iron Ore & Air Runes",
            primaryColorHex = 0xFF558B2F,
            accentColorHex = 0xFF8D6E63
        ),
        CreatureBestiaryEntry(
            type = WorldEntityType.ASHEN_SKELETON,
            name = "Ashen Skeleton",
            combatLevel = 18,
            maxHp = 48,
            maxHit = 7,
            weakness = "Crush / Fire Strike",
            biome = "Citadel Courtyard",
            aggressive = true,
            description = "Ancient bone sentinels reanimated by Dark Realm wardens.",
            rareDropName = "Vanguard Greathelm & Fire Runes",
            primaryColorHex = 0xFFECEFF1,
            accentColorHex = 0xFF546E7A
        ),
        CreatureBestiaryEntry(
            type = WorldEntityType.CASTLE_GUARD,
            name = "Castle Guard",
            combatLevel = 21,
            maxHp = 60,
            maxHit = 9,
            weakness = "Stab / Elemental",
            biome = "Citadel Gatehouse",
            aggressive = false,
            description = "Scarlet-tabard patrolmen guarding the stone wall approaches.",
            rareDropName = "Gold Coins & Citadel Kiteshield",
            primaryColorHex = 0xFFC62828,
            accentColorHex = 0xFFB0BEC5
        ),
        CreatureBestiaryEntry(
            type = WorldEntityType.MOSS_GIANT,
            name = "Moss Giant",
            combatLevel = 42,
            maxHp = 95,
            maxHit = 14,
            weakness = "Fire / Slash",
            biome = "Eastern Woods",
            aggressive = false,
            description = "Towering bark-clad colossus crowned with living meadow foliage.",
            rareDropName = "Rune Scimitar & Sharks",
            primaryColorHex = 0xFF33691E,
            accentColorHex = 0xFF6D4C41
        ),
        CreatureBestiaryEntry(
            type = WorldEntityType.OBSIDIAN_GARGOYLE,
            name = "Obsidian Gargoyle",
            combatLevel = 64,
            maxHp = 135,
            maxHit = 18,
            weakness = "Heavy Melee / Magic",
            biome = "Upper Keep Ruins",
            aggressive = true,
            description = "Winged volcanic stone guardian perched inside the northern keep.",
            rareDropName = "Obsidian Greatedge & Law Runes",
            primaryColorHex = 0xFF37474F,
            accentColorHex = 0xFF7E57C2
        ),
        CreatureBestiaryEntry(
            type = WorldEntityType.DARK_KNIGHT_BOSS,
            name = "Dark Knight Commander",
            combatLevel = 85,
            maxHp = 220,
            maxHit = 38,
            weakness = "Protect from Melee + Magic",
            biome = "Citadel Inner Keep",
            aggressive = true,
            description = "Unleashes a devastating ground cleave every 4th strike.",
            rareDropName = "Dragon Scimitar & Gold Hoard",
            primaryColorHex = 0xFF212121,
            accentColorHex = 0xFFD50000
        ),
        CreatureBestiaryEntry(
            type = WorldEntityType.SHADOW_WYVERN,
            name = "Shadow Wyvern",
            combatLevel = 94,
            maxHp = 180,
            maxHit = 24,
            weakness = "Fire Strike / Slash",
            biome = "Wilderness West",
            aggressive = true,
            description = "Bat-winged nocturnal beast gliding over charred wilderness ash.",
            rareDropName = "Shadow Wyvern Scale & Loot Key",
            primaryColorHex = 0xFF311B92,
            accentColorHex = 0xFF40C4FF
        ),
        CreatureBestiaryEntry(
            type = WorldEntityType.CRIMSON_DRAKE,
            name = "Crimson Drake",
            combatLevel = 112,
            maxHp = 260,
            maxHit = 32,
            weakness = "Protect + High Burst",
            biome = "Wilderness East",
            aggressive = true,
            description = "Apex draconic predator reigning beyond the northern ditch.",
            rareDropName = "Crimson Drake Fang & Dragon Blade",
            primaryColorHex = 0xFF8E0000,
            accentColorHex = 0xFFFFAB00
        )
    )

    val REALM_WORLDS: List<RealmWorldEntry> = listOf(
        RealmWorldEntry(1, "Eldergen Haven", "US-East", 412, 24, "Main Trade & Village Hub"),
        RealmWorldEntry(2, "Grand Bazaar", "EU-West", 386, 48, "Grand Exchange & Group Crafting"),
        RealmWorldEntry(3, "Dark Citadel", "US-West", 219, 36, "High-Risk PvP & Wilderness Bosses"),
        RealmWorldEntry(4, "Vanguard Slayer", "AP-East", 164, 62, "Slayer Contracts & Clan Battles")
    )

    fun findByType(type: WorldEntityType): CreatureBestiaryEntry? =
        CREATURES.find { it.type == type }

    fun isCombatCreature(type: WorldEntityType): Boolean = when (type) {
        WorldEntityType.CASTLE_GUARD,
        WorldEntityType.DARK_KNIGHT_BOSS,
        WorldEntityType.BRIAR_GOBLIN,
        WorldEntityType.ASHEN_SKELETON,
        WorldEntityType.MOSS_GIANT,
        WorldEntityType.SHADOW_WYVERN,
        WorldEntityType.OBSIDIAN_GARGOYLE,
        WorldEntityType.CRIMSON_DRAKE -> true
        else -> false
    }
}
