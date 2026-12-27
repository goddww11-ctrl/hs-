package com.example.data

import com.example.game.model.CardCatalog
import com.example.game.model.HeroClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * In-memory session repository for Guest / Preview mode ("Посмотреть без входа").
 * Keeps all exploration, deck building, and match previews transient in memory
 * without touching Firestore or requiring authentication.
 */
class GuestSessionRepository : TavernDataSource {

    private val profileFlow = MutableStateFlow<PlayerProfile?>(
        PlayerProfile(
            id = GUEST_USER_ID,
            userId = GUEST_USER_ID,
            displayName = "Гость Таверны",
            gold = 120L,
            wins = 0L,
            losses = 0L,
            winStreak = 0L,
            selectedHeroId = HeroClass.WARRIOR.name,
            selectedDeckId = "starter_warrior",
            unlockedCardIds = CardCatalog.starterUnlockedIds()
        )
    )

    private val decksFlow = MutableStateFlow<List<CustomDeck>>(emptyList())
    private val historyFlow = MutableStateFlow<List<MatchRecord>>(emptyList())

    override fun observeProfile(userId: String): Flow<PlayerProfile?> = profileFlow.asStateFlow()

    override suspend fun ensureProfileInitialized(displayNameHint: String?): Result<Unit> =
        Result.success(Unit)

    override suspend fun selectHeroAndDeck(heroClass: HeroClass, deckId: String): Result<Unit> {
        if (deckId.isBlank() || deckId.length > 128) {
            return Result.failure(IllegalArgumentException("Некорректный ID колоды"))
        }
        profileFlow.update { current ->
            current?.copy(
                selectedHeroId = heroClass.name,
                selectedDeckId = deckId
            )
        }
        return Result.success(Unit)
    }

    override suspend fun craftCard(
        cardId: String,
        cost: Long,
        currentProfile: PlayerProfile
    ): Result<Unit> {
        if (cardId.isBlank()) return Result.failure(IllegalArgumentException("ID карты не может быть пустым"))
        if (cost < 0L || currentProfile.gold < cost) {
            return Result.failure(IllegalArgumentException("Недостаточно золота"))
        }
        profileFlow.update { current ->
            current?.copy(
                gold = (current.gold - cost).coerceAtLeast(0L),
                unlockedCardIds = (current.unlockedCardIds + cardId).distinct().take(100)
            )
        }
        return Result.success(Unit)
    }

    override fun observeDecks(userId: String): Flow<List<CustomDeck>> = decksFlow.asStateFlow()

    override suspend fun saveDeck(
        deckId: String?,
        name: String,
        heroClass: HeroClass,
        cardIds: List<String>
    ): Result<String> {
        val trimmedName = name.trim().take(40)
        if (trimmedName.isEmpty()) return Result.failure(IllegalArgumentException("Название колоды не может быть пустым"))
        if (cardIds.isEmpty() || cardIds.size > 20) {
            return Result.failure(IllegalArgumentException("Колода должна содержать от 1 до 20 карт"))
        }

        val resolvedId = if (deckId.isNullOrBlank()) "guest_deck_${UUID.randomUUID()}" else deckId
        val updatedDeck = CustomDeck(
            id = resolvedId,
            userId = GUEST_USER_ID,
            name = trimmedName,
            heroClass = heroClass.name,
            cardIds = cardIds
        )
        decksFlow.update { list ->
            val withoutOld = list.filterNot { it.id == resolvedId }
            listOf(updatedDeck) + withoutOld
        }
        return Result.success(resolvedId)
    }

    override suspend fun deleteDeck(deckId: String): Result<Unit> {
        if (deckId.isBlank()) return Result.failure(IllegalArgumentException("Некорректный ID колоды"))
        decksFlow.update { list -> list.filterNot { it.id == deckId } }
        return Result.success(Unit)
    }

    override fun observeMatchHistory(userId: String): Flow<List<MatchRecord>> = historyFlow.asStateFlow()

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
        val safeOpponent = opponentName.trim().take(60).ifEmpty { "Противник" }
        val safeTurns = turns.coerceIn(1, 200).toLong()
        val safeDmg = damageDealt.coerceIn(0, 5000).toLong()
        val safeGold = goldEarned.coerceIn(0, 1000).toLong()

        val record = MatchRecord(
            id = "guest_match_${UUID.randomUUID()}",
            userId = GUEST_USER_ID,
            heroClass = heroClass.name,
            opponentName = safeOpponent,
            opponentClass = opponentClass.name,
            mode = if (mode == "CAMPAIGN") "CAMPAIGN" else "DUEL",
            won = won,
            turns = safeTurns,
            damageDealt = safeDmg,
            goldEarned = safeGold
        )
        historyFlow.update { list -> (listOf(record) + list).take(25) }

        profileFlow.update { current ->
            val base = current ?: currentProfile ?: return@update current
            val updatedBosses = if (won && bossId != null) {
                (base.defeatedBossIds + bossId).distinct().take(20)
            } else {
                base.defeatedBossIds
            }
            base.copy(
                gold = (base.gold + safeGold).coerceAtMost(1000000L),
                wins = (base.wins + if (won) 1L else 0L).coerceAtMost(100000L),
                losses = (base.losses + if (!won) 1L else 0L).coerceAtMost(100000L),
                winStreak = (if (won) base.winStreak + 1L else 0L).coerceAtMost(10000L),
                defeatedBossIds = updatedBosses
            )
        }
        return Result.success(Unit)
    }

    companion object {
        const val GUEST_USER_ID = "guest_preview"
    }
}
