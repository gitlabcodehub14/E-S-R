package com.example.server.characters

import com.example.server.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom

sealed class CharacterAuthResult {
    data class Success(val saveFile: CharacterSaveFile) : CharacterAuthResult()
    data class Error(val message: String) : CharacterAuthResult()
}

/**
 * RSPS Server-Side Character File Repository.
 * Persists every player's complete character profile inside `server/characters/<username>.json`.
 */
class CharacterFileManager(serverBaseDir: File) {
    val charactersDir: File = File(File(serverBaseDir, "server"), "characters").apply {
        if (!exists()) mkdirs()
    }

    private val lock = Any()
    private val secureRandom = SecureRandom()

    fun characterFileName(username: String): String = "${sanitizeFileKey(username)}.json"

    fun resolveCharacterFile(username: String): File {
        val cleanName = sanitizeFileKey(username)
        val candidate = File(charactersDir, "$cleanName.json")
        require(candidate.parentFile?.canonicalPath == charactersDir.canonicalPath) {
            "Invalid character path"
        }
        return candidate
    }

    fun characterExists(username: String): Boolean {
        val clean = sanitizeFileKey(username)
        if (clean.isEmpty()) return false
        return resolveCharacterFile(clean).exists()
    }

    fun createCharacter(username: String, password: String, mode: GameMode): CharacterAuthResult {
        val trimmed = username.trim()
        if (!isValidUsername(trimmed)) {
            return CharacterAuthResult.Error("Username must be 3-16 letters, numbers, spaces, or underscores.")
        }
        if (password.length < 4) {
            return CharacterAuthResult.Error("Password must be at least 4 characters.")
        }

        synchronized(lock) {
            val file = resolveCharacterFile(trimmed)
            if (file.exists()) {
                return CharacterAuthResult.Error("Account '$trimmed' already exists. Please sign in.")
            }
            val salt = generateSalt()
            val hash = hashPassword(password, salt)
            val saveFile = CharacterSaveFile.createStarter(
                username = trimmed,
                passwordSalt = salt,
                passwordHash = hash,
                mode = mode
            )
            writeSaveFile(file, saveFile)
            return CharacterAuthResult.Success(saveFile)
        }
    }

    fun authenticateCharacter(username: String, password: String): CharacterAuthResult {
        val trimmed = username.trim()
        if (!isValidUsername(trimmed)) {
            return CharacterAuthResult.Error("Username must be 3-16 letters, numbers, spaces, or underscores.")
        }
        if (password.length < 4) {
            return CharacterAuthResult.Error("Password must be at least 4 characters.")
        }

        synchronized(lock) {
            val file = resolveCharacterFile(trimmed)
            if (!file.exists()) {
                return CharacterAuthResult.Error("Account '$trimmed' not found. Switch to Create Account to register.")
            }
            val loaded = readSaveFile(file)
                ?: return CharacterAuthResult.Error("Character file for '$trimmed' could not be read.")
            val computed = hashPassword(password, loaded.passwordSalt)
            if (computed != loaded.passwordHash) {
                return CharacterAuthResult.Error("Incorrect password for '$trimmed'.")
            }
            return CharacterAuthResult.Success(loaded)
        }
    }

    fun saveCharacter(saveFile: CharacterSaveFile) {
        synchronized(lock) {
            val file = resolveCharacterFile(saveFile.username)
            writeSaveFile(file, saveFile.copy(lastSavedAt = System.currentTimeMillis()))
        }
    }

    fun loadCharacter(username: String): CharacterSaveFile? {
        synchronized(lock) {
            val file = resolveCharacterFile(username)
            if (!file.exists()) return null
            return readSaveFile(file)
        }
    }

    private fun writeSaveFile(file: File, save: CharacterSaveFile) {
        val root = JSONObject().apply {
            put("username", save.username)
            put("playerId", save.playerId)
            put("passwordSalt", save.passwordSalt)
            put("passwordHash", save.passwordHash)
            put("gameMode", save.gameMode.name)
            put("x", save.x.toDouble())
            put("y", save.y.toDouble())
            put("yaw", save.yaw.toDouble())
            put("hp", save.hp)
            put("maxHp", save.maxHp)
            put("prayer", save.prayer)
            put("maxPrayer", save.maxPrayer)
            put("runEnergy", save.runEnergy)
            put("gold", save.gold)
            put("combatLevel", save.combatLevel)
            put("combatStyle", save.combatStyle.name)
            put("isSkulled", save.isSkulled)
            put("skullExpiresAt", save.skullExpiresAt)
            put("createdAt", save.createdAt)
            put("lastSavedAt", save.lastSavedAt)

            val skillsObj = JSONObject()
            save.skills.forEach { (type, prog) ->
                skillsObj.put(
                    type.name,
                    JSONObject().apply {
                        put("currentLevel", prog.currentLevel)
                        put("baseLevel", prog.baseLevel)
                        put("xp", prog.xp)
                    }
                )
            }
            put("skills", skillsObj)

            val invArray = JSONArray()
            save.inventory.forEach { slot ->
                invArray.put(
                    JSONObject().apply {
                        put("index", slot.index)
                        put("itemId", slot.itemId)
                        put("quantity", slot.quantity)
                    }
                )
            }
            put("inventory", invArray)

            val equipObj = JSONObject()
            save.equipment.forEach { (slot, itemId) ->
                equipObj.put(slot.name, itemId)
            }
            put("equipment", equipObj)

            val bankArray = JSONArray()
            save.bank.forEach { bItem ->
                bankArray.put(
                    JSONObject().apply {
                        put("itemId", bItem.itemId)
                        put("quantity", bItem.quantity)
                    }
                )
            }
            put("bank", bankArray)

            put(
                "quest",
                JSONObject().apply {
                    put("state", save.quest.state.name)
                    put("logsGathered", save.quest.logsGathered)
                    put("oreMined", save.quest.oreMined)
                    put("guardsDefeated", save.quest.guardsDefeated)
                    put("questPoints", save.quest.questPoints)
                }
            )

            put(
                "houseState",
                JSONObject().apply {
                    put("inHouse", save.houseState.inHouse)
                    put("buildingMode", save.houseState.buildingMode)
                    put("hasAltar", save.houseState.hasAltar)
                    put("isGildedAltar", save.houseState.isGildedAltar)
                    put("hasLarder", save.houseState.hasLarder)
                    put("hasPortalChamber", save.houseState.hasPortalChamber)
                }
            )
        }
        if (!charactersDir.exists()) charactersDir.mkdirs()
        val jsonText = root.toString(2)
        val jsonBytes = jsonText.toByteArray(Charsets.UTF_8)
        val tmp = File(charactersDir, "${sanitizeFileKey(save.username)}.tmp")
        FileOutputStream(tmp).use { out ->
            out.write(jsonBytes)
            out.flush()
            runCatching { out.fd.sync() }
        }
        if (file.exists()) file.delete()
        if (!tmp.renameTo(file)) {
            FileOutputStream(file).use { out ->
                out.write(jsonBytes)
                out.flush()
                runCatching { out.fd.sync() }
            }
            tmp.delete()
        }
    }

    private fun readSaveFile(file: File): CharacterSaveFile? {
        return runCatching {
            val root = JSONObject(file.readText())
            val skillsMap = mutableMapOf<SkillType, SkillProgress>()
            val skillsObj = root.optJSONObject("skills")
            SkillType.entries.forEach { type ->
                val obj = skillsObj?.optJSONObject(type.name)
                if (obj != null) {
                    skillsMap[type] = SkillProgress(
                        type = type,
                        currentLevel = obj.optInt("currentLevel", 1),
                        baseLevel = obj.optInt("baseLevel", 1),
                        xp = obj.optLong("xp", 0L)
                    )
                } else {
                    skillsMap[type] = SkillProgress(type, 1, 1, 0L)
                }
            }

            val invList = mutableListOf<SavedInventorySlot>()
            val invArr = root.optJSONArray("inventory") ?: JSONArray()
            for (i in 0 until invArr.length()) {
                val obj = invArr.getJSONObject(i)
                invList.add(
                    SavedInventorySlot(
                        index = obj.optInt("index", i),
                        itemId = obj.optString("itemId", ""),
                        quantity = obj.optInt("quantity", 0)
                    )
                )
            }

            val equipMap = mutableMapOf<EquipmentSlot, String>()
            val equipObj = root.optJSONObject("equipment")
            EquipmentSlot.entries.forEach { slot ->
                val itemId = equipObj?.optString(slot.name, "") ?: ""
                if (itemId.isNotEmpty()) equipMap[slot] = itemId
            }

            val bankList = mutableListOf<SavedBankItem>()
            val bankArr = root.optJSONArray("bank") ?: JSONArray()
            for (i in 0 until bankArr.length()) {
                val obj = bankArr.getJSONObject(i)
                val itemId = obj.optString("itemId", "")
                val qty = obj.optInt("quantity", 0)
                if (itemId.isNotEmpty() && qty > 0) bankList.add(SavedBankItem(itemId, qty))
            }

            val qObj = root.optJSONObject("quest")
            val quest = QuestProgress(
                state = runCatching { QuestState.valueOf(qObj?.optString("state", "NOT_STARTED") ?: "NOT_STARTED") }
                    .getOrDefault(QuestState.NOT_STARTED),
                logsGathered = qObj?.optInt("logsGathered", 0) ?: 0,
                oreMined = qObj?.optInt("oreMined", 0) ?: 0,
                guardsDefeated = qObj?.optInt("guardsDefeated", 0) ?: 0,
                questPoints = qObj?.optInt("questPoints", 0) ?: 0
            )

            val hObj = root.optJSONObject("houseState")
            val house = HouseState(
                inHouse = hObj?.optBoolean("inHouse", false) ?: false,
                buildingMode = hObj?.optBoolean("buildingMode", false) ?: false,
                hasAltar = hObj?.optBoolean("hasAltar", false) ?: false,
                isGildedAltar = hObj?.optBoolean("isGildedAltar", false) ?: false,
                hasLarder = hObj?.optBoolean("hasLarder", false) ?: false,
                hasPortalChamber = hObj?.optBoolean("hasPortalChamber", false) ?: false
            )

            CharacterSaveFile(
                username = root.getString("username"),
                playerId = root.optString("playerId", "plr_${System.currentTimeMillis()}"),
                passwordSalt = root.getString("passwordSalt"),
                passwordHash = root.getString("passwordHash"),
                gameMode = runCatching { GameMode.valueOf(root.optString("gameMode", "PG_13_ADVENTURE")) }
                    .getOrDefault(GameMode.PG_13_ADVENTURE),
                x = root.optDouble("x", 0.0).toFloat(),
                y = root.optDouble("y", 0.0).toFloat(),
                yaw = root.optDouble("yaw", 0.0).toFloat(),
                hp = root.optInt("hp", 100),
                maxHp = root.optInt("maxHp", 100),
                prayer = root.optInt("prayer", 30),
                maxPrayer = root.optInt("maxPrayer", 30),
                runEnergy = root.optInt("runEnergy", 100),
                gold = root.optLong("gold", 500L),
                combatLevel = root.optInt("combatLevel", 12),
                combatStyle = runCatching { CombatStyle.valueOf(root.optString("combatStyle", "ACCURATE")) }
                    .getOrDefault(CombatStyle.ACCURATE),
                isSkulled = root.optBoolean("isSkulled", false),
                skullExpiresAt = root.optLong("skullExpiresAt", 0L),
                skills = skillsMap,
                inventory = invList,
                equipment = equipMap,
                bank = bankList,
                quest = quest,
                houseState = house,
                createdAt = root.optLong("createdAt", System.currentTimeMillis()),
                lastSavedAt = root.optLong("lastSavedAt", System.currentTimeMillis())
            )
        }.getOrNull()
    }

    private fun isValidUsername(username: String): Boolean {
        if (username.length !in 3..16) return false
        return username.all { it.isLetterOrDigit() || it == '_' || it == ' ' }
    }

    private fun sanitizeFileKey(username: String): String {
        return username.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_")
    }

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashed = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return hashed.joinToString("") { "%02x".format(it) }
    }
}
