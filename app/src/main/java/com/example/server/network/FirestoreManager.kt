package com.example.server.network

import android.util.Log
import com.example.server.model.ChatMessage
import com.example.server.model.MarketListing
import com.example.server.model.Player
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class PvpEvent(
    val id: String = "",
    val attackerId: String = "",
    val attackerName: String = "",
    val targetId: String = "",
    val damage: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

class FirestoreManager(databaseId: String = "") {
    private val db: FirebaseFirestore = if (databaseId.isNotBlank()) {
        FirebaseFirestore.getInstance(databaseId)
    } else {
        FirebaseFirestore.getInstance()
    }

    suspend fun savePlayer(player: Player) {
        try {
            if (player.id.isNotEmpty()) {
                db.collection("players").document(player.id).set(player).await()
            }
        } catch (e: Exception) {
            Log.e("FirestoreManager", "Error saving player", e)
        }
    }

    fun listenToPlayers(): Flow<List<Player>> = callbackFlow {
        val listener = db.collection("players")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val now = System.currentTimeMillis()
                    // Automatically prune stale sessions inactive for > 15 seconds
                    val activePlayers = snapshot.documents
                        .mapNotNull { it.toObject(Player::class.java) }
                        .filter { now - it.lastActiveTimestamp <= 15_000L }
                    trySend(activePlayers)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun sendChatMessage(message: ChatMessage) {
        try {
            db.collection("chat").add(message).await()
        } catch (e: Exception) {
            Log.e("FirestoreManager", "Error sending chat", e)
        }
    }

    fun listenToChat(): Flow<List<ChatMessage>> = callbackFlow {
        val listener = db.collection("chat")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val messages = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(ChatMessage::class.java)?.copy(id = doc.id)
                    }
                    trySend(messages.reversed())
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun createMarketListing(listing: MarketListing) {
        try {
            db.collection("market").add(listing).await()
        } catch (e: Exception) {
            Log.e("FirestoreManager", "Error creating market listing", e)
        }
    }

    fun listenToMarket(): Flow<List<MarketListing>> = callbackFlow {
        val listener = db.collection("market")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val listings = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(MarketListing::class.java)?.copy(id = doc.id)
                    }
                    trySend(listings)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun removeMarketListing(id: String) {
        try {
            if (id.isNotBlank()) {
                db.collection("market").document(id).delete().await()
            }
        } catch (e: Exception) {
            Log.e("FirestoreManager", "Error removing market listing", e)
        }
    }

    suspend fun sendPvpHit(event: PvpEvent) {
        try {
            db.collection("pvp_events").add(event).await()
        } catch (e: Exception) {
            Log.e("FirestoreManager", "Error sending PvP event", e)
        }
    }

    fun listenToPvpHits(localPlayerId: String): Flow<List<PvpEvent>> = callbackFlow {
        val listener = db.collection("pvp_events")
            .whereEqualTo("targetId", localPlayerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val now = System.currentTimeMillis()
                    val recent = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(PvpEvent::class.java)?.copy(id = doc.id)
                    }.filter { now - it.timestamp < 4000L }
                    trySend(recent)
                }
            }
        awaitClose { listener.remove() }
    }
}
