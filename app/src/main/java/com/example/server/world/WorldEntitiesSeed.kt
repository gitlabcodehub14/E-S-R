package com.example.server.world

import com.example.server.model.WorldEntity
import com.example.server.model.WorldEntityType

object WorldEntitiesSeed {
    fun createMainWorldEntities(): List<WorldEntity> = listOf(
        // Town Utilities
        WorldEntity("bank_booth", "Bank Booth", WorldEntityType.BANK_BOOTH, -4.8f, -4.0f, actionLabel = "Bank Bank Booth"),
        WorldEntity("ge_booth", "Grand Exchange Clerk", WorldEntityType.GE_BOOTH, 5.2f, -4.5f, actionLabel = "Exchange Grand Exchange"),
        WorldEntity("loot_chest", "Wilderness Loot Chest", WorldEntityType.LOOT_CHEST, -7.2f, -4.2f, actionLabel = "Open Loot Chest"),
        WorldEntity("house_portal", "House Portal", WorldEntityType.HOUSE_PORTAL, 5.8f, 2.2f, actionLabel = "Enter House Portal"),
        WorldEntity("shopkeeper", "Shopkeeper", WorldEntityType.SHOPKEEPER, -3.5f, 1.5f, actionLabel = "Trade Shopkeeper"),
        WorldEntity("captain_rowan", "Captain Rowan", WorldEntityType.CAPTAIN_ROWAN, -1.9f, -8.8f, actionLabel = "Talk-to Captain Rowan"),

        // Oak Trees (Town)
        WorldEntity("oak_1", "Oak Tree", WorldEntityType.OAK_TREE, -4.5f, 5.5f, actionLabel = "Chop down Oak Tree"),
        WorldEntity("oak_2", "Oak Tree", WorldEntityType.OAK_TREE, 4.2f, 6.2f, actionLabel = "Chop down Oak Tree"),
        WorldEntity("oak_3", "Oak Tree", WorldEntityType.OAK_TREE, -7.8f, 1.2f, actionLabel = "Chop down Oak Tree"),
        WorldEntity("oak_4", "Oak Tree", WorldEntityType.OAK_TREE, 8.2f, -2.0f, actionLabel = "Chop down Oak Tree"),

        // Iron Rocks (Town)
        WorldEntity("iron_1", "Iron Rock", WorldEntityType.IRON_ROCK, 3.2f, -1.2f, actionLabel = "Mine Iron Rock"),
        WorldEntity("iron_2", "Iron Rock", WorldEntityType.IRON_ROCK, -6.5f, -7.6f, actionLabel = "Mine Iron Rock"),
        WorldEntity("iron_3", "Iron Rock", WorldEntityType.IRON_ROCK, 6.8f, -7.5f, actionLabel = "Mine Iron Rock"),

        // Castle Guards (Gate & Courtyard)
        WorldEntity("guard_1", "Castle Guard", WorldEntityType.CASTLE_GUARD, 2.1f, -9.2f, level = 21, hp = 60, maxHp = 60, actionLabel = "Attack Castle Guard (level-21)"),
        WorldEntity("guard_2", "Castle Guard", WorldEntityType.CASTLE_GUARD, -4.2f, -16.5f, level = 21, hp = 60, maxHp = 60, actionLabel = "Attack Castle Guard (level-21)"),

        // Castle Courtyard Boss
        WorldEntity(
            id = "boss_dkc",
            name = "Dark Knight Commander",
            type = WorldEntityType.DARK_KNIGHT_BOSS,
            x = 0.0f,
            z = -21.5f,
            level = 85,
            hp = 220,
            maxHp = 220,
            actionLabel = "Attack Dark Knight Commander (level-85)"
        ),

        // Northern Wilderness High-Value Resources (z < -28)
        WorldEntity("magic_1", "Magic Tree", WorldEntityType.MAGIC_TREE, -5.8f, -34.0f, actionLabel = "Chop down Magic Tree"),
        WorldEntity("magic_2", "Magic Tree", WorldEntityType.MAGIC_TREE, 6.2f, -38.5f, actionLabel = "Chop down Magic Tree"),
        WorldEntity("runite_1", "Runite Rock", WorldEntityType.RUNITE_ROCK, -3.5f, -40.5f, actionLabel = "Mine Runite Rock"),
        WorldEntity("runite_2", "Runite Rock", WorldEntityType.RUNITE_ROCK, 4.2f, -33.5f, actionLabel = "Mine Runite Rock")
    )

    fun createPohEntities(): List<WorldEntity> = listOf(
        WorldEntity("poh_exit", "Exit Portal", WorldEntityType.HOUSE_PORTAL, 0.0f, 5.5f, actionLabel = "Exit House Portal"),
        WorldEntity("poh_altar", "Altar Hotspot", WorldEntityType.POH_ALTAR_HOTSPOT, -5.4f, -3.5f, actionLabel = "Use/Build Altar"),
        WorldEntity("poh_larder", "Larder Hotspot", WorldEntityType.POH_LARDER_HOTSPOT, 5.4f, -3.5f, actionLabel = "Use/Build Oak Larder"),
        WorldEntity("poh_portal", "Portal Chamber Hotspot", WorldEntityType.POH_PORTAL_HOTSPOT, 0.0f, -5.6f, actionLabel = "Use/Build Portal Chamber")
    )
}
