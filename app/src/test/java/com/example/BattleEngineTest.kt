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

    @Test
    fun arenaThemeDefaultsAndCyclingWork() {
        assertEquals(com.example.game.model.ArenaTheme.ARCANE, com.example.game.model.ArenaTheme.forBoss("boss_elza"))
        assertEquals(com.example.game.model.ArenaTheme.SHADOW, com.example.game.model.ArenaTheme.forBoss("boss_mort"))
        assertEquals(com.example.game.model.ArenaTheme.INFERNAL, com.example.game.model.ArenaTheme.forBoss("boss_ignis"))

        assertEquals(com.example.game.model.ArenaTheme.SHADOW, com.example.game.model.ArenaTheme.INFERNAL.next())
        assertEquals(com.example.game.model.ArenaTheme.ARCANE, com.example.game.model.ArenaTheme.SHADOW.next())
        assertEquals(com.example.game.model.ArenaTheme.INFERNAL, com.example.game.model.ArenaTheme.ARCANE.next())

        val duel = BattleEngine.createDuelMatch(
            playerHero = HeroClass.MAGE,
            playerDeckIds = CardCatalog.starterDeckFor(HeroClass.MAGE),
            enemyHero = HeroClass.WARLOCK,
            arenaTheme = com.example.game.model.ArenaTheme.SHADOW
        )
        assertEquals(com.example.game.model.ArenaTheme.SHADOW, duel.arenaTheme)
    }

    @Test
    fun dragCoordinatesHitTestAndDropZoneWork() {
        val coords = com.example.ui.components.BattleBoardCoordinates()
        coords.rootOrigin = androidx.compose.ui.geometry.Offset(0f, 50f)
        coords.enemyHeroRect = androidx.compose.ui.geometry.Rect(100f, 80f, 200f, 180f)
        coords.minionRects["m_enemy_1"] = androidx.compose.ui.geometry.Rect(240f, 260f, 320f, 360f)
        coords.playerBoardRect = androidx.compose.ui.geometry.Rect(20f, 450f, 500f, 560f)
        coords.playerHudTopY = 580f

        val valid = setOf(com.example.game.engine.BattleState.HERO_TARGET_ENEMY, "m_enemy_1")
        // Hit inside padded radius of enemy hero
        assertEquals(
            com.example.game.engine.BattleState.HERO_TARGET_ENEMY,
            coords.findValidTargetAt(androidx.compose.ui.geometry.Offset(150f, 195f), valid, hitPaddingPx = 24f)
        )
        // Hit directly on minion
        assertEquals(
            "m_enemy_1",
            coords.findValidTargetAt(androidx.compose.ui.geometry.Offset(280f, 310f), valid, hitPaddingPx = 24f)
        )
        // Miss far away
        assertEquals(
            null,
            coords.findValidTargetAt(androidx.compose.ui.geometry.Offset(480f, 120f), valid, hitPaddingPx = 24f)
        )
        // Drop zone checks
        assertTrue(coords.isInDropZone(androidx.compose.ui.geometry.Offset(200f, 500f), marginPx = 30f))
        assertFalse(coords.isInDropZone(androidx.compose.ui.geometry.Offset(200f, 650f), marginPx = 30f))
    }

    @Test
    fun mechanicTooltipsCoverDeathrattleKeywordsAndFreeze() {
        val imp = CardCatalog.getById("k_imp")!!
        val impTips = imp.mechanicTooltips().associate { it.titleRu to it.descriptionRu }
        assertTrue(impTips.containsKey("Предсмертный хрип"))
        assertTrue(impTips["Предсмертный хрип"]!!.contains("гибелью"))

        val squire = CardCatalog.getById("n_squire")!!
        val squireFrozenTips = squire.mechanicTooltips(isFrozen = true).associate { it.titleRu to it.descriptionRu }
        assertTrue(squireFrozenTips.containsKey("Провокация"))
        assertTrue(squireFrozenTips.containsKey("Заморозка"))

        val herald = CardCatalog.getById("w_banner_inspire")!!
        val heraldTips = herald.mechanicTooltips().associate { it.titleRu to it.descriptionRu }
        assertTrue(heraldTips.containsKey("Вдохновение"))

        val titan = CardCatalog.getById("w_titan_oath")!!
        val titanTips = titan.mechanicTooltips().associate { it.titleRu to it.descriptionRu }
        assertTrue(titanTips.containsKey("Клятва Титана"))
    }

    @Test
    fun eachHeroHasThreeValidUniquePresetDecksOfTwentyCards() {
        val seenIds = mutableSetOf<String>()
        for (hero in HeroClass.entries) {
            val presets = CardCatalog.presetDecksFor(hero)
            assertEquals("Expected 3 preset decks for $hero", 3, presets.size)
            assertEquals(
                setOf(
                    com.example.game.model.DeckArchetype.IMBA,
                    com.example.game.model.DeckArchetype.MECHANIC,
                    com.example.game.model.DeckArchetype.HERO_POWER
                ),
                presets.map { it.archetype }.toSet()
            )
            for (preset in presets) {
                assertTrue("Duplicate preset id ${preset.id}", seenIds.add(preset.id))
                assertEquals("Preset ${preset.id} must have 20 cards", 20, preset.cardIds.size)
                assertTrue("Preset ${preset.id} must contain keyCardId ${preset.keyCardId}", preset.keyCardId in preset.cardIds)
                assertTrue("Preset ${preset.id} must contain hero signature card", hero.signatureCardId in preset.cardIds)
                for (cid in preset.cardIds) {
                    val def = CardCatalog.getById(cid)
                    assertTrue("Unknown card $cid in preset ${preset.id}", def != null)
                    assertTrue(
                        "Card $cid in ${preset.id} belongs to wrong hero ${def!!.heroClass}",
                        def.heroClass == null || def.heroClass == hero
                    )
                }
            }
        }
    }

    @Test
    fun warriorTitanOathAuraAndShieldSlamWork() {
        val initial = BattleEngine.createDuelMatch(
            playerHero = HeroClass.WARRIOR,
            playerDeckIds = listOf("w_titan_oath", "w_shield_slam", "w_titan_oath", "w_shield_slam"),
            enemyHero = HeroClass.MAGE
        )
        var state = BattleEngine.confirmMulligan(initial)
        state = state.copy(
            player = state.player.copy(
                mana = 10,
                maxMana = 10,
                armor = 1,
                deck = listOf(CardCatalog.getById("n_squire")!!)
            )
        )

        val oath = state.player.hand.first { it.definition.id == "w_titan_oath" }
        state = BattleEngine.playHandCard(state, Side.PLAYER, oath.instanceId)
        assertEquals(com.example.game.model.HeroAura.TITAN_FORGE, state.player.activeAura)
        assertEquals(9, state.player.armor)

        // Shield Slam should deal damage equal to current armor (9)
        val slam = state.player.hand.first { it.definition.id == "w_shield_slam" }
        val hpBefore = state.enemy.hp
        state = BattleEngine.playHandCard(
            state,
            Side.PLAYER,
            slam.instanceId,
            targetId = com.example.game.engine.BattleState.HERO_TARGET_ENEMY
        )
        assertEquals(hpBefore - 9, state.enemy.hp)

        // Turn start aura adds +3 armor (+1 Warrior passive = +4) and summons a 3/3 Taunt golem
        val armorBeforeTurn = state.player.armor
        val nextTurn = BattleEngine.startNextPlayerTurn(state)
        assertEquals(armorBeforeTurn + 4, nextTurn.player.armor)
        assertTrue(nextTurn.player.board.any { it.definition.id == "tok_golem" && it.attack == 3 && it.currentHealth == 3 })
    }

    @Test
    fun mageSingularityAuraAndFrostShatterWork() {
        val initial = BattleEngine.createDuelMatch(
            playerHero = HeroClass.MAGE,
            playerDeckIds = listOf("m_nexus_anomaly", "m_frost_shatter", "m_bolt", "m_frost_shatter"),
            enemyHero = HeroClass.WARRIOR
        )
        var state = BattleEngine.confirmMulligan(initial)
        state = state.copy(
            player = state.player.copy(mana = 10, maxMana = 10),
            enemy = state.enemy.copy(armor = 0, hp = 30)
        )

        val anomaly = state.player.hand.first { it.definition.id == "m_nexus_anomaly" }
        state = BattleEngine.playHandCard(state, Side.PLAYER, anomaly.instanceId)
        assertEquals(com.example.game.model.HeroAura.RUNE_SINGULARITY, state.player.activeAura)
        assertEquals(2, state.player.spellDamageBonus)

        val shatter = state.player.hand.first { it.definition.id == "m_frost_shatter" }
        // Base 2 mana reduced by 2 from RUNE_SINGULARITY -> 0 mana!
        assertEquals(0, BattleEngine.effectiveManaCost(state, Side.PLAYER, shatter.definition))

        // Freeze enemy hero then cast Frost Shatter -> 6 (frozen bonus) + 2 (spell dmg aura) = 8 damage!
        state = state.copy(enemy = state.enemy.copy(heroFrozen = true, hp = 30, armor = 0))
        state = BattleEngine.playHandCard(
            state,
            Side.PLAYER,
            shatter.instanceId,
            targetId = com.example.game.engine.BattleState.HERO_TARGET_ENEMY
        )
        assertEquals(22, state.enemy.hp)
    }

    @Test
    fun warlockAbyssGateAuraSummonsLifestealSkeletonAndBuffsAllies() {
        val initial = BattleEngine.createDuelMatch(
            playerHero = HeroClass.WARLOCK,
            playerDeckIds = listOf("k_abyss_gate", "k_abyss_gate", "k_abyss_gate", "k_abyss_gate"),
            enemyHero = HeroClass.WARRIOR
        )
        var state = BattleEngine.confirmMulligan(initial)
        state = state.copy(player = state.player.copy(mana = 10, maxMana = 10))
        val gate = state.player.hand.first { it.definition.id == "k_abyss_gate" }
        state = BattleEngine.playHandCard(state, Side.PLAYER, gate.instanceId)

        assertEquals(com.example.game.model.HeroAura.ABYSS_GATE, state.player.activeAura)
        assertEquals(2, state.player.board.size)
        // Each skeleton got +2/+2 -> 3/3 and Lifesteal!
        assertTrue(state.player.board.all { it.attack == 3 && it.currentHealth == 3 && com.example.game.model.Keyword.LIFESTEAL in it.keywords })

        val nextTurn = BattleEngine.startNextPlayerTurn(state)
        assertEquals(3, nextTurn.player.board.size)
        // Original skeletons buffed +1/+1 -> 4/4, new skeleton is 2/2 Lifesteal
        assertEquals(2, nextTurn.player.board.count { it.attack == 4 && it.currentHealth == 4 })
        assertEquals(1, nextTurn.player.board.count { it.attack == 2 && it.currentHealth == 2 && com.example.game.model.Keyword.LIFESTEAL in it.keywords })
    }

    @Test
    fun heroPowerUpgradeRefreshesAndTriggersInspireMinions() {
        // Warrior: w_justicar_blade + w_banner_inspire
        val wInitial = BattleEngine.createDuelMatch(
            playerHero = HeroClass.WARRIOR,
            playerDeckIds = listOf("w_justicar_blade", "w_banner_inspire", "w_justicar_blade", "w_banner_inspire"),
            enemyHero = HeroClass.MAGE
        )
        var ws = BattleEngine.confirmMulligan(wInitial)
        ws = ws.copy(player = ws.player.copy(mana = 10, maxMana = 10, armor = 0, usedHeroPowerThisTurn = true))
        val banner = ws.player.hand.first { it.definition.id == "w_banner_inspire" }
        val justicar = ws.player.hand.first { it.definition.id == "w_justicar_blade" }
        ws = BattleEngine.playHandCard(ws, Side.PLAYER, banner.instanceId)
        ws = BattleEngine.playHandCard(ws, Side.PLAYER, justicar.instanceId)

        assertEquals(2, ws.player.heroPowerLevel)
        assertEquals(1, ws.player.heroPowerCost)
        assertFalse(ws.player.usedHeroPowerThisTurn)

        ws = BattleEngine.useHeroPower(ws, Side.PLAYER)
        // Upgraded Warrior HP gives +4 armor, +3 attack; Banner Inspire gives +1/+2 & +2 armor -> 6 armor, 3/6 banner!
        assertEquals(6, ws.player.armor)
        assertEquals(3, ws.player.attackThisTurn)
        val bannerBoard = ws.player.board.first { it.definition.id == "w_banner_inspire" }
        assertEquals(3, bannerBoard.attack)
        assertEquals(6, bannerBoard.currentHealth)

        // Mage: m_phoenix_crown + m_arcane_warden
        val mInitial = BattleEngine.createDuelMatch(
            playerHero = HeroClass.MAGE,
            playerDeckIds = listOf("m_phoenix_crown", "m_arcane_warden", "m_phoenix_crown", "m_arcane_warden"),
            enemyHero = HeroClass.WARRIOR
        )
        var ms = BattleEngine.confirmMulligan(mInitial)
        ms = ms.copy(
            player = ms.player.copy(mana = 10, maxMana = 10),
            enemy = ms.enemy.copy(hp = 30, armor = 0)
        )
        val warden = ms.player.hand.first { it.definition.id == "m_arcane_warden" }
        val crown = ms.player.hand.first { it.definition.id == "m_phoenix_crown" }
        ms = BattleEngine.playHandCard(ms, Side.PLAYER, warden.instanceId)
        ms = BattleEngine.playHandCard(ms, Side.PLAYER, crown.instanceId)
        ms = BattleEngine.useHeroPower(ms, Side.PLAYER, com.example.game.engine.BattleState.HERO_TARGET_ENEMY)
        assertEquals(27, ms.enemy.hp)
        assertTrue(ms.enemy.heroFrozen)
        assertTrue(ms.player.board.any { it.definition.id == "tok_wisp" })

        // Warlock: k_blood_chalice + k_dark_catalyst
        val kInitial = BattleEngine.createDuelMatch(
            playerHero = HeroClass.WARLOCK,
            playerDeckIds = listOf("k_blood_chalice", "k_dark_catalyst", "k_blood_chalice", "k_dark_catalyst"),
            enemyHero = HeroClass.WARRIOR
        )
        var ks = BattleEngine.confirmMulligan(kInitial)
        ks = ks.copy(
            player = ks.player.copy(
                mana = 10,
                maxMana = 10,
                hp = 20,
                deck = listOf(CardCatalog.getById("n_squire")!!)
            ),
            enemy = ks.enemy.copy(hp = 30, armor = 0)
        )
        val catalyst = ks.player.hand.first { it.definition.id == "k_dark_catalyst" }
        val chalice = ks.player.hand.first { it.definition.id == "k_blood_chalice" }
        ks = BattleEngine.playHandCard(ks, Side.PLAYER, catalyst.instanceId)
        ks = BattleEngine.playHandCard(ks, Side.PLAYER, chalice.instanceId)
        ks = BattleEngine.useHeroPower(ks, Side.PLAYER)
        // Upgraded Warlock HP: 0 self-dmg, +1 card, 2 dmg enemy, +2 HP; Catalyst Inspire: 2 dmg enemy, +2 HP
        assertEquals(24, ks.player.hp)
        assertEquals(26, ks.enemy.hp)
    }

    @Test
    fun allSixTutorialStagesBuildCleanlyAndGuidePlayer() {
        val rounds = com.example.game.tutorial.TutorialCatalog.rounds
        assertEquals(6, rounds.size)
        assertTrue(rounds.last().isFinalDuel)

        for (round in rounds) {
            val state = com.example.game.tutorial.TutorialCatalog.buildStageState(round.stageIndex, HeroClass.WARRIOR)
            assertEquals(com.example.game.engine.MatchMode.TUTORIAL, state.mode)
            assertEquals(round.stageIndex, state.tutorialStage)
            assertEquals(BattlePhase.PLAYER_TURN, state.phase)

            val guidance = com.example.ui.components.computeTutorialGuidance(state)
            assertTrue("Expected tutorial guidance for stage ${round.stageIndex}", guidance != null)
            assertTrue("Expected focus target for stage ${round.stageIndex}", guidance!!.focusTarget != null)
        }

        val finalState = com.example.game.tutorial.TutorialCatalog.buildStageState(6, HeroClass.MAGE)
        assertEquals(30, finalState.player.hp)
        assertEquals(30, finalState.enemy.hp)
        assertEquals(
            com.example.ui.components.TutorialFocusTarget.HINT_BUTTON,
            com.example.ui.components.computeTutorialGuidance(finalState)?.focusTarget
        )
    }

    @Test
    fun hintAdvisorPicksStrongestMoveAndSpotlightsLethal() {
        // Round 4: Hint should play Justicar Blade (Hero Power upgrade) first, then use Hero Power!
        var t4 = com.example.game.tutorial.TutorialCatalog.buildStageState(4)
        val firstHint = com.example.game.engine.AiTactician.recommendBestMove(t4, Side.PLAYER)
        assertTrue(firstHint.decision is com.example.game.engine.AiDecision.PlayCard)
        val firstCardId = (firstHint.decision as com.example.game.engine.AiDecision.PlayCard).handCardId
        assertEquals("w_justicar_blade", t4.player.hand.first { it.instanceId == firstCardId }.definition.id)
        t4 = BattleEngine.playHandCard(t4, Side.PLAYER, firstCardId)

        val secondHint = com.example.game.engine.AiTactician.recommendBestMove(t4, Side.PLAYER)
        assertTrue(
            "Expected Hint to use upgraded Hero Power with Inspire minion on board, got ${secondHint.decision}",
            secondHint.decision is com.example.game.engine.AiDecision.UseHeroPower
        )

        // Regular Duel lethal check: Mage has Fireball (6 dmg) and enemy hero has 5 HP behind a Taunt!
        var duel = BattleEngine.createDuelMatch(
            playerHero = HeroClass.MAGE,
            playerDeckIds = listOf("m_fireball", "m_fireball", "m_fireball", "m_fireball"),
            enemyHero = HeroClass.WARRIOR
        )
        duel = BattleEngine.confirmMulligan(duel).copy(
            player = duel.player.copy(
                mana = 5,
                maxMana = 5,
                hand = listOf(com.example.game.engine.HandCard("fb_1", CardCatalog.getById("m_fireball")!!))
            ),
            enemy = duel.enemy.copy(hp = 5, armor = 0),
            phase = BattlePhase.PLAYER_TURN
        )
        val lethalHint = com.example.game.engine.AiTactician.recommendBestMove(duel, Side.PLAYER)
        assertTrue(lethalHint.decision is com.example.game.engine.AiDecision.PlayCard)
        val playLethal = lethalHint.decision as com.example.game.engine.AiDecision.PlayCard
        assertEquals("fb_1", playLethal.handCardId)
        assertEquals(com.example.game.engine.BattleState.HERO_TARGET_ENEMY, playLethal.targetId)
    }
}
