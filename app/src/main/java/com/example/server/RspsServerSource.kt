package com.example.server

import com.example.server.characters.CharacterAuthResult
import com.example.server.characters.CharacterFileManager
import com.example.server.characters.CharacterSaveFile
import com.example.server.combat.ServerCombatCalculator
import com.example.server.combat.ServerInventoryOps
import com.example.server.handlers.ServerFeatureHandlers
import com.example.server.handlers.ServerSocialAndMagicHandlers
import com.example.server.model.*
import com.example.server.network.AudioCueType
import com.example.server.network.ClientPacket
import com.example.server.network.FirestoreManager
import com.example.server.network.PvpEvent
import com.example.server.network.ServerEvent
import com.example.server.world.BestiaryCatalog
import com.example.server.world.CollisionWorldMap
import com.example.server.world.WorldEntitiesSeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Authoritative RSPS Server-Sided Source Engine.
 * Processes ClientPackets, runs collision-aware A-Star & BFS pathfinding, evaluates combat/skilling/economy,
 * manages NPC/Boss AI & respawns, persists character files in server/characters/, and syncs live state with Firestore.
 */
class RspsServerSource(
    private val scope: CoroutineScope,
    private val firestoreManager: FirestoreManager,
    private val characterFileManager: CharacterFileManager
) {
    private val collisionMap = CollisionWorldMap()
    private val featureHandlers = ServerFeatureHandlers(this)
    private val socialMagicHandlers = ServerSocialAndMagicHandlers(this, scope, firestoreManager)

    private val _events = MutableSharedFlow<ServerEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<ServerEvent> = _events.asSharedFlow()

    private val _gameMode = MutableStateFlow(GameMode.PG_13_ADVENTURE)
    val gameMode: StateFlow<GameMode> = _gameMode.asStateFlow()

    private val _currentPlayer = MutableStateFlow(
        Player(
            id = "player_${System.currentTimeMillis()}",
            name = "HeroicKnight",
            x = 0f, y = 0f,
            hp = 100, maxHp = 100,
            prayer = 30, maxPrayer = 30,
            runEnergy = 100, gold = 500L, combatLevel = 12
        )
    )
    val currentPlayer: StateFlow<Player> = _currentPlayer.asStateFlow()

    private val _otherPlayers = MutableStateFlow<List<Player>>(emptyList())
    val otherPlayers: StateFlow<List<Player>> = _otherPlayers.asStateFlow()

    private val _skills = MutableStateFlow(
        mapOf(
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
    )
    val skills: StateFlow<Map<SkillType, SkillProgress>> = _skills.asStateFlow()

    private val _inventory = MutableStateFlow(
        List(28) { idx ->
            when (idx) {
                0 -> InventorySlot(0, ItemCatalog.COINS, 500)
                1 -> InventorySlot(1, ItemCatalog.BRONZE_SCIMITAR, 1)
                2 -> InventorySlot(2, ItemCatalog.SHARK, 3)
                3 -> InventorySlot(3, ItemCatalog.AIR_RUNE, 30)
                4 -> InventorySlot(4, ItemCatalog.FIRE_RUNE, 20)
                5 -> InventorySlot(5, ItemCatalog.LAW_RUNE, 5)
                6 -> InventorySlot(6, ItemCatalog.LOGS, 2)
                7 -> InventorySlot(7, ItemCatalog.IRON_ORE, 1)
                else -> InventorySlot(idx, null, 0)
            }
        }
    )
    val inventory: StateFlow<List<InventorySlot>> = _inventory.asStateFlow()

    private val _equipment = MutableStateFlow<Map<EquipmentSlot, Item?>>(
        mapOf(EquipmentSlot.WEAPON to ItemCatalog.BRONZE_SCIMITAR, EquipmentSlot.BODY to ItemCatalog.IRON_PLATEBODY)
    )
    val equipment: StateFlow<Map<EquipmentSlot, Item?>> = _equipment.asStateFlow()

    private val _bankItems = MutableStateFlow(
        listOf(
            BankItem(ItemCatalog.COINS, 2500),
            BankItem(ItemCatalog.SHARK, 12),
            BankItem(ItemCatalog.LOGS, 10),
            BankItem(ItemCatalog.IRON_ORE, 8)
        )
    )
    val bankItems: StateFlow<List<BankItem>> = _bankItems.asStateFlow()

    private val _mainEntities = MutableStateFlow(WorldEntitiesSeed.createMainWorldEntities())
    private val _pohEntities = MutableStateFlow(WorldEntitiesSeed.createPohEntities())
    private val _houseState = MutableStateFlow(HouseState())
    val houseState: StateFlow<HouseState> = _houseState.asStateFlow()

    val activeEntities: StateFlow<List<WorldEntity>> = combine(_mainEntities, _pohEntities, _houseState) { main, poh, house ->
        if (house.inHouse) poh else main
    }.stateIn(scope, SharingStarted.Eagerly, _mainEntities.value)

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome_1",
                senderName = "Server",
                message = "Connected to Authoritative Eldergen Server Source. Tap world objects or speak to Captain Rowan.",
                channel = ChatChannel.GAME
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _marketListings = MutableStateFlow<List<MarketListing>>(emptyList())
    val marketListings: StateFlow<List<MarketListing>> = _marketListings.asStateFlow()

    private val _abilities = MutableStateFlow(
        listOf(
            CombatAbility("ab_1", "Slice", "Quick melee slash", 2.4f, 0, 12),
            CombatAbility("ab_2", "Sever", "Heavy armored strike", 4.5f, 15, 22),
            CombatAbility("ab_3", "Quake", "Ground-shaking cleave", 7.0f, 30, 30),
            CombatAbility("ab_4", "Overpower", "Ultimate finishing strike", 12.0f, 50, 46)
        )
    )
    val abilities: StateFlow<List<CombatAbility>> = _abilities.asStateFlow()

    private val _combatStyle = MutableStateFlow(CombatStyle.ACCURATE)
    val combatStyle: StateFlow<CombatStyle> = _combatStyle.asStateFlow()

    private val _activePrayers = MutableStateFlow<Set<PrayerType>>(emptySet())
    val activePrayers: StateFlow<Set<PrayerType>> = _activePrayers.asStateFlow()

    private val _quest = MutableStateFlow(QuestProgress())
    val quest: StateFlow<QuestProgress> = _quest.asStateFlow()

    private val _hoverContextText = MutableStateFlow("Walk here")
    val hoverContextText: StateFlow<String> = _hoverContextText.asStateFlow()

    private val _hitSplats = MutableStateFlow<List<HitSplat>>(emptyList())
    val hitSplats: StateFlow<List<HitSplat>> = _hitSplats.asStateFlow()

    private val _xpDrops = MutableStateFlow<List<XpDrop>>(emptyList())
    val xpDrops: StateFlow<List<XpDrop>> = _xpDrops.asStateFlow()

    private val _projectiles = MutableStateFlow<List<MagicProjectile>>(emptyList())
    val projectiles: StateFlow<List<MagicProjectile>> = _projectiles.asStateFlow()

    private val _activeDialogue = MutableStateFlow<DialogueState?>(null)
    val activeDialogue: StateFlow<DialogueState?> = _activeDialogue.asStateFlow()

    private val _showBankModal = MutableStateFlow(false)
    val showBankModal: StateFlow<Boolean> = _showBankModal.asStateFlow()

    private val _showShopModal = MutableStateFlow(false)
    val showShopModal: StateFlow<Boolean> = _showShopModal.asStateFlow()

    private val _showGeModal = MutableStateFlow(false)
    val showGeModal: StateFlow<Boolean> = _showGeModal.asStateFlow()

    private val _showQuestCompleteBanner = MutableStateFlow(false)
    val showQuestCompleteBanner: StateFlow<Boolean> = _showQuestCompleteBanner.asStateFlow()

    private val _showWildernessWarning = MutableStateFlow(false)
    val showWildernessWarning: StateFlow<Boolean> = _showWildernessWarning.asStateFlow()

    private val _highAlchPending = MutableStateFlow(false)
    val highAlchPending: StateFlow<Boolean> = _highAlchPending.asStateFlow()

    private val _buildHotspotPrompt = MutableStateFlow<WorldEntityType?>(null)
    val buildHotspotPrompt: StateFlow<WorldEntityType?> = _buildHotspotPrompt.asStateFlow()

    private val _showPortalChamberModal = MutableStateFlow(false)
    val showPortalChamberModal: StateFlow<Boolean> = _showPortalChamberModal.asStateFlow()

    private val _activeTrade = MutableStateFlow<TradeSession?>(null)
    val activeTrade: StateFlow<TradeSession?> = _activeTrade.asStateFlow()

    private val _remoteActionPrompt = MutableStateFlow<Player?>(null)
    val remoteActionPrompt: StateFlow<Player?> = _remoteActionPrompt.asStateFlow()

    private val _selectedTargetId = MutableStateFlow<String?>(null)
    val selectedTargetId: StateFlow<String?> = _selectedTargetId.asStateFlow()

    private val _bestiaryKills = MutableStateFlow<Map<WorldEntityType, Int>>(emptyMap())
    val bestiaryKills: StateFlow<Map<WorldEntityType, Int>> = _bestiaryKills.asStateFlow()

    private val _slayerTask = MutableStateFlow(SlayerTaskState())
    val slayerTask: StateFlow<SlayerTaskState> = _slayerTask.asStateFlow()

    private val _lootTracker = MutableStateFlow<List<LootDropEntry>>(emptyList())
    val lootTracker: StateFlow<List<LootDropEntry>> = _lootTracker.asStateFlow()

    private val _sessionTotalXp = MutableStateFlow(0L)
    val sessionTotalXp: StateFlow<Long> = _sessionTotalXp.asStateFlow()

    private val _sessionStartMs = MutableStateFlow(System.currentTimeMillis())
    val sessionStartMs: StateFlow<Long> = _sessionStartMs.asStateFlow()

    private val _currentWorldNumber = MutableStateFlow(1)
    val currentWorldNumber: StateFlow<Int> = _currentWorldNumber.asStateFlow()

    private val _clanMembers = MutableStateFlow(
        listOf(
            ClanMemberEntry("Captain Rowan", "Leader", "W1 • Gatehouse", 58, true),
            ClanMemberEntry("Archmage Lyra", "Captain", "W1 • Village Plaza", 82, true),
            ClanMemberEntry("Smithy Thorne", "Lieutenant", "W2 • Bazaar", 47, true),
            ClanMemberEntry("Warden Kael", "Sergeant", "W3 • Dark Citadel", 96, true),
            ClanMemberEntry("Scribe Aldrin", "Recruit", "Offline", 29, false)
        )
    )
    val clanMembers: StateFlow<List<ClanMemberEntry>> = _clanMembers.asStateFlow()

    private val _adrenalinePercent = MutableStateFlow(50)
    val adrenalinePercent: StateFlow<Int> = _adrenalinePercent.asStateFlow()

    private val _packetCount = MutableStateFlow(0L)
    val packetCount: StateFlow<Long> = _packetCount.asStateFlow()

    private val _serverTickCount = MutableStateFlow(0L)
    val serverTickCount: StateFlow<Long> = _serverTickCount.asStateFlow()

    // Server Simulation Internals
    @Volatile
    private var serverRunning = false
    private val saveLock = Any()
    private var activeSaveTemplate: CharacterSaveFile? = null
    private var tickJob: Job? = null
    private var pvpListenJob: Job? = null
    private var firestoreSyncStarted = false
    private val walkQueue = ArrayDeque<Pair<Float, Float>>()
    private var pendingTargetEntityId: String? = null
    private var activeCombatEntityId: String? = null
    private var activeCombatRemoteId: String? = null
    private var activeSkillJob: Job? = null
    private var lastMeleeTickAt = 0L
    private var lastSyncAt = 0L
    private var lastCharacterSaveAt = 0L
    private var lastPrayerDrainAt = 0L
    private var wildernessWarned = false
    private val cooldownJobs = mutableMapOf<String, Job>()

    fun registerAccount(username: String, password: String, mode: GameMode): CharacterAuthResult {
        val result = characterFileManager.createCharacter(username, password, mode)
        if (result is CharacterAuthResult.Success) {
            hydrateFromSaveFile(result.saveFile, mode, isNewAccount = true)
        }
        return result
    }

    fun authenticateAccount(username: String, password: String, mode: GameMode): CharacterAuthResult {
        val result = characterFileManager.authenticateCharacter(username, password)
        if (result is CharacterAuthResult.Success) {
            hydrateFromSaveFile(result.saveFile, mode, isNewAccount = false)
        }
        return result
    }

    private fun hydrateFromSaveFile(saveFile: CharacterSaveFile, mode: GameMode, isNewAccount: Boolean) {
        walkQueue.clear()
        pendingTargetEntityId = null
        activeCombatEntityId = null
        activeCombatRemoteId = null
        activeSkillJob?.cancel()
        activeSkillJob = null
        _activePrayers.value = emptySet()
        _hitSplats.value = emptyList()
        _xpDrops.value = emptyList()
        _projectiles.value = emptyList()
        _activeDialogue.value = null
        _activeTrade.value = null
        _showQuestCompleteBanner.value = false
        _highAlchPending.value = false
        closeModals()

        activeSaveTemplate = saveFile
        _gameMode.value = mode
        val computedCombat = ServerCombatCalculator.calculateCombatLevel(saveFile.skills)
        _skills.value = saveFile.skills
        _inventory.value = saveFile.toInventorySlots()
        _equipment.value = saveFile.toEquipmentMap()
        _bankItems.value = saveFile.toBankItems()
        _quest.value = saveFile.quest
        _houseState.value = saveFile.houseState
        _combatStyle.value = saveFile.combatStyle
        _currentPlayer.value = saveFile.toPlayer(mode, computedCombat)
        _hoverContextText.value = "Walk here"

        wildernessWarned = !saveFile.houseState.inHouse && saveFile.y < -28f
        val fileName = characterFileManager.characterFileName(saveFile.username)
        val statusMsg = if (isNewAccount) {
            "Account created & saved to server/characters/$fileName! Speak to Captain Rowan or explore Eldergen!"
        } else {
            "Welcome back, ${saveFile.username}! Character loaded from server/characters/$fileName (Combat $computedCombat)."
        }
        _chatMessages.value = listOf(
            ChatMessage(
                id = "welcome_${System.currentTimeMillis()}",
                senderId = "server",
                senderName = "Server",
                message = statusMsg,
                channel = ChatChannel.GAME
            )
        )
    }

    fun activateWorldSession() {
        serverRunning = true
        lastCharacterSaveAt = System.currentTimeMillis()
        startServerTickLoop()
        startFirestoreSync()
        syncPlayerToFirestore()
        saveCurrentCharacter()
        _events.tryEmit(ServerEvent.WildernessThemeChanged(wildernessWarned))
    }

    fun saveCurrentCharacter() {
        synchronized(saveLock) {
            val template = activeSaveTemplate ?: return
            val updated = template.snapshotFrom(
                player = _currentPlayer.value,
                mode = _gameMode.value,
                style = _combatStyle.value,
                currentSkills = _skills.value,
                currentInventory = _inventory.value,
                currentEquipment = _equipment.value,
                currentBank = _bankItems.value,
                currentQuest = _quest.value,
                currentHouse = _houseState.value
            )
            activeSaveTemplate = updated
            characterFileManager.saveCharacter(updated)
        }
    }

    fun handleDisconnect(reason: String, endSession: Boolean = false) {
        if (endSession) {
            logoutAndSave()
            return
        }
        val username = activeSaveTemplate?.username ?: return
        activeSkillJob?.cancel()
        activeSkillJob = null
        walkQueue.clear()
        pendingTargetEntityId = null
        activeCombatEntityId = null
        activeCombatRemoteId = null
        updatePlayer { it.copy(actionState = ActionState.IDLE.name) }
        saveCurrentCharacter()
        val fileName = characterFileManager.characterFileName(username)
        emitGameMessage("$reason — character saved to server/characters/$fileName.")
    }

    fun onConnectionRestored() {
        if (!serverRunning || activeSaveTemplate == null) return
        syncPlayerToFirestore()
        emitGameMessage("Connection restored — synced with Eldergen Server.")
    }

    fun logoutAndSave() {
        saveCurrentCharacter()
        synchronized(saveLock) {
            activeSaveTemplate = null
        }
        serverRunning = false
        tickJob?.cancel()
        tickJob = null
        activeSkillJob?.cancel()
        activeSkillJob = null
        pvpListenJob?.cancel()
        pvpListenJob = null
        cooldownJobs.values.forEach { it.cancel() }
        cooldownJobs.clear()
        walkQueue.clear()
        pendingTargetEntityId = null
        activeCombatEntityId = null
        activeCombatRemoteId = null
        _activePrayers.value = emptySet()
        _hitSplats.value = emptyList()
        _xpDrops.value = emptyList()
        _projectiles.value = emptyList()
        _activeDialogue.value = null
        _activeTrade.value = null
        _showQuestCompleteBanner.value = false
        _highAlchPending.value = false
        closeModals()
    }

    fun handlePacket(packet: ClientPacket) {
        when (packet) {
            is ClientPacket.WalkPacket -> {
                activeSkillJob?.cancel()
                _hoverContextText.value = "Walk here"
                pendingTargetEntityId = null
                activeCombatEntityId = null
                activeCombatRemoteId = null
                enqueueServerPath(packet.targetX, packet.targetZ)
            }
            is ClientPacket.InteractEntityPacket -> handleEntityPacket(packet.entityId)
            is ClientPacket.PromptRemotePlayerPacket -> {
                val remote = _otherPlayers.value.find { it.id == packet.remotePlayerId } ?: return
                val inWild = !_houseState.value.inHouse && _currentPlayer.value.y < -28f && remote.y < -28f
                _hoverContextText.value = if (inWild) "Attack ${remote.name}" else "Trade with ${remote.name}"
                _remoteActionPrompt.value = remote
            }
            is ClientPacket.RemotePlayerActionPacket -> {
                val remote = _otherPlayers.value.find { it.id == packet.remotePlayerId } ?: return
                handleRemoteInteraction(remote, packet.attack)
            }
            is ClientPacket.ActivateAbilityPacket -> activateAbility(packet.abilityId)
            is ClientPacket.SetCombatStylePacket -> {
                _combatStyle.value = packet.style
                emitGameMessage("Combat style set to ${packet.style.title} (${packet.style.bonusLabel}).")
                saveCurrentCharacter()
            }
            is ClientPacket.TogglePrayerPacket -> togglePrayer(packet.prayer)
            is ClientPacket.CastSpellPacket -> socialMagicHandlers.castSpell(packet.spell)
            is ClientPacket.InventorySlotTapPacket -> featureHandlers.handleInventoryTap(packet.slotIndex)
            is ClientPacket.EatFoodPacket -> featureHandlers.eatFood(packet.slotIndex)
            is ClientPacket.SwapInventoryPacket -> swapInventorySlots(packet.fromIndex, packet.toIndex)
            is ClientPacket.UnequipSlotPacket -> featureHandlers.unequipSlot(packet.slot)
            is ClientPacket.BankDepositAllPacket -> featureHandlers.depositAllToBank()
            is ClientPacket.BankWithdrawPacket -> featureHandlers.withdrawFromBank(packet.itemId, packet.quantity)
            is ClientPacket.ShopBuyPacket -> featureHandlers.buyShopItem(packet.item)
            is ClientPacket.ShopSellPacket -> featureHandlers.sellShopSlot(packet.slotIndex)
            is ClientPacket.GePostOfferPacket -> socialMagicHandlers.postGeOffer(packet.slotIndex, packet.item, packet.quantity, packet.pricePerUnit, packet.isBuyOffer)
            is ClientPacket.GeFulfillOrCollectPacket -> socialMagicHandlers.fulfillOrCollectGeListing(packet.listing)
            is ClientPacket.TradeAddItemPacket -> socialMagicHandlers.addTradeOfferItem(packet.item)
            is ClientPacket.TradeRemoveItemPacket -> socialMagicHandlers.removeTradeOfferItem(packet.item)
            is ClientPacket.TradeAcceptStepPacket -> socialMagicHandlers.acceptTradeStep()
            is ClientPacket.TradeDeclinePacket -> socialMagicHandlers.declineTrade()
            is ClientPacket.PohBuildPacket -> socialMagicHandlers.buildPohFurniture(packet.hotspotType, packet.gilded)
            is ClientPacket.PortalTeleportPacket -> socialMagicHandlers.teleportFromPortalChamber(packet.toWildernessEdge)
            is ClientPacket.SendChatPacket -> processChatPacket(packet.text, packet.channel)
            is ClientPacket.SwitchGameModePacket -> {
                _gameMode.value = packet.mode
                updatePlayer { it.copy(mode = if (packet.mode == GameMode.MATURE_18_PLUS) "18_PLUS" else "PG_13") }
                emitGameMessage(if (packet.mode == GameMode.MATURE_18_PLUS) "Realm switched to 18+ Dark Realm." else "Realm switched to PG-13 Adventure Realm.")
                syncPlayerToFirestore()
                saveCurrentCharacter()
            }
            is ClientPacket.ToggleBuildingModePacket -> {
                _houseState.value = _houseState.value.copy(buildingMode = packet.enabled)
                emitGameMessage(if (packet.enabled) "POH Building Mode enabled." else "POH Building Mode disabled.")
            }
            is ClientPacket.RequestNewSlayerTaskPacket -> assignNextSlayerTask()
            is ClientPacket.SwitchRealmWorldPacket -> hopToRealmWorld(packet.worldNumber)
            is ClientPacket.SyncPluginPacket -> {
                _packetCount.value += 1L
                emitGameMessage("Plugin '${packet.pluginId}' ${if (packet.enabled) "enabled" else "disabled"}.")
            }
            is ClientPacket.SwitchHudLayoutPacket -> {
                _packetCount.value += 1L
                emitGameMessage("HUD switched to ${packet.layoutMode.label} mode.")
            }
            is ClientPacket.DismissModalsPacket -> closeModals()
            is ClientPacket.DismissQuestBannerPacket -> _showQuestCompleteBanner.value = false
        }
        _packetCount.value += 1L
    }

    private fun assignNextSlayerTask() {
        val candidates = listOf(
            WorldEntityType.BRIAR_GOBLIN to 6,
            WorldEntityType.ASHEN_SKELETON to 5,
            WorldEntityType.CASTLE_GUARD to 4,
            WorldEntityType.MOSS_GIANT to 4,
            WorldEntityType.OBSIDIAN_GARGOYLE to 3,
            WorldEntityType.SHADOW_WYVERN to 3
        )
        val picked = candidates.filter { it.first != _slayerTask.value.monsterType }.randomOrNull() ?: candidates.first()
        val entry = BestiaryCatalog.findByType(picked.first)
        val name = entry?.name ?: "Castle Guard"
        _slayerTask.value = _slayerTask.value.copy(
            monsterType = picked.first,
            monsterName = name,
            remaining = picked.second,
            total = picked.second
        )
        emitGameMessage("New Slayer Contract assigned: Defeat ${picked.second}x $name.")
    }

    private fun hopToRealmWorld(worldNumber: Int) {
        val realm = BestiaryCatalog.REALM_WORLDS.find { it.worldNumber == worldNumber } ?: return
        _currentWorldNumber.value = realm.worldNumber
        emitAudioCue(AudioCueType.PRAYER_CHIME)
        emitGameMessage("Hopped cleanly to World ${realm.worldNumber} (${realm.name} • ${realm.region}).")
    }

    private fun startFirestoreSync() {
        if (!firestoreSyncStarted) {
            firestoreSyncStarted = true
            scope.launch {
                firestoreManager.listenToPlayers().collect { list ->
                    val localId = _currentPlayer.value.id
                    _otherPlayers.value = list.filter { it.id != localId }
                }
            }
            scope.launch {
                firestoreManager.listenToChat().collect { list ->
                    val local = _chatMessages.value.filter { it.channel == ChatChannel.GAME || it.channel == ChatChannel.PRIVATE }
                    _chatMessages.value = (local + list)
                        .distinctBy { "${it.senderId}_${it.timestamp}_${it.message}" }
                        .sortedBy { it.timestamp }
                        .takeLast(80)
                }
            }
            scope.launch {
                firestoreManager.listenToMarket().collect { list -> _marketListings.value = list }
            }
        }
        pvpListenJob?.cancel()
        pvpListenJob = scope.launch {
            firestoreManager.listenToPvpHits(_currentPlayer.value.id).collect { events ->
                events.forEach { ev -> applyDamageToLocalPlayer(ev.damage) }
            }
        }
    }

    private fun syncPlayerToFirestore() {
        val snap = _currentPlayer.value.copy(lastActiveTimestamp = System.currentTimeMillis())
        _currentPlayer.value = snap
        scope.launch { firestoreManager.savePlayer(snap) }
    }

    private fun startServerTickLoop() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (serverRunning) {
                delay(100L)
                _serverTickCount.value += 1L
                val now = System.currentTimeMillis()
                respawnEntitiesIfReady(now)
                _hitSplats.value = _hitSplats.value.filter { now - it.createdAt < 1100L }
                _xpDrops.value = _xpDrops.value.filter { now - it.createdAt < 1600L }
                if (_currentPlayer.value.publicChatText.isNotEmpty() && now - _currentPlayer.value.publicChatTimestamp > 4000L) {
                    updatePlayer { it.copy(publicChatText = "") }
                }
                if (_currentPlayer.value.isSkulled && now > _currentPlayer.value.skullExpiresAt) {
                    updatePlayer { it.copy(isSkulled = false) }
                    emitGameMessage("Your PK Skull has expired.")
                }
                processPrayerDrainTick(now)
                processMovementStepTick()
                processCombatCycleTick(now)
                if (now - lastSyncAt >= 1200L) {
                    lastSyncAt = now
                    syncPlayerToFirestore()
                }
                if (now - lastCharacterSaveAt >= 2000L) {
                    lastCharacterSaveAt = now
                    saveCurrentCharacter()
                }
            }
        }
    }

    private fun enqueueServerPath(goalX: Float, goalZ: Float) {
        val plr = _currentPlayer.value
        val path = collisionMap.findPath(plr.x, plr.y, goalX, goalZ, _houseState.value.inHouse)
        walkQueue.clear()
        walkQueue.addAll(path)
    }

    private fun processMovementStepTick() {
        val nextWaypoint = walkQueue.firstOrNull()
        val plr = _currentPlayer.value
        if (nextWaypoint == null) {
            if (plr.actionState == ActionState.WALKING.name) {
                updatePlayer { it.copy(actionState = ActionState.IDLE.name) }
                saveCurrentCharacter()
            }
            pendingTargetEntityId?.let { eid ->
                val ent = activeEntities.value.find { it.id == eid }
                pendingTargetEntityId = null
                if (ent != null) executeEntityInteraction(ent)
            }
            return
        }

        val dx = nextWaypoint.first - plr.x
        val dz = nextWaypoint.second - plr.y
        val dist = sqrt(dx * dx + dz * dz)
        if (dist <= 0.16f) {
            walkQueue.removeFirst()
            if (walkQueue.isEmpty()) {
                updatePlayer { it.copy(x = nextWaypoint.first, y = nextWaypoint.second, actionState = ActionState.IDLE.name) }
                saveCurrentCharacter()
            }
            return
        }

        val step = 0.48f.coerceAtMost(dist)
        val nx = plr.x + (dx / dist) * step
        val nz = plr.y + (dz / dist) * step
        val yaw = Math.toDegrees(atan2(-dx.toDouble(), -dz.toDouble())).toFloat()
        updatePlayer { it.copy(x = nx, y = nz, yaw = yaw, actionState = ActionState.WALKING.name) }

        if (!_houseState.value.inHouse) {
            val nowWild = nz < -28f
            _events.tryEmit(ServerEvent.WildernessThemeChanged(nowWild))
            if (nowWild && !wildernessWarned) {
                wildernessWarned = true
                _showWildernessWarning.value = true
            } else if (!nowWild) {
                wildernessWarned = false
            }
        }
    }

    private fun processPrayerDrainTick(now: Long) {
        if (_activePrayers.value.isNotEmpty() && now - lastPrayerDrainAt >= 1000L) {
            lastPrayerDrainAt = now
            val totalDrain = _activePrayers.value.sumOf { it.drainPerTick.toDouble() }.toInt().coerceAtLeast(1)
            val newPrayer = (_currentPlayer.value.prayer - totalDrain).coerceAtLeast(0)
            updatePlayer { it.copy(prayer = newPrayer) }
            if (newPrayer == 0) {
                _activePrayers.value = emptySet()
                updatePlayer { it.copy(activePrayer = "") }
                emitGameMessage("You have run out of Prayer points!")
            }
        }
    }

    private fun processCombatCycleTick(now: Long) {
        activeCombatEntityId?.let { cid ->
            val target = _mainEntities.value.find { it.id == cid }
            if (target == null || target.isDepleted) {
                activeCombatEntityId = null
                updatePlayer { it.copy(actionState = ActionState.IDLE.name) }
            } else if (dist(_currentPlayer.value.x, _currentPlayer.value.y, target.x, target.z) <= 2.4f && now - lastMeleeTickAt >= 2400L) {
                lastMeleeTickAt = now
                performNpcCombatExchange(target, now)
            }
        }
        activeCombatRemoteId?.let { rid ->
            val target = _otherPlayers.value.find { it.id == rid }
            if (target == null || target.y > -28f || _currentPlayer.value.y > -28f) {
                activeCombatRemoteId = null
            } else if (dist(_currentPlayer.value.x, _currentPlayer.value.y, target.x, target.y) <= 2.5f && now - lastMeleeTickAt >= 2400L) {
                lastMeleeTickAt = now
                performPvpSwing(target)
            }
        }
    }

    private fun handleEntityPacket(entityId: String) {
        activeSkillJob?.cancel()
        val ent = activeEntities.value.find { it.id == entityId } ?: return
        _hoverContextText.value = ent.actionLabel
        activeCombatEntityId = null
        activeCombatRemoteId = null
        pendingTargetEntityId = ent.id

        val d = dist(_currentPlayer.value.x, _currentPlayer.value.y, ent.x, ent.z)
        if (d <= 2.1f) {
            pendingTargetEntityId = null
            executeEntityInteraction(ent)
        } else {
            val dx = ent.x - _currentPlayer.value.x
            val dz = ent.z - _currentPlayer.value.y
            val stopFactor = ((d - 1.5f) / d).coerceAtLeast(0.1f)
            enqueueServerPath(_currentPlayer.value.x + dx * stopFactor, _currentPlayer.value.y + dz * stopFactor)
        }
    }

    private fun handleRemoteInteraction(remote: Player, attack: Boolean) {
        _remoteActionPrompt.value = null
        if (attack) {
            if (_currentPlayer.value.y > -28f || remote.y > -28f) {
                emitGameMessage("You can only attack other players inside the Northern Wilderness!")
                return
            }
            if (abs(_currentPlayer.value.combatLevel - remote.combatLevel) > getWildernessLevel()) {
                emitGameMessage("Your level difference is too great for this Wilderness level.")
                return
            }
            if (!remote.isSkulled) {
                updatePlayer { it.copy(isSkulled = true, skullExpiresAt = System.currentTimeMillis() + 5 * 60_000L) }
                emitGameMessage("You have been PK Skulled for attacking an unskulled player!")
            }
            activeCombatRemoteId = remote.id
            enqueueServerPath(remote.x, remote.y)
        } else {
            _activeTrade.value = TradeSession(
                partnerId = remote.id,
                partnerName = remote.name,
                partnerOfferedItems = listOf(ItemCatalog.SHARK to 2),
                partnerOfferedGold = 150L
            )
        }
    }

    private fun executeEntityInteraction(entity: WorldEntity) {
        if (entity.isDepleted) {
            emitGameMessage("That ${entity.name} is currently depleted.")
            return
        }
        when (entity.type) {
            WorldEntityType.OAK_TREE, WorldEntityType.MAGIC_TREE -> startSkilling(entity, isWoodcutting = true)
            WorldEntityType.IRON_ROCK, WorldEntityType.RUNITE_ROCK -> startSkilling(entity, isWoodcutting = false)
            WorldEntityType.CASTLE_GUARD,
            WorldEntityType.DARK_KNIGHT_BOSS,
            WorldEntityType.BRIAR_GOBLIN,
            WorldEntityType.ASHEN_SKELETON,
            WorldEntityType.MOSS_GIANT,
            WorldEntityType.SHADOW_WYVERN,
            WorldEntityType.OBSIDIAN_GARGOYLE,
            WorldEntityType.CRIMSON_DRAKE -> {
                activeCombatEntityId = entity.id
                _selectedTargetId.value = entity.id
                lastMeleeTickAt = 0L
                updatePlayer { it.copy(actionState = ActionState.FIGHTING.name) }
            }
            WorldEntityType.BANK_BOOTH -> _showBankModal.value = true
            WorldEntityType.SHOPKEEPER -> _showShopModal.value = true
            WorldEntityType.GE_BOOTH -> _showGeModal.value = true
            WorldEntityType.CAPTAIN_ROWAN -> featureHandlers.openCaptainRowanDialogue()
            WorldEntityType.HOUSE_PORTAL -> socialMagicHandlers.toggleEnterExitHouse()
            WorldEntityType.LOOT_CHEST -> featureHandlers.redeemLootKeys()
            WorldEntityType.GROUND_LOOT -> pickUpGroundLoot(entity)
            WorldEntityType.POH_ALTAR_HOTSPOT -> socialMagicHandlers.handlePohAltarClick()
            WorldEntityType.POH_LARDER_HOTSPOT -> socialMagicHandlers.handlePohLarderClick()
            WorldEntityType.POH_PORTAL_HOTSPOT -> socialMagicHandlers.handlePohPortalClick()
            WorldEntityType.WILDERNESS_DITCH -> Unit
        }
    }

    private fun startSkilling(entity: WorldEntity, isWoodcutting: Boolean) {
        activeSkillJob?.cancel()
        activeSkillJob = scope.launch {
            updatePlayer { it.copy(actionState = ActionState.SKILLING.name) }
            emitGameMessage(if (isWoodcutting) "You swing your axe at the ${entity.name}..." else "You swing your pickaxe at the ${entity.name}...")
            repeat(3) {
                emitAudioCue(if (isWoodcutting) AudioCueType.WOOD_CHOP else AudioCueType.MINING_CLINK)
                delay(830L)
            }
            val reward = when (entity.type) {
                WorldEntityType.MAGIC_TREE -> ItemCatalog.MAGIC_LOGS
                WorldEntityType.OAK_TREE -> ItemCatalog.LOGS
                WorldEntityType.RUNITE_ROCK -> ItemCatalog.RUNITE_ORE
                else -> ItemCatalog.IRON_ORE
            }
            val xp = when (entity.type) {
                WorldEntityType.MAGIC_TREE -> 65
                WorldEntityType.RUNITE_ROCK -> 85
                else -> 35
            }
            if (addInventoryItem(reward, 1)) {
                emitGameMessage("You get some ${reward.name}.")
                awardXp(if (isWoodcutting) SkillType.WOODCUTTING else SkillType.MINING, xp)
                val q = _quest.value
                if (q.state == QuestState.IN_PROGRESS) {
                    if (reward.id == ItemCatalog.LOGS.id && q.logsGathered < q.logsRequired) {
                        _quest.value = q.copy(logsGathered = q.logsGathered + 1)
                    } else if (reward.id == ItemCatalog.IRON_ORE.id && q.oreMined < q.oreRequired) {
                        _quest.value = q.copy(oreMined = q.oreMined + 1)
                    }
                }
            }
            val respawnAt = System.currentTimeMillis() + 8000L
            _mainEntities.value = _mainEntities.value.map { if (it.id == entity.id) it.copy(isDepleted = true, respawnAt = respawnAt) else it }
            updatePlayer { it.copy(actionState = ActionState.IDLE.name) }
        }
    }

    private fun performNpcCombatExchange(target: WorldEntity, now: Long) {
        val weaponBonus = _equipment.value[EquipmentSlot.WEAPON]?.statBonus ?: 8
        val strLvl = _skills.value[SkillType.STRENGTH]?.currentLevel ?: 10
        val dmg = ServerCombatCalculator.rollPlayerMeleeHit(weaponBonus, strLvl, _activePrayers.value)

        emitAudioCue(AudioCueType.SWORD_SLASH)
        emitAudioCue(if (dmg == 0) AudioCueType.HIT_BLOCK else AudioCueType.HIT_IMPACT)
        spawnHitSplat(target.x, 2.2f, target.z, dmg, isBlock = dmg == 0)
        _adrenalinePercent.value = (_adrenalinePercent.value + 8).coerceAtMost(100)

        if (dmg > 0) {
            val xpSkill = when (_combatStyle.value) {
                CombatStyle.ACCURATE -> SkillType.ATTACK
                CombatStyle.AGGRESSIVE -> SkillType.STRENGTH
                CombatStyle.DEFENSIVE -> SkillType.DEFENCE
            }
            awardXp(xpSkill, dmg * 4)
            awardXp(SkillType.HITPOINTS, (dmg * 1.33f).toInt().coerceAtLeast(1))
        }

        val newHp = (target.hp - dmg).coerceAtLeast(0)
        if (newHp <= 0) {
            handleNpcDefeated(target, now)
            return
        }

        val isApex = target.type == WorldEntityType.DARK_KNIGHT_BOSS || target.type == WorldEntityType.CRIMSON_DRAKE
        val nextCount = target.bossAttackCount + 1
        val isCleave = isApex && nextCount % 4 == 0
        var cleaveUntil = target.cleaveWarningUntil
        var shout = target.shoutText
        var shoutUntil = target.shoutUntil
        if (isCleave) {
            cleaveUntil = now + 2200L
            shout = if (target.type == WorldEntityType.CRIMSON_DRAKE) "Ash and flame consume you!" else "Feel the wrath of the Dark Realm!"
            shoutUntil = now + 2800L
            emitGameMessage("${target.name}: $shout")
        }

        val tierRaw = ServerCombatCalculator.rollEnemyCounterHit(isApex, isCleave, _activePrayers.value)
        val tierScale = when (target.type) {
            WorldEntityType.BRIAR_GOBLIN -> 0.45f
            WorldEntityType.ASHEN_SKELETON -> 0.7f
            WorldEntityType.MOSS_GIANT -> 1.15f
            WorldEntityType.OBSIDIAN_GARGOYLE, WorldEntityType.SHADOW_WYVERN -> 1.35f
            else -> 1.0f
        }
        val enemyDmg = (tierRaw * tierScale).toInt()
        _mainEntities.value = _mainEntities.value.map {
            if (it.id == target.id) it.copy(hp = newHp, bossAttackCount = nextCount, cleaveWarningUntil = cleaveUntil, shoutText = shout, shoutUntil = shoutUntil)
            else it
        }
        applyDamageToLocalPlayer(enemyDmg)
    }

    private fun performPvpSwing(remote: Player) {
        val weaponBonus = _equipment.value[EquipmentSlot.WEAPON]?.statBonus ?: 8
        val dmg = Random.nextInt(2, (weaponBonus / 2 + 12).coerceAtLeast(8))
        emitAudioCue(AudioCueType.SWORD_SLASH)
        spawnHitSplat(remote.x, 2.2f, remote.y, dmg, isBlock = dmg == 0)
        scope.launch {
            firestoreManager.sendPvpHit(PvpEvent(attackerId = _currentPlayer.value.id, attackerName = _currentPlayer.value.name, targetId = remote.id, damage = dmg))
        }
        if (Random.nextFloat() < 0.25f) {
            emitGameMessage("You defeated ${remote.name} in the Wilderness and claimed a Loot Key!")
            _mainEntities.value = _mainEntities.value + WorldEntity(
                id = "loot_key_${System.currentTimeMillis()}",
                name = "Loot Key", type = WorldEntityType.GROUND_LOOT,
                x = remote.x, z = remote.y,
                actionLabel = "Take Loot Key",
                lootItems = listOf(ItemCatalog.LOOT_KEY to 1, ItemCatalog.COINS to 400),
                isRareBeam = true
            )
            activeCombatRemoteId = null
        }
    }

    private fun applyDamageToLocalPlayer(dmg: Int) {
        val plr = _currentPlayer.value
        spawnHitSplat(plr.x, 2.2f, plr.y, dmg, isBlock = dmg == 0)
        val newHp = (plr.hp - dmg).coerceAtLeast(0)
        if (newHp <= 0) {
            activeCombatEntityId = null
            activeCombatRemoteId = null
            _selectedTargetId.value = null
            walkQueue.clear()
            _currentPlayer.value = plr.copy(x = 0f, y = 0f, hp = plr.maxHp, actionState = ActionState.IDLE.name, isSkulled = false)
            _events.tryEmit(ServerEvent.WildernessThemeChanged(false))
            emitGameMessage("Oh dear, you are dead! You wake up safely at Eldergen Citadel path.")
            saveCurrentCharacter()
        } else {
            updatePlayer { it.copy(hp = newHp) }
        }
    }

    private fun handleNpcDefeated(target: WorldEntity, now: Long) {
        activeCombatEntityId = null
        updatePlayer { it.copy(actionState = ActionState.IDLE.name) }

        // Increment Bestiary kill count & update Slayer Task progress
        val kills = _bestiaryKills.value.toMutableMap()
        kills[target.type] = (kills[target.type] ?: 0) + 1
        _bestiaryKills.value = kills

        val task = _slayerTask.value
        if (task.monsterType == target.type && task.remaining > 0) {
            val left = task.remaining - 1
            if (left == 0) {
                val nextStreak = task.streak + 1
                val ptsEarned = 15 + (nextStreak % 5) * 5
                _slayerTask.value = task.copy(remaining = 0, streak = nextStreak, slayerPoints = task.slayerPoints + ptsEarned)
                awardXp(SkillType.DEFENCE, 220)
                emitGameMessage("Slayer Contract Complete! (+$ptsEarned Slayer Points, Streak $nextStreak). Open Slayer Hub to claim next contract.")
            } else {
                _slayerTask.value = task.copy(remaining = left)
            }
        }

        val isBoss = target.type == WorldEntityType.DARK_KNIGHT_BOSS || target.type == WorldEntityType.CRIMSON_DRAKE
        val respawnTime = if (isBoss) 30_000L else 10_000L

        val drops: List<Pair<Item, Int>> = when (target.type) {
            WorldEntityType.DARK_KNIGHT_BOSS -> listOf(ItemCatalog.DRAGON_SCIMITAR to 1, ItemCatalog.COINS to 2500)
            WorldEntityType.CRIMSON_DRAKE -> listOf(ItemCatalog.DRAKE_FANG to 1, ItemCatalog.SHARK to 2, ItemCatalog.COINS to 1800)
            WorldEntityType.SHADOW_WYVERN -> listOf(ItemCatalog.WYVERN_SCALE to 1, ItemCatalog.LAW_RUNE to 6, ItemCatalog.COINS to 850)
            WorldEntityType.OBSIDIAN_GARGOYLE -> listOf(ItemCatalog.OBSIDIAN_EDGE to 1, ItemCatalog.FIRE_RUNE to 15, ItemCatalog.COINS to 620)
            WorldEntityType.MOSS_GIANT -> listOf(ItemCatalog.RUNE_SCIMITAR to 1, ItemCatalog.SHARK to 1, ItemCatalog.COINS to 240)
            WorldEntityType.ASHEN_SKELETON -> listOf(ItemCatalog.BONES to 1, ItemCatalog.VANGUARD_HELM to 1, ItemCatalog.COINS to 140)
            WorldEntityType.BRIAR_GOBLIN -> listOf(ItemCatalog.BONES to 1, ItemCatalog.AIR_RUNE to 8, ItemCatalog.COINS to 45)
            else -> listOf(ItemCatalog.BONES to 1, ItemCatalog.COINS to Random.nextInt(35, 95))
        }

        val xpGain = when (target.type) {
            WorldEntityType.CRIMSON_DRAKE -> 620
            WorldEntityType.DARK_KNIGHT_BOSS -> 500
            WorldEntityType.SHADOW_WYVERN -> 340
            WorldEntityType.OBSIDIAN_GARGOYLE -> 260
            WorldEntityType.MOSS_GIANT -> 140
            WorldEntityType.ASHEN_SKELETON -> 80
            WorldEntityType.BRIAR_GOBLIN -> 35
            else -> 60
        }
        awardXp(SkillType.ATTACK, xpGain)
        if (isBoss) {
            awardXp(SkillType.STRENGTH, xpGain)
            val rareName = drops.first().first.name
            val msg = "GLOBAL DROP: ${_currentPlayer.value.name} defeated ${target.name} and received $rareName!"
            emitGameMessage(msg)
            scope.launch {
                firestoreManager.sendChatMessage(ChatMessage(senderId = "system", senderName = "World Broadcast", message = msg, channel = ChatChannel.PUBLIC))
            }
        } else if (target.type == WorldEntityType.CASTLE_GUARD) {
            val q = _quest.value
            if (q.state == QuestState.IN_PROGRESS && q.guardsDefeated < q.guardsRequired) {
                _quest.value = q.copy(guardsDefeated = q.guardsDefeated + 1)
            }
        }

        // Append into Session Loot Tracker
        val newRecords = drops.mapIndexed { idx, (item, qty) ->
            LootDropEntry(
                id = "loot_${now}_${idx}_${target.id}",
                sourceName = target.name,
                itemName = item.name,
                quantity = qty,
                estimatedGp = item.value * qty,
                isRare = isBoss || item.value >= 500L
            )
        }
        _lootTracker.value = (newRecords + _lootTracker.value).take(60)

        val rareBeam = isBoss || target.type == WorldEntityType.SHADOW_WYVERN || target.type == WorldEntityType.OBSIDIAN_GARGOYLE
        val loot = WorldEntity(
            id = "loot_${target.id}_$now",
            name = "${target.name} Drop",
            type = WorldEntityType.GROUND_LOOT,
            x = target.x,
            z = target.z,
            actionLabel = "Take ${drops.first().first.name}",
            lootItems = drops,
            isRareBeam = rareBeam
        )
        _mainEntities.value = _mainEntities.value.map {
            if (it.id == target.id) it.copy(hp = 0, isDepleted = true, respawnAt = now + respawnTime, shoutText = "") else it
        } + loot
    }

    private fun pickUpGroundLoot(entity: WorldEntity) {
        var allPicked = true
        entity.lootItems.forEach { (item, qty) -> if (!addInventoryItem(item, qty)) allPicked = false }
        emitAudioCue(AudioCueType.COIN_JINGLE)
        if (allPicked) _mainEntities.value = _mainEntities.value.filterNot { it.id == entity.id }
    }

    private fun activateAbility(abilityId: String) {
        val current = _abilities.value.toMutableList()
        val idx = current.indexOfFirst { it.id == abilityId }
        if (idx == -1 || current[idx].remainingCooldown > 0f) return
        val ab = current[idx]
        val target = activeCombatEntityId?.let { cid -> _mainEntities.value.find { it.id == cid && !it.isDepleted } }
        if (target == null) {
            emitGameMessage("Target a Castle Guard or Boss first to unleash ${ab.name}!")
            return
        }
        emitAudioCue(AudioCueType.SWORD_SLASH)
        emitAudioCue(AudioCueType.HIT_IMPACT)
        val dmg = Random.nextInt((ab.damage * 0.7f).toInt(), ab.damage + 1)
        spawnHitSplat(target.x, 2.3f, target.z, dmg, isBlock = false)
        awardXp(SkillType.STRENGTH, dmg * 4)
        val newHp = (target.hp - dmg).coerceAtLeast(0)
        if (newHp <= 0) handleNpcDefeated(target, System.currentTimeMillis())
        else _mainEntities.value = _mainEntities.value.map { if (it.id == target.id) it.copy(hp = newHp) else it }

        ab.remainingCooldown = ab.cooldownSeconds
        _abilities.value = current
        cooldownJobs[abilityId]?.cancel()
        cooldownJobs[abilityId] = scope.launch {
            while (ab.remainingCooldown > 0f) {
                delay(100L)
                ab.remainingCooldown = (ab.remainingCooldown - 0.1f).coerceAtLeast(0f)
                _abilities.value = current.toMutableList()
            }
        }
    }

    private fun togglePrayer(prayer: PrayerType) {
        val current = _activePrayers.value.toMutableSet()
        if (!current.remove(prayer)) {
            if (_currentPlayer.value.prayer <= 0) {
                emitGameMessage("You don't have enough Prayer points.")
                return
            }
            current.add(prayer)
            emitAudioCue(AudioCueType.PRAYER_CHIME)
        }
        _activePrayers.value = current
        updatePlayer { it.copy(activePrayer = current.firstOrNull()?.name ?: "") }
    }

    private fun respawnEntitiesIfReady(now: Long) {
        var changed = false
        val updated = _mainEntities.value.map { ent ->
            if (ent.isDepleted && ent.respawnAt > 0L && now >= ent.respawnAt) {
                changed = true
                ent.copy(isDepleted = false, hp = ent.maxHp, respawnAt = 0L, bossAttackCount = 0)
            } else if (ent.shoutText.isNotEmpty() && now > ent.shoutUntil) {
                changed = true
                ent.copy(shoutText = "")
            } else ent
        }
        if (changed) _mainEntities.value = updated
    }

    private fun processChatPacket(text: String, channel: ChatChannel) {
        if (text.isBlank()) return
        val now = System.currentTimeMillis()
        val msg = ChatMessage(
            id = "msg_$now", senderId = _currentPlayer.value.id,
            senderName = _currentPlayer.value.name, message = text.trim(),
            channel = channel, timestamp = now
        )
        if (channel == ChatChannel.PUBLIC) {
            updatePlayer { it.copy(publicChatText = text.trim(), publicChatTimestamp = now, lastActiveTimestamp = now) }
            syncPlayerToFirestore()
        }
        _chatMessages.value = (_chatMessages.value + msg).takeLast(80)
        if (channel == ChatChannel.PUBLIC || channel == ChatChannel.CLAN) {
            scope.launch { firestoreManager.sendChatMessage(msg) }
        }
    }

    // Internal bridges for ServerFeatureHandlers & ServerSocialAndMagicHandlers
    internal fun updatePlayer(block: (Player) -> Player) { _currentPlayer.value = block(_currentPlayer.value) }
    internal fun updateHouse(block: (HouseState) -> HouseState) {
        _houseState.value = block(_houseState.value)
        saveCurrentCharacter()
    }
    internal fun updateQuest(block: (QuestProgress) -> QuestProgress) {
        _quest.value = block(_quest.value)
        saveCurrentCharacter()
    }
    internal fun setHighAlchPending(pending: Boolean) { _highAlchPending.value = pending }
    internal fun setDialogue(d: DialogueState?) { _activeDialogue.value = d }
    internal fun clearDialogue() { _activeDialogue.value = null }
    internal fun setTradeSession(t: TradeSession?) { _activeTrade.value = t }
    internal fun setBuildHotspot(t: WorldEntityType?) { _buildHotspotPrompt.value = t }
    internal fun setPortalChamberModal(show: Boolean) { _showPortalChamberModal.value = show }
    internal fun setProjectiles(list: List<MagicProjectile>) { _projectiles.value = list }
    internal fun setCombatTarget(id: String) { activeCombatEntityId = id }
    internal fun setWildernessTheme(inWild: Boolean) { _events.tryEmit(ServerEvent.WildernessThemeChanged(inWild)) }
    internal fun setEquipmentAndInventory(eq: Map<EquipmentSlot, Item?>, inv: List<InventorySlot>) {
        _equipment.value = eq
        _inventory.value = inv
        val weaponName = eq[EquipmentSlot.WEAPON]?.name ?: "Unarmed"
        val armorName = eq[EquipmentSlot.BODY]?.name ?: "None"
        updatePlayer {
            it.copy(
                gold = ServerInventoryOps.totalCoins(inv),
                equippedWeapon = weaponName,
                equippedArmor = armorName
            )
        }
        saveCurrentCharacter()
    }
    internal fun setEquipmentMap(eq: Map<EquipmentSlot, Item?>) {
        _equipment.value = eq
        saveCurrentCharacter()
    }
    internal fun setInventoryAndBank(inv: List<InventorySlot>, bank: List<BankItem>) {
        _inventory.value = inv
        _bankItems.value = bank
        updatePlayer { it.copy(gold = ServerInventoryOps.totalCoins(inv)) }
        saveCurrentCharacter()
    }
    internal fun setBank(bank: List<BankItem>) {
        _bankItems.value = bank
        saveCurrentCharacter()
    }

    internal fun decrementOrClearSlot(slotIndex: Int) {
        val list = _inventory.value.toMutableList()
        val slot = list.getOrNull(slotIndex) ?: return
        val left = slot.quantity - 1
        list[slotIndex] = if (left > 0) slot.copy(quantity = left) else InventorySlot(slotIndex, null, 0)
        _inventory.value = list
        updatePlayer { it.copy(gold = ServerInventoryOps.totalCoins(list)) }
        saveCurrentCharacter()
    }

    internal fun addInventoryItem(item: Item, qty: Int): Boolean {
        val (ok, updated) = ServerInventoryOps.addItem(_inventory.value, item, qty)
        if (!ok) {
            emitGameMessage("Inventory is full!")
            return false
        }
        _inventory.value = updated
        updatePlayer { it.copy(gold = ServerInventoryOps.totalCoins(updated)) }
        saveCurrentCharacter()
        return true
    }

    internal fun removeInventoryItem(itemId: String, qty: Int): Boolean {
        val (ok, updated) = ServerInventoryOps.removeItem(_inventory.value, itemId, qty)
        if (!ok) return false
        _inventory.value = updated
        updatePlayer { it.copy(gold = ServerInventoryOps.totalCoins(updated)) }
        saveCurrentCharacter()
        return true
    }

    private fun swapInventorySlots(from: Int, to: Int) {
        val list = _inventory.value.toMutableList()
        if (from in list.indices && to in list.indices && from != to) {
            val temp = list[from]
            list[from] = list[to].copy(index = from)
            list[to] = temp.copy(index = to)
            _inventory.value = list
            saveCurrentCharacter()
        }
    }

    internal fun teleportPlayerDirect(x: Float, z: Float) {
        walkQueue.clear()
        updatePlayer { it.copy(x = x, y = z, actionState = ActionState.IDLE.name) }
        saveCurrentCharacter()
    }

    internal fun resolveNearestCombatTarget(): WorldEntity? {
        return activeCombatEntityId?.let { cid -> _mainEntities.value.find { it.id == cid && !it.isDepleted } }
            ?: _mainEntities.value.filter { BestiaryCatalog.isCombatCreature(it.type) && !it.isDepleted }
                .minByOrNull { dist(_currentPlayer.value.x, _currentPlayer.value.y, it.x, it.z) }
    }

    internal fun applyMagicDamageToNpc(targetId: String, dmg: Int, xp: Int) {
        val target = _mainEntities.value.find { it.id == targetId && !it.isDepleted } ?: return
        _selectedTargetId.value = target.id
        spawnHitSplat(target.x, 2.3f, target.z, dmg, isBlock = false)
        awardXp(SkillType.MAGIC, xp)
        emitAudioCue(AudioCueType.HIT_IMPACT)
        val newHp = (target.hp - dmg).coerceAtLeast(0)
        if (newHp <= 0) handleNpcDefeated(target, System.currentTimeMillis())
        else _mainEntities.value = _mainEntities.value.map { if (it.id == targetId) it.copy(hp = newHp) else it }
    }

    internal fun completeStarterQuest() {
        _quest.value = _quest.value.copy(state = QuestState.COMPLETED, questPoints = _quest.value.questPoints + 1)
        addInventoryItem(ItemCatalog.COINS, 500)
        awardXp(SkillType.ATTACK, 250)
        awardXp(SkillType.STRENGTH, 250)
        emitAudioCue(AudioCueType.QUEST_COMPLETE_FANFARE)
        _showQuestCompleteBanner.value = true
        emitGameMessage("Quest Complete: The Castle Gate Threat! (+500 Coins, +250 Attack/Strength XP, +1 QP)")
        saveCurrentCharacter()
    }

    internal fun awardXp(skill: SkillType, amount: Int) {
        if (amount <= 0) return
        val map = _skills.value.toMutableMap()
        val prev = map[skill] ?: return
        val newXp = prev.xp + amount
        val newLevel = XpCurve.levelForXp(newXp)
        val leveledUp = newLevel > prev.baseLevel
        map[skill] = prev.copy(currentLevel = newLevel, baseLevel = newLevel, xp = newXp, lastLevelUpAt = if (leveledUp) System.currentTimeMillis() else prev.lastLevelUpAt)
        _skills.value = map
        _sessionTotalXp.value += amount.toLong()
        _xpDrops.value = _xpDrops.value + XpDrop("xp_${System.nanoTime()}", skill, amount)

        if (leveledUp) {
            emitAudioCue(AudioCueType.LEVEL_UP_FANFARE)
            emitGameMessage("Congratulations, you just advanced a ${skill.displayName} level! Your ${skill.displayName} level is now $newLevel.")
            if (skill == SkillType.HITPOINTS) updatePlayer { it.copy(hp = newLevel * 10, maxHp = newLevel * 10) }
            else if (skill == SkillType.PRAYER) updatePlayer { it.copy(prayer = newLevel * 10, maxPrayer = newLevel * 10) }
            updatePlayer { it.copy(combatLevel = ServerCombatCalculator.calculateCombatLevel(map)) }
        }
        saveCurrentCharacter()
    }

    internal fun spawnHitSplat(wx: Float, wy: Float, wz: Float, dmg: Int, isBlock: Boolean, isHeal: Boolean = false) {
        _hitSplats.value = _hitSplats.value + HitSplat("hit_${System.nanoTime()}", wx, wy, wz, dmg, isBlock, isHeal)
    }

    internal fun emitAudioCue(cue: AudioCueType) { _events.tryEmit(ServerEvent.AudioCue(cue)) }

    internal fun emitGameMessage(text: String) {
        val msg = ChatMessage("game_${System.nanoTime()}", "server", "Game", text, ChatChannel.GAME, System.currentTimeMillis())
        _chatMessages.value = (_chatMessages.value + msg).takeLast(80)
    }

    fun getWildernessLevel(): Int {
        if (_houseState.value.inHouse) return 0
        val z = _currentPlayer.value.y
        if (z >= -28f) return 0
        return (((-28f - z) / 2f).toInt() + 1).coerceIn(1, 10)
    }

    private fun closeModals() {
        _showBankModal.value = false
        _showShopModal.value = false
        _showGeModal.value = false
        _buildHotspotPrompt.value = null
        _showPortalChamberModal.value = false
        _showWildernessWarning.value = false
        _remoteActionPrompt.value = null
    }

    private fun dist(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x1 - x2
        val dz = z1 - z2
        return sqrt(dx * dx + dz * dz)
    }
}
