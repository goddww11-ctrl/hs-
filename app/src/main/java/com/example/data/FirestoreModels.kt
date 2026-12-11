package com.example.data

import androidx.annotation.Keep
import com.example.game.model.CardCatalog
import com.example.game.model.HeroClass
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Искатель приключений",
    val gold: Long = 100L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val winStreak: Long = 0L,
    val selectedHeroId: String = HeroClass.WARRIOR.name,
    val selectedDeckId: String = "starter_warrior",
    val unlockedCardIds: List<String> = CardCatalog.starterUnlockedIds(),
    val defeatedBossIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val heroClass: HeroClass
        get() = HeroClass.fromString(selectedHeroId)
}

@Keep
@IgnoreExtraProperties
data class CustomDeck(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val heroClass: String = HeroClass.WARRIOR.name,
    val cardIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val hero: HeroClass
        get() = HeroClass.fromString(heroClass)
}

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val heroClass: String = HeroClass.WARRIOR.name,
    val opponentName: String = "",
    val opponentClass: String = HeroClass.WARRIOR.name,
    val mode: String = "DUEL",
    val won: Boolean = false,
    val turns: Long = 1L,
    val damageDealt: Long = 0L,
    val goldEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val hero: HeroClass
        get() = HeroClass.fromString(heroClass)

    val opponentHero: HeroClass
        get() = HeroClass.fromString(opponentClass)
}
