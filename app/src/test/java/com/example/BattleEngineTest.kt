package com.example

import com.example.game.engine.BattleEngine
import com.example.game.engine.BattlePhase
import com.example.game.engine.Side
import com.example.game.engine.TargetingMode
import com.example.game.model.CardCatalog
import com.example.game.model.HeroClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleEngineTest {

    @Test
    fun warriorPassiveGrantsArmorAndTauntHealthBonus() {
        val initial = BattleEngine.createDuelMatch(
            playerHero = HeroClass.WARRIOR,
            playerDeckIds = listOf("n_squire", "n_squire", "n_squire", "n_squire"),
            enemyHero = HeroClass.MAGE
        )
        val afterMulligan = BattleEngine.confirmMulligan(initial)
        assertEquals(BattlePhase.PLAYER_TURN, afterMulligan.phase)
        assertEquals(1, afterMulligan.player.armor)

        val squireCard = afterMulligan.player.hand.first { it.definition.id == "n_squire" }
        val afterPlay = BattleEngine.playHandCard(afterMulligan, Side.PLAYER, squireCard.instanceId)
        val summonedSquire = afterPlay.player.board.first()
        // n_squire base health is 2, Warrior passive gives +1 health to Taunt minions
        assertEquals(3, summonedSquire.currentHealth)
        assertEquals(3, summonedSquire.maxHealth)
    }

    @Test
    fun magePassiveReducesFirstSpellCostPerTurn() {
        val initial = BattleEngine.createDuelMatch(
            playerHero = HeroClass.MAGE,
            playerDeckIds = listOf("m_bolt", "m_bolt", "m_bolt", "m_bolt"),
            enemyHero = HeroClass.WARRIOR
        )
        val turnOne = BattleEngine.confirmMulligan(initial)
        val bolt = turnOne.player.hand.first { it.definition.id == "m_bolt" }
        // Base cost of m_bolt is 2, discounted to 1 on first spell of the turn!
        assertEquals(1, BattleEngine.effectiveManaCost(turnOne, Side.PLAYER, bolt.definition))
        assertTrue(BattleEngine.canPlayCard(turnOne, Side.PLAYER, bolt))

        val afterCast = BattleEngine.playHandCard(
            turnOne,
            Side.PLAYER,
            bolt.instanceId,
            targetId = com.example.game.engine.BattleState.HERO_TARGET_ENEMY
        )
        assertEquals(0, afterCast.player.mana)
        assertEquals(1, afterCast.player.spellsCastThisTurn)
        // Second spell in same turn is no longer discounted
        val secondBolt = afterCast.player.hand.first()
        assertEquals(2, BattleEngine.effectiveManaCost(afterCast, Side.PLAYER, secondBolt.definition))
    }

    @Test
    fun warlockPassiveHealsHeroAndDamagesEnemyOnMinionDeath() {
        val initial = BattleEngine.createDuelMatch(
            playerHero = HeroClass.WARLOCK,
            playerDeckIds = listOf("k_imp", "k_imp", "k_imp", "k_imp"),
            enemyHero = HeroClass.MAGE
        )
        var state = BattleEngine.confirmMulligan(initial)
        // Damage player slightly and summon imp + give enemy a 2/2 minion
        val impCard = state.player.hand.first()
        state = BattleEngine.playHandCard(state, Side.PLAYER, impCard.instanceId)
        val imp = state.player.board.first()

        // Simulate player took 4 damage, then cast k_hellfire style damage or let imp trade
        state = state.copy(
            player = state.player.copy(hp = 26, mana = 5, maxMana = 5),
            enemy = state.enemy.copy(
                board = listOf(
                    com.example.game.engine.BoardMinion(
                        instanceId = "enemy_test_1",
                        definition = CardCatalog.getById("n_wolf")!!,
                        attack = 2,
                        currentHealth = 2,
                        maxHealth = 2,
                        keywords = emptySet(),
                        attacksRemainingThisTurn = 1
                    )
                )
            )
        )
        // Allow imp to attack enemy 2/2 so imp dies (2 damage)
        state = state.copy(
            player = state.player.copy(
                board = state.player.board.map { it.copy(attacksRemainingThisTurn = 1) }
            )
        )
        val afterTrade = BattleEngine.performMinionAttack(state, Side.PLAYER, imp.instanceId, "enemy_test_1")
        // Imp died -> Warlock passive heals +2 HP (26 -> 28) and deals 1 dmg to enemy hero (30 -> 29)
        // Plus Imp deathrattle summons 1/1 skeleton!
        assertEquals(28, afterTrade.player.hp)
        assertEquals(29, afterTrade.enemy.hp)
        assertEquals(1, afterTrade.player.board.size)
        assertEquals("tok_skeleton", afterTrade.player.board.first().definition.id)
    }

    @Test
    fun eachHeroHasExclusiveSignatureCardInStarterDeck() {
        for (hero in HeroClass.entries) {
            val sig = CardCatalog.signatureCardFor(hero)
            assertTrue(sig != null && sig.isSignature && sig.heroClass == hero)
            assertTrue(sig!!.id in CardCatalog.starterDeckFor(hero))
            for (other in HeroClass.entries.filter { it != hero }) {
                assertFalse(sig.id in CardCatalog.starterDeckFor(other))
            }
        }
    }

    @Test
    fun tauntBlocksDirectHeroAttack() {
        val initial = BattleEngine.createDuelMatch(
            playerHero = HeroClass.WARRIOR,
            playerDeckIds = listOf("n_wolf", "n_wolf", "n_wolf", "n_wolf"),
            enemyHero = HeroClass.MAGE
        )
        var state = BattleEngine.confirmMulligan(initial)
        state = state.copy(
            player = state.player.copy(mana = 3, maxMana = 3),
            enemy = state.enemy.copy(
                board = listOf(
                    com.example.game.engine.BoardMinion(
                        instanceId = "taunt_guard",
                        definition = CardCatalog.getById("n_squire")!!,
                        attack = 1,
                        currentHealth = 2,
                        maxHealth = 2,
                        keywords = setOf(com.example.game.model.Keyword.TAUNT),
                        attacksRemainingThisTurn = 1
                    )
                )
            )
        )
        val wolf = state.player.hand.first()
        state = BattleEngine.playHandCard(state, Side.PLAYER, wolf.instanceId)
        val boardWolf = state.player.board.first()
        val targets = BattleEngine.validTargetsFor(state, TargetingMode.MinionAttack(boardWolf.instanceId))
        assertEquals(setOf("taunt_guard"), targets)
    }
}
