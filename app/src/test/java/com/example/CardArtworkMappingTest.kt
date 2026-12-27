package com.example

import com.example.game.model.CardCatalog
import com.example.ui.components.cardArtworkRes
import org.junit.Assert.assertEquals
import org.junit.Test

class CardArtworkMappingTest {

    @Test
    fun `every collectible card and token has a unique dedicated illustration`() {
        val allCards = CardCatalog.collectibleCards + CardCatalog.tokens
        val mappedDrawables = allCards.map { card -> card.id to cardArtworkRes(card) }
        val distinctDrawables = mappedDrawables.map { it.second }.toSet()

        assertEquals(
            "Every card should have its own unique drawable matching its title",
            allCards.size,
            distinctDrawables.size
        )
    }
}
