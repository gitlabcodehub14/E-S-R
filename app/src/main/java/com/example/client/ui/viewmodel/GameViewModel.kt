package com.example.client.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.client.audio.RetroAudioEngine
import com.example.client.engine.gl.RaycastResult
import com.example.server.RspsServerSource
import com.example.server.characters.CharacterAuthResult
import com.example.server.characters.CharacterFileManager
import com.example.server.model.*
import com.example.server.network.AudioCueType
import com.example.server.network.ClientPacket
import com.example.server.network.FirestoreManager
import com.example.server.network.ServerEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Thin Android Client Controller bridging Compose UI / OpenGL ES 2.0 Viewport
 * with the authoritative RspsServerSource via ClientPacket & ServerEvent streams.
 */
class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val characterFileManager = CharacterFileManager(application.filesDir)
    private val firestoreManager = FirestoreManager(
        databaseId = runCatching { application.getString(R.string.firestore_database_id) }.getOrDefault("")
    )
    private val serverSource = RspsServerSource(viewModelScope, firestoreManager, characterFileManager)
    val audioEngine = RetroAudioEngine()

    private val _screenFlow = MutableStateFlow(ScreenFlowState.LOGIN)
    val screenFlow: StateFlow<ScreenFlowState> = _screenFlow.asStateFlow()

    private val _loadingProgress = MutableStateFlow(0f)
    val loadingProgress: StateFlow<Float> = _loadingProgress.asStateFlow()

    private val _loadingStatus = MutableStateFlow("Connecting to update server...")
    val loadingStatus: StateFlow<String> = _loadingStatus.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _musicEnabled = MutableStateFlow(true)
    val musicEnabled: StateFlow<Boolean> = _musicEnabled.asStateFlow()

    private val _sfxEnabled = MutableStateFlow(true)
    val sfxEnabled: StateFlow<Boolean> = _sfxEnabled.asStateFlow()

    private val _connectionLost = MutableStateFlow(false)
    val connectionLost: StateFlow<Boolean> = _connectionLost.asStateFlow()

    private val connectivityManager: ConnectivityManager? = runCatching {
        application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }.getOrNull()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onLost(network: Network) {
            _connectionLost.value = true
            serverSource.handleDisconnect("Internet connection dropped", endSession = false)
        }

        override fun onUnavailable() {
            _connectionLost.value = true
            serverSource.handleDisconnect("Network unavailable", endSession = false)
        }

        override fun onAvailable(network: Network) {
            if (_connectionLost.value) {
                _connectionLost.value = false
                serverSource.onConnectionRestored()
            }
        }
    }

    private val shutdownHook = Thread {
        serverSource.saveCurrentCharacter()
    }

    // Authoritative Server-Synced StateFlows
    val gameMode: StateFlow<GameMode> = serverSource.gameMode
    val currentPlayer: StateFlow<Player> = serverSource.currentPlayer
    val otherPlayers: StateFlow<List<Player>> = serverSource.otherPlayers
    val skills: StateFlow<Map<SkillType, SkillProgress>> = serverSource.skills
    val inventory: StateFlow<List<InventorySlot>> = serverSource.inventory
    val equipment: StateFlow<Map<EquipmentSlot, Item?>> = serverSource.equipment
    val bankItems: StateFlow<List<BankItem>> = serverSource.bankItems
    val houseState: StateFlow<HouseState> = serverSource.houseState
    val activeEntities: StateFlow<List<WorldEntity>> = serverSource.activeEntities
    val chatMessages: StateFlow<List<ChatMessage>> = serverSource.chatMessages
    val marketListings: StateFlow<List<MarketListing>> = serverSource.marketListings
    val abilities: StateFlow<List<CombatAbility>> = serverSource.abilities
    val combatStyle: StateFlow<CombatStyle> = serverSource.combatStyle
    val activePrayers: StateFlow<Set<PrayerType>> = serverSource.activePrayers
    val quest: StateFlow<QuestProgress> = serverSource.quest
    val hoverContextText: StateFlow<String> = serverSource.hoverContextText
    val hitSplats: StateFlow<List<HitSplat>> = serverSource.hitSplats
    val xpDrops: StateFlow<List<XpDrop>> = serverSource.xpDrops
    val projectiles: StateFlow<List<MagicProjectile>> = serverSource.projectiles
    val activeDialogue: StateFlow<DialogueState?> = serverSource.activeDialogue
    val showBankModal: StateFlow<Boolean> = serverSource.showBankModal
    val showShopModal: StateFlow<Boolean> = serverSource.showShopModal
    val showGeModal: StateFlow<Boolean> = serverSource.showGeModal
    val showQuestCompleteBanner: StateFlow<Boolean> = serverSource.showQuestCompleteBanner
    val showWildernessWarning: StateFlow<Boolean> = serverSource.showWildernessWarning
    val highAlchPending: StateFlow<Boolean> = serverSource.highAlchPending
    val buildHotspotPrompt: StateFlow<WorldEntityType?> = serverSource.buildHotspotPrompt
    val showPortalChamberModal: StateFlow<Boolean> = serverSource.showPortalChamberModal
    val activeTrade: StateFlow<TradeSession?> = serverSource.activeTrade
    val remoteActionPrompt: StateFlow<Player?> = serverSource.remoteActionPrompt

    init {
        runCatching { connectivityManager?.registerDefaultNetworkCallback(networkCallback) }
        runCatching { Runtime.getRuntime().addShutdownHook(shutdownHook) }
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { serverSource.saveCurrentCharacter() }
            prevHandler?.uncaughtException(thread, throwable)
        }

        viewModelScope.launch {
            serverSource.events.collect { event ->
                when (event) {
                    is ServerEvent.WildernessThemeChanged -> audioEngine.isWildernessTheme = event.inWilderness
                    is ServerEvent.AudioCue -> dispatchAudioCue(event.cue)
                }
            }
        }
    }

    private fun dispatchAudioCue(cue: AudioCueType) {
        when (cue) {
            AudioCueType.SWORD_SLASH -> audioEngine.playSwordSlash()
            AudioCueType.HIT_IMPACT -> audioEngine.playHitImpact(false)
            AudioCueType.HIT_BLOCK -> audioEngine.playHitImpact(true)
            AudioCueType.WOOD_CHOP -> audioEngine.playWoodChop()
            AudioCueType.MINING_CLINK -> audioEngine.playMiningClink()
            AudioCueType.COIN_JINGLE -> audioEngine.playCoinJingle()
            AudioCueType.EAT_FOOD -> audioEngine.playEatFood()
            AudioCueType.PRAYER_CHIME -> audioEngine.playPrayerChime()
            AudioCueType.MAGIC_CAST -> audioEngine.playMagicCast()
            AudioCueType.HAMMER_BUILD -> audioEngine.playHammerBuild()
            AudioCueType.LEVEL_UP_FANFARE -> audioEngine.playLevelUpFanfare()
            AudioCueType.QUEST_COMPLETE_FANFARE -> audioEngine.playQuestCompleteFanfare()
        }
    }

    // ==================== AUTH & LOADING FLOW ====================

    fun clearAuthError() {
        if (_authError.value != null) {
            _authError.value = null
        }
    }

    fun login(username: String, password: String, mode: GameMode) {
        if (_screenFlow.value != ScreenFlowState.LOGIN) return
        when (val result = serverSource.authenticateAccount(username, password, mode)) {
            is CharacterAuthResult.Error -> _authError.value = result.message
            is CharacterAuthResult.Success -> beginWorldLaunch(result.saveFile.username)
        }
    }

    fun createAccount(username: String, password: String, confirm: String, mode: GameMode) {
        if (_screenFlow.value != ScreenFlowState.LOGIN) return
        if (password != confirm) {
            _authError.value = "Passwords do not match."
            return
        }
        when (val result = serverSource.registerAccount(username, password, mode)) {
            is CharacterAuthResult.Error -> _authError.value = result.message
            is CharacterAuthResult.Success -> beginWorldLaunch(result.saveFile.username)
        }
    }

    private fun beginWorldLaunch(username: String) {
        if (_screenFlow.value != ScreenFlowState.LOGIN) return
        _authError.value = null
        _screenFlow.value = ScreenFlowState.LOADING

        viewModelScope.launch {
            val stages = listOf(
                0.20f to "Connecting to Eldergen Server...",
                0.50f to "Loading character '$username' from server/characters/...",
                0.80f to "Syncing server collision map...",
                1.00f to "Entering Eldergen..."
            )
            for ((prog, msg) in stages) {
                _loadingStatus.value = msg
                _loadingProgress.value = prog
                delay(480L)
            }
            serverSource.activateWorldSession()
            audioEngine.musicEnabled = _musicEnabled.value
            _screenFlow.value = ScreenFlowState.IN_GAME
            audioEngine.startMusic()
        }
    }

    fun logout() {
        serverSource.logoutAndSave()
        audioEngine.isWildernessTheme = false
        audioEngine.musicEnabled = false
        _connectionLost.value = false
        _authError.value = null
        _loadingProgress.value = 0f
        _screenFlow.value = ScreenFlowState.LOGIN
    }

    fun onLifecycleDisconnect() {
        if (_screenFlow.value == ScreenFlowState.IN_GAME) {
            serverSource.handleDisconnect("Session paused", endSession = false)
        } else {
            serverSource.saveCurrentCharacter()
        }
    }

    // ==================== CLIENT-TO-SERVER PACKET DISPATCHERS ====================

    fun handleWorldRaycast(result: RaycastResult) {
        when (result) {
            is RaycastResult.GroundHit -> serverSource.handlePacket(ClientPacket.WalkPacket(result.x, result.z))
            is RaycastResult.EntityHit -> serverSource.handlePacket(ClientPacket.InteractEntityPacket(result.entity.id))
            is RaycastResult.RemotePlayerHit -> serverSource.handlePacket(ClientPacket.PromptRemotePlayerPacket(result.player.id))
        }
    }

    fun interactWithRemotePlayer(remote: Player, attack: Boolean) =
        serverSource.handlePacket(ClientPacket.RemotePlayerActionPacket(remote.id, attack))

    fun setGameMode(mode: GameMode) =
        serverSource.handlePacket(ClientPacket.SwitchGameModePacket(mode))

    fun toggleMusic(enabled: Boolean) {
        _musicEnabled.value = enabled
        audioEngine.musicEnabled = enabled
    }

    fun toggleSfx(enabled: Boolean) {
        _sfxEnabled.value = enabled
        audioEngine.sfxEnabled = enabled
    }

    fun toggleBuildingMode(enabled: Boolean) =
        serverSource.handlePacket(ClientPacket.ToggleBuildingModePacket(enabled))

    fun activateAbility(abilityId: String) =
        serverSource.handlePacket(ClientPacket.ActivateAbilityPacket(abilityId))

    fun setCombatStyle(style: CombatStyle) =
        serverSource.handlePacket(ClientPacket.SetCombatStylePacket(style))

    fun swapInventorySlots(fromIndex: Int, toIndex: Int) =
        serverSource.handlePacket(ClientPacket.SwapInventoryPacket(fromIndex, toIndex))

    fun handleInventorySlotTap(slotIndex: Int) =
        serverSource.handlePacket(ClientPacket.InventorySlotTapPacket(slotIndex))

    fun unequipSlot(slot: EquipmentSlot) =
        serverSource.handlePacket(ClientPacket.UnequipSlotPacket(slot))

    fun closeModals() =
        serverSource.handlePacket(ClientPacket.DismissModalsPacket)

    fun dismissQuestBanner() =
        serverSource.handlePacket(ClientPacket.DismissQuestBannerPacket)

    fun depositInventoryToBank() =
        serverSource.handlePacket(ClientPacket.BankDepositAllPacket)

    fun withdrawFromBank(bankItem: BankItem, qty: Int = 1) =
        serverSource.handlePacket(ClientPacket.BankWithdrawPacket(bankItem.item.id, qty))

    fun buyShopItem(item: Item) =
        serverSource.handlePacket(ClientPacket.ShopBuyPacket(item))

    fun sellInventorySlotToShop(slotIndex: Int) =
        serverSource.handlePacket(ClientPacket.ShopSellPacket(slotIndex))

    fun postGeOffer(slotIndex: Int, item: Item, quantity: Int, pricePerUnit: Long, isBuyOffer: Boolean) =
        serverSource.handlePacket(ClientPacket.GePostOfferPacket(slotIndex, item, quantity, pricePerUnit, isBuyOffer))

    fun fulfillOrCollectGeListing(listing: MarketListing) =
        serverSource.handlePacket(ClientPacket.GeFulfillOrCollectPacket(listing))

    fun addTradeOfferItem(item: Item) =
        serverSource.handlePacket(ClientPacket.TradeAddItemPacket(item))

    fun removeTradeOfferItem(item: Item) =
        serverSource.handlePacket(ClientPacket.TradeRemoveItemPacket(item))

    fun acceptTradeStep() =
        serverSource.handlePacket(ClientPacket.TradeAcceptStepPacket)

    fun declineTrade() =
        serverSource.handlePacket(ClientPacket.TradeDeclinePacket)

    fun togglePrayer(prayer: PrayerType) =
        serverSource.handlePacket(ClientPacket.TogglePrayerPacket(prayer))

    fun castSpell(spell: SpellType) =
        serverSource.handlePacket(ClientPacket.CastSpellPacket(spell))

    fun buildPohFurniture(type: WorldEntityType, gilded: Boolean = false) =
        serverSource.handlePacket(ClientPacket.PohBuildPacket(type, gilded))

    fun teleportFromPortalChamber(toWildernessEdge: Boolean) =
        serverSource.handlePacket(ClientPacket.PortalTeleportPacket(toWildernessEdge))

    fun sendChatMessage(text: String, channel: ChatChannel = ChatChannel.PUBLIC) =
        serverSource.handlePacket(ClientPacket.SendChatPacket(text, channel))

    fun getWildernessLevel(): Int = serverSource.getWildernessLevel()

    override fun onCleared() {
        serverSource.saveCurrentCharacter()
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        runCatching { Runtime.getRuntime().removeShutdownHook(shutdownHook) }
        super.onCleared()
        audioEngine.release()
    }
}
