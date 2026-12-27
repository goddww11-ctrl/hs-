package com.example

import com.example.data.GuestSessionRepository
import com.example.game.model.CardCatalog
import com.example.game.model.HeroClass
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuestSessionRepositoryTest {

    @Test
    fun `guest mode supports hero switching deck creation crafting and match history`() = runTest {
        val repo = GuestSessionRepository()

        val initialProfile = repo.observeProfile(GuestSessionRepository.GUEST_USER_ID).first()!!
        assertEquals(HeroClass.WARRIOR, initialProfile.heroClass)
        assertEquals(120L, initialProfile.gold)

        repo.selectHeroAndDeck(HeroClass.MAGE, "starter_mage").getOrThrow()
        val switchedProfile = repo.observeProfile(GuestSessionRepository.GUEST_USER_ID).first()!!
        assertEquals(HeroClass.MAGE, switchedProfile.heroClass)

        val deckId = repo.saveDeck(
            deckId = null,
            name = "Гостевой маг",
            heroClass = HeroClass.MAGE,
            cardIds = CardCatalog.starterDeckFor(HeroClass.MAGE)
        ).getOrThrow()
        val decks = repo.observeDecks(GuestSessionRepository.GUEST_USER_ID).first()
        assertEquals(1, decks.size)
        assertEquals(deckId, decks.first().id)

        repo.recordMatchOutcome(
            currentProfile = switchedProfile,
            heroClass = HeroClass.MAGE,
            opponentName = "Босс-испытание",
            opponentClass = HeroClass.WARLOCK,
            mode = "DUEL",
            won = true,
            turns = 6,
            damageDealt = 30,
            goldEarned = 40,
            bossId = null
        ).getOrThrow()

        val afterMatch = repo.observeProfile(GuestSessionRepository.GUEST_USER_ID).first()!!
        assertEquals(160L, afterMatch.gold)
        assertEquals(1L, afterMatch.wins)
        assertEquals(1, repo.observeMatchHistory(GuestSessionRepository.GUEST_USER_ID).first().size)

        repo.craftCard("w_sig_bulwark", 100L, afterMatch).getOrThrow()
        val afterCraft = repo.observeProfile(GuestSessionRepository.GUEST_USER_ID).first()!!
        assertEquals(60L, afterCraft.gold)
        assertTrue("w_sig_bulwark" in afterCraft.unlockedCardIds)
    }
}
