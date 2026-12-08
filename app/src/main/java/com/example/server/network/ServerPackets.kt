package com.example.server.network

import com.example.server.model.*

/**
 * Client-to-Server Opcodes / Packets dispatched from the thin Android Client to RspsServerSource.
 */
sealed class ClientPacket {
    data class WalkPacket(val targetX: Float, val targetZ: Float) : ClientPacket()
    data class InteractEntityPacket(val entityId: String) : ClientPacket()
    data class PromptRemotePlayerPacket(val remotePlayerId: String) : ClientPacket()
    data class RemotePlayerActionPacket(val remotePlayerId: String, val attack: Boolean) : ClientPacket()
    data class ActivateAbilityPacket(val abilityId: String) : ClientPacket()
    data class SetCombatStylePacket(val style: CombatStyle) : ClientPacket()
    data class TogglePrayerPacket(val prayer: PrayerType) : ClientPacket()
    data class CastSpellPacket(val spell: SpellType) : ClientPacket()
    data class InventorySlotTapPacket(val slotIndex: Int) : ClientPacket()
    data class EatFoodPacket(val slotIndex: Int) : ClientPacket()
    data class SwapInventoryPacket(val fromIndex: Int, val toIndex: Int) : ClientPacket()
    data class UnequipSlotPacket(val slot: EquipmentSlot) : ClientPacket()
    data object BankDepositAllPacket : ClientPacket()
    data class BankWithdrawPacket(val itemId: String, val quantity: Int) : ClientPacket()
    data class ShopBuyPacket(val item: Item) : ClientPacket()
    data class ShopSellPacket(val slotIndex: Int) : ClientPacket()
    data class GePostOfferPacket(
        val slotIndex: Int,
        val item: Item,
        val quantity: Int,
        val pricePerUnit: Long,
        val isBuyOffer: Boolean
    ) : ClientPacket()
    data class GeFulfillOrCollectPacket(val listing: MarketListing) : ClientPacket()
    data class TradeAddItemPacket(val item: Item) : ClientPacket()
    data class TradeRemoveItemPacket(val item: Item) : ClientPacket()
    data object TradeAcceptStepPacket : ClientPacket()
    data object TradeDeclinePacket : ClientPacket()
    data class PohBuildPacket(val hotspotType: WorldEntityType, val gilded: Boolean) : ClientPacket()
    data class PortalTeleportPacket(val toWildernessEdge: Boolean) : ClientPacket()
    data class SendChatPacket(val text: String, val channel: ChatChannel) : ClientPacket()
    data class SwitchGameModePacket(val mode: GameMode) : ClientPacket()
    data class ToggleBuildingModePacket(val enabled: Boolean) : ClientPacket()
    data object RequestNewSlayerTaskPacket : ClientPacket()
    data class SwitchRealmWorldPacket(val worldNumber: Int) : ClientPacket()
    data class SyncPluginPacket(val pluginId: String, val enabled: Boolean) : ClientPacket()
    data class SwitchHudLayoutPacket(val layoutMode: HudLayoutMode) : ClientPacket()
    data object DismissModalsPacket : ClientPacket()
    data object DismissQuestBannerPacket : ClientPacket()
}

enum class AudioCueType {
    SWORD_SLASH,
    HIT_IMPACT,
    HIT_BLOCK,
    WOOD_CHOP,
    MINING_CLINK,
    COIN_JINGLE,
    EAT_FOOD,
    PRAYER_CHIME,
    MAGIC_CAST,
    HAMMER_BUILD,
    LEVEL_UP_FANFARE,
    QUEST_COMPLETE_FANFARE
}

/**
 * Server-to-Client Push Events emitted by RspsServerSource.
 */
sealed class ServerEvent {
    data class AudioCue(val cue: AudioCueType) : ServerEvent()
    data class WildernessThemeChanged(val inWilderness: Boolean) : ServerEvent()
}

/**
 * Bridges internal Kotlin packets with the cross-platform [Protocol] wire format in `:shared`.
 */
object PacketProtocolBridge {
    fun toSharedPacket(packet: ClientPacket): com.example.shared.Protocol.Packet? = when (packet) {
        is ClientPacket.WalkPacket ->
            com.example.shared.Protocol.PlayerMovePacket(packet.targetX, 0f, packet.targetZ, 0f, true)
        is ClientPacket.SendChatPacket ->
            com.example.shared.Protocol.ChatMessagePacket(
                packet.channel.ordinal,
                "local",
                packet.text,
                System.currentTimeMillis()
            )
        is ClientPacket.InteractEntityPacket ->
            com.example.shared.Protocol.ActionCommandPacket(1, packet.entityId, 0f, 0f, 0)
        is ClientPacket.SyncPluginPacket ->
            com.example.shared.Protocol.PluginSyncPacket(packet.pluginId, packet.enabled, "{}")
        is ClientPacket.SwitchHudLayoutPacket ->
            com.example.shared.Protocol.UiFrameCommandPacket("hud_root", 1, packet.layoutMode.name)
        is ClientPacket.SwitchRealmWorldPacket ->
            com.example.shared.Protocol.ClanEventPacket("Eldergen", "local", packet.worldNumber, "World Hop")
        else -> null
    }
}
