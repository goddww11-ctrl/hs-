package com.example.data

import android.content.Context
import com.example.R
import com.example.game.model.CardCatalog
import com.example.game.model.HeroClass
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

interface TavernDataSource {
    fun observeProfile(userId: String): Flow<PlayerProfile?>
    suspend fun ensureProfileInitialized(displayNameHint: String?): Result<Unit>
    suspend fun selectHeroAndDeck(heroClass: HeroClass, deckId: String): Result<Unit>
    suspend fun craftCard(cardId: String, cost: Long, currentProfile: PlayerProfile): Result<Unit>
    fun observeDecks(userId: String): Flow<List<CustomDeck>>
    suspend fun saveDeck(
        deckId: String?,
        name: String,
        heroClass: HeroClass,
        cardIds: List<String>
    ): Result<String>
    suspend fun deleteDeck(deckId: String): Result<Unit>
    fun observeMatchHistory(userId: String): Flow<List<MatchRecord>>
    suspend fun recordMatchOutcome(
        currentProfile: PlayerProfile?,
        heroClass: HeroClass,
        opponentName: String,
        opponentClass: HeroClass,
        mode: String,
        won: Boolean,
        turns: Int,
        damageDealt: Int,
        goldEarned: Int,
        bossId: String?
    ): Result<Unit>
}

class PlayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : TavernDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Требуется вход через Google для работы с данными.")

    override fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        if (uid != userId) throw IllegalStateException("Несоответствие пользователя")
        val docRef = db.collection("users").document(uid)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        PlayerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun ensureProfileInitialized(displayNameHint: String?): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayNameHint
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?.take(50)
                    ?: "Герой Таверны"
                val starterCards = CardCatalog.starterUnlockedIds().take(100)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "gold" to 120L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "winStreak" to 0L,
                    "selectedHeroId" to HeroClass.WARRIOR.name,
                    "selectedDeckId" to "starter_warrior",
                    "unlockedCardIds" to starterCards,
                    "defeatedBossIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun selectHeroAndDeck(heroClass: HeroClass, deckId: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            require(deckId.isNotBlank() && deckId.length <= 128) { "Некорректный ID колоды" }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "selectedHeroId" to heroClass.name,
                    "selectedDeckId" to deckId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun craftCard(cardId: String, cost: Long, currentProfile: PlayerProfile): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            require(cardId.isNotBlank()) { "ID карты не может быть пустым" }
            require(cost >= 0L && currentProfile.gold >= cost) { "Недостаточно золота" }
            val updatedCards = (currentProfile.unlockedCardIds + cardId).distinct().take(100)
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "gold" to (currentProfile.gold - cost).coerceAtLeast(0L),
                    "unlockedCardIds" to updatedCards,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override fun observeDecks(userId: String): Flow<List<CustomDeck>> = flow {
        val uid = requireUserId()
        if (uid != userId) throw IllegalStateException("Несоответствие пользователя")
        val path = "users/$uid/decks"
        emitAll(
            db.collection("users").document(uid).collection("decks")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomDeck::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun saveDeck(
        deckId: String?,
        name: String,
        heroClass: HeroClass,
        cardIds: List<String>
    ): Result<String> {
        var path = "users/unknown/decks"
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim().take(40)
            require(trimmedName.isNotEmpty()) { "Название колоды не может быть пустым" }
            require(cardIds.isNotEmpty() && cardIds.size <= 20) { "Колода должна содержать от 1 до 20 карт" }

            val colRef = db.collection("users").document(uid).collection("decks")
            if (deckId.isNullOrBlank()) {
                val docRef = colRef.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to trimmedName,
                        "heroClass" to heroClass.name,
                        "cardIds" to cardIds,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            } else {
                val docRef = colRef.document(deckId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to trimmedName,
                        "heroClass" to heroClass.name,
                        "cardIds" to cardIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(deckId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (deckId == null) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteDeck(deckId: String): Result<Unit> {
        var path = "users/unknown/decks/$deckId"
        return try {
            val uid = requireUserId()
            require(deckId.isNotBlank()) { "Некорректный ID колоды" }
            val docRef = db.collection("users").document(uid).collection("decks").document(deckId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override fun observeMatchHistory(userId: String): Flow<List<MatchRecord>> = flow {
        val uid = requireUserId()
        if (uid != userId) throw IllegalStateException("Несоответствие пользователя")
        val path = "users/$uid/match_history"
        emitAll(
            db.collection("users").document(uid).collection("match_history")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MatchRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun recordMatchOutcome(
        currentProfile: PlayerProfile?,
        heroClass: HeroClass,
        opponentName: String,
        opponentClass: HeroClass,
        mode: String,
        won: Boolean,
        turns: Int,
        damageDealt: Int,
        goldEarned: Int,
        bossId: String?
    ): Result<Unit> {
        var path = "users/unknown/match_history"
        return try {
            val uid = requireUserId()
            val historyRef = db.collection("users").document(uid).collection("match_history").document()
            path = historyRef.path
            val safeOpponent = opponentName.trim().take(60).ifEmpty { "Противник" }
            val safeTurns = turns.coerceIn(1, 200).toLong()
            val safeDmg = damageDealt.coerceIn(0, 5000).toLong()
            val safeGold = goldEarned.coerceIn(0, 1000).toLong()

            val batch = db.batch()
            batch.set(
                historyRef,
                mapOf(
                    "userId" to uid,
                    "heroClass" to heroClass.name,
                    "opponentName" to safeOpponent,
                    "opponentClass" to opponentClass.name,
                    "mode" to if (mode == "CAMPAIGN") "CAMPAIGN" else "DUEL",
                    "won" to won,
                    "turns" to safeTurns,
                    "damageDealt" to safeDmg,
                    "goldEarned" to safeGold,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            if (currentProfile != null) {
                val userRef = db.collection("users").document(uid)
                val updatedBosses = if (won && bossId != null) {
                    (currentProfile.defeatedBossIds + bossId).distinct().take(20)
                } else {
                    currentProfile.defeatedBossIds
                }
                batch.update(
                    userRef,
                    mapOf(
                        "gold" to (currentProfile.gold + safeGold).coerceAtMost(1000000L),
                        "wins" to (currentProfile.wins + if (won) 1L else 0L).coerceAtMost(100000L),
                        "losses" to (currentProfile.losses + if (!won) 1L else 0L).coerceAtMost(100000L),
                        "winStreak" to (if (won) currentProfile.winStreak + 1L else 0L).coerceAtMost(10000L),
                        "defeatedBossIds" to updatedBosses,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
