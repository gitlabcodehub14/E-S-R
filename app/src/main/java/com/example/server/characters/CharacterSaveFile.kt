package com.example.server.characters

import com.example.server.model.*

/**
 * Complete RSPS Character Save Record persisted by the Server Source
 * under `server/characters/<username>.json`.
 */
data class SavedInventorySlot(
    val index: Int,
    val itemId: String,
    val quantity: Int
)

data class SavedBankItem(
    val itemId: String,
    val quantity: Int
)

data class CharacterSaveFile(
    val username: String,
    val playerId: String,
    val passwordSalt: String,
    val passwordHash: String,
    val gameMode: GameMode,
    val x: Float,
    val y: Float,
    val yaw: Float,
    val hp: Int,
    val maxHp: Int,
    val prayer: Int,
    val maxPrayer: Int,
    val runEnergy: Int,
    val gold: Long,
    val combatLevel: Int,
    val combatStyle: CombatStyle,
    val isSkulled: Boolean,
    val skullExpiresAt: Long,
    val skills: Map<SkillType, SkillProgress>,
    val inventory: List<SavedInventorySlot>,
    val equipment: Map<EquipmentSlot, String>,
    val bank: List<SavedBankItem>,
    val quest: QuestProgress,
    val houseState: HouseState,
    val createdAt: Long,
    val lastSavedAt: Long
) {
    fun toPlayer(overrideMode: GameMode, combatLvl: Int): Player {
        val weaponName = equipment[EquipmentSlot.WEAPON]?.let { ItemCatalog.findById(it)?.name } ?: "Unarmed"
        val armorName = equipment[EquipmentSlot.BODY]?.let { ItemCatalog.findById(it)?.name } ?: "None"
        return Player(
            id = playerId,
            name = username,
            x = x,
            y = y,
            yaw = yaw,
            hp = hp.coerceIn(1, maxHp.coerceAtLeast(10)),
            maxHp = maxHp.coerceAtLeast(10),
            prayer = prayer.coerceIn(0, maxPrayer.coerceAtLeast(10)),
            maxPrayer = maxPrayer.coerceAtLeast(10),
            runEnergy = runEnergy.coerceIn(0, 100),
            gold = gold,
            combatLevel = combatLvl,
            equippedWeapon = weaponName,
            equippedArmor = armorName,
            isSkulled = isSkulled,
            skullExpiresAt = skullExpiresAt,
            lastActiveTimestamp = System.currentTimeMillis(),
            mode = if (overrideMode == GameMode.MATURE_18_PLUS) "18_PLUS" else "PG_13"
        )
    }

    fun toInventorySlots(): List<InventorySlot> {
        val byIndex = inventory.associateBy { it.index }
        return List(28) { idx ->
            val saved = byIndex[idx]
            val item = if (saved != null && saved.itemId.isNotEmpty() && saved.quantity > 0) {
                ItemCatalog.findById(saved.itemId)
            } else null
            if (item != null && saved != null) {
                InventorySlot(idx, item, saved.quantity)
            } else {
                InventorySlot(idx, null, 0)
            }
        }
    }

    fun toEquipmentMap(): Map<EquipmentSlot, Item?> {
        val result = mutableMapOf<EquipmentSlot, Item?>()
        equipment.forEach { (slot, itemId) ->
            ItemCatalog.findById(itemId)?.let { result[slot] = it }
        }
        return result
    }

    fun toBankItems(): List<BankItem> {
        return bank.mapNotNull { saved ->
            val item = ItemCatalog.findById(saved.itemId) ?: return@mapNotNull null
            if (saved.quantity > 0) BankItem(item, saved.quantity) else null
        }
    }

    fun snapshotFrom(
        player: Player,
        mode: GameMode,
        style: CombatStyle,
        currentSkills: Map<SkillType, SkillProgress>,
        currentInventory: List<InventorySlot>,
        currentEquipment: Map<EquipmentSlot, Item?>,
        currentBank: List<BankItem>,
        currentQuest: QuestProgress,
        currentHouse: HouseState
    ): CharacterSaveFile {
        val savedInv = currentInventory.mapNotNull { slot ->
            val it = slot.item ?: return@mapNotNull null
            if (slot.quantity > 0) SavedInventorySlot(slot.index, it.id, slot.quantity) else null
        }
        val savedEquip = buildMap {
            currentEquipment.forEach { (slot, item) ->
                if (item != null) put(slot, item.id)
            }
        }
        val savedBank = currentBank.mapNotNull { b ->
            if (b.quantity > 0) SavedBankItem(b.item.id, b.quantity) else null
        }
        return copy(
            playerId = player.id.ifEmpty { playerId },
            gameMode = mode,
            x = player.x,
            y = player.y,
            yaw = player.yaw,
            hp = player.hp,
            maxHp = player.maxHp,
            prayer = player.prayer,
            maxPrayer = player.maxPrayer,
            runEnergy = player.runEnergy,
            gold = player.gold,
            combatLevel = player.combatLevel,
            combatStyle = style,
            isSkulled = player.isSkulled,
            skullExpiresAt = player.skullExpiresAt,
            skills = currentSkills,
            inventory = savedInv,
            equipment = savedEquip,
            bank = savedBank,
            quest = currentQuest,
            houseState = currentHouse,
            lastSavedAt = System.currentTimeMillis()
        )
    }

    companion object {
        fun createStarter(
            username: String,
            passwordSalt: String,
            passwordHash: String,
            mode: GameMode
        ): CharacterSaveFile {
            val now = System.currentTimeMillis()
            val starterSkills = mapOf(
                SkillType.ATTACK to SkillProgress(SkillType.ATTACK, 10, 10, XpCurve.xpForLevel(10)),
                SkillType.STRENGTH to SkillProgress(SkillType.STRENGTH, 10, 10, XpCurve.xpForLevel(10)),
                SkillType.DEFENCE to SkillProgress(SkillType.DEFENCE, 10, 10, XpCurve.xpForLevel(10)),
                SkillType.HITPOINTS to SkillProgress(SkillType.HITPOINTS, 10, 10, XpCurve.xpForLevel(10)),
                SkillType.PRAYER to SkillProgress(SkillType.PRAYER, 3, 3, XpCurve.xpForLevel(3)),
                SkillType.MAGIC to SkillProgress(SkillType.MAGIC, 10, 10, XpCurve.xpForLevel(10)),
                SkillType.WOODCUTTING to SkillProgress(SkillType.WOODCUTTING, 1, 1, 0L),
                SkillType.MINING to SkillProgress(SkillType.MINING, 1, 1, 0L),
                SkillType.CONSTRUCTION to SkillProgress(SkillType.CONSTRUCTION, 1, 1, 0L)
            )
            val starterInventory = listOf(
                SavedInventorySlot(0, ItemCatalog.COINS.id, 500),
                SavedInventorySlot(1, ItemCatalog.BRONZE_SCIMITAR.id, 1),
                SavedInventorySlot(2, ItemCatalog.SHARK.id, 3),
                SavedInventorySlot(3, ItemCatalog.AIR_RUNE.id, 30),
                SavedInventorySlot(4, ItemCatalog.FIRE_RUNE.id, 20),
                SavedInventorySlot(5, ItemCatalog.LAW_RUNE.id, 5),
                SavedInventorySlot(6, ItemCatalog.LOGS.id, 2),
                SavedInventorySlot(7, ItemCatalog.IRON_ORE.id, 1)
            )
            val starterEquipment = mapOf(
                EquipmentSlot.WEAPON to ItemCatalog.BRONZE_SCIMITAR.id,
                EquipmentSlot.BODY to ItemCatalog.IRON_PLATEBODY.id
            )
            val starterBank = listOf(
                SavedBankItem(ItemCatalog.COINS.id, 2500),
                SavedBankItem(ItemCatalog.SHARK.id, 12),
                SavedBankItem(ItemCatalog.LOGS.id, 10),
                SavedBankItem(ItemCatalog.IRON_ORE.id, 8)
            )
            return CharacterSaveFile(
                username = username,
                playerId = "plr_${username.lowercase().replace(" ", "_")}_${now % 100000}",
                passwordSalt = passwordSalt,
                passwordHash = passwordHash,
                gameMode = mode,
                x = 0f,
                y = 0f,
                yaw = 0f,
                hp = 100,
                maxHp = 100,
                prayer = 30,
                maxPrayer = 30,
                runEnergy = 100,
                gold = 500L,
                combatLevel = 12,
                combatStyle = CombatStyle.ACCURATE,
                isSkulled = false,
                skullExpiresAt = 0L,
                skills = starterSkills,
                inventory = starterInventory,
                equipment = starterEquipment,
                bank = starterBank,
                quest = QuestProgress(),
                houseState = HouseState(),
                createdAt = now,
                lastSavedAt = now
            )
        }
    }
}
