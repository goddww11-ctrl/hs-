package com.example.game.engine

import com.example.game.model.ArenaTheme
import com.example.game.model.CampaignBoss
import com.example.game.model.CardCatalog
import com.example.game.model.CardDefinition
import com.example.game.model.CardEffect
import com.example.game.model.CardType
import com.example.game.model.EffectTiming
import com.example.game.model.HeroAura
import com.example.game.model.HeroClass
import com.example.game.model.Keyword
import com.example.game.model.TargetRequirement
import kotlin.math.max
import kotlin.random.Random

object BattleEngine {

    fun createDuelMatch(
        playerHero: HeroClass,
        playerDeckIds: List<String>,
        enemyHero: HeroClass,
        arenaTheme: ArenaTheme = ArenaTheme.INFERNAL,
        enemyName: String = "Мастер Таверны (${enemyHero.titleRu})",
        random: Random = Random.Default
    ): BattleState {
        val playerDeck = resolveDeck(playerDeckIds, playerHero).shuffled(random)
        val enemyDeck = CardCatalog.starterDeckFor(enemyHero)
            .mapNotNull { CardCatalog.getById(it) }
            .shuffled(random)

        return initializeMatch(
            mode = MatchMode.DUEL,
            arenaTheme = arenaTheme,
            bossId = null,
            playerHero = playerHero,
            playerDeck = playerDeck,
            enemyName = enemyName,
            enemyHero = enemyHero,
            enemyMaxHp = 30,
            enemyPowerName = enemyHero.heroPowerNameRu,
            enemyPowerDesc = enemyHero.heroPowerDescRu,
            enemyPowerCost = enemyHero.heroPowerCost,
            enemyDeck = enemyDeck
        )
    }

    fun createCampaignMatch(
        playerHero: HeroClass,
        playerDeckIds: List<String>,
        boss: CampaignBoss,
        arenaTheme: ArenaTheme = ArenaTheme.forBoss(boss.id),
        random: Random = Random.Default
    ): BattleState {
        val playerDeck = resolveDeck(playerDeckIds, playerHero).shuffled(random)
        val enemyDeck = boss.deckCardIds
            .mapNotNull { CardCatalog.getById(it) }
            .shuffled(random)

        return initializeMatch(
            mode = MatchMode.CAMPAIGN,
            arenaTheme = arenaTheme,
            bossId = boss.id,
            playerHero = playerHero,
            playerDeck = playerDeck,
            enemyName = boss.nameRu,
            enemyHero = boss.heroClass,
            enemyMaxHp = boss.maxHp,
            enemyPowerName = boss.heroPowerNameRu,
            enemyPowerDesc = boss.heroPowerDescRu,
            enemyPowerCost = boss.heroPowerCost,
            enemyDeck = enemyDeck
        )
    }

    private fun resolveDeck(cardIds: List<String>, fallbackClass: HeroClass): List<CardDefinition> {
        val resolved = cardIds.mapNotNull { CardCatalog.getById(it) }
        return if (resolved.isNotEmpty()) resolved else CardCatalog.starterDeckFor(fallbackClass)
            .mapNotNull { CardCatalog.getById(it) }
    }

    private fun initializeMatch(
        mode: MatchMode,
        arenaTheme: ArenaTheme,
        bossId: String?,
        playerHero: HeroClass,
        playerDeck: List<CardDefinition>,
        enemyName: String,
        enemyHero: HeroClass,
        enemyMaxHp: Int,
        enemyPowerName: String,
        enemyPowerDesc: String,
        enemyPowerCost: Int,
        enemyDeck: List<CardDefinition>
    ): BattleState {
        var seq = 1
        val playerStartDraw = playerDeck.take(3)
        val playerRemaining = playerDeck.drop(3)
        val playerHand = playerStartDraw.map { HandCard("hc_${seq++}", it) }

        val enemyStartDraw = enemyDeck.take(4)
        val enemyRemaining = enemyDeck.drop(4)
        val enemyHand = enemyStartDraw.map { HandCard("hc_${seq++}", it) } +
            listOfNotNull(CardCatalog.getById("tok_coin")?.let { HandCard("hc_${seq++}", it) })

        return BattleState(
            mode = mode,
            arenaTheme = arenaTheme,
            bossId = bossId,
            phase = BattlePhase.MULLIGAN,
            turnNumber = 1,
            player = HeroCombatState(
                side = Side.PLAYER,
                nameRu = playerHero.heroNameRu,
                heroClass = playerHero,
                hp = 30,
                maxHp = 30,
                mana = 1,
                maxMana = 1,
                deck = playerRemaining,
                hand = playerHand
            ),
            enemy = HeroCombatState(
                side = Side.ENEMY,
                nameRu = enemyName,
                heroClass = enemyHero,
                hp = enemyMaxHp,
                maxHp = enemyMaxHp,
                mana = 0,
                maxMana = 0,
                heroPowerNameRu = enemyPowerName,
                heroPowerDescRu = enemyPowerDesc,
                heroPowerCost = enemyPowerCost,
                deck = enemyRemaining,
                hand = enemyHand
            ),
            battleLog = listOf(
                BattleLogEntry("log_0", 1, "Дуэль началась (${arenaTheme.titleRu})! Выберите карты для замены.", true)
            ),
            nextInstanceSeq = seq
        )
    }

    fun toggleMulliganCard(state: BattleState, handCardId: String): BattleState {
        if (state.phase != BattlePhase.MULLIGAN) return state
        val nextSet = if (handCardId in state.mulliganSelectedIds) {
            state.mulliganSelectedIds - handCardId
        } else {
            state.mulliganSelectedIds + handCardId
        }
        return state.copy(mulliganSelectedIds = nextSet)
    }

    fun confirmMulligan(state: BattleState, random: Random = Random.Default): BattleState {
        if (state.phase != BattlePhase.MULLIGAN) return state
        var seq = state.nextInstanceSeq
        val kept = state.player.hand.filter { it.instanceId !in state.mulliganSelectedIds }
        val replacedDefs = state.player.hand.filter { it.instanceId in state.mulliganSelectedIds }.map { it.definition }

        val deckPool = (state.player.deck + replacedDefs).shuffled(random)
        val drawnDefs = deckPool.take(replacedDefs.size)
        val remainingDeck = deckPool.drop(replacedDefs.size)

        val newHand = kept + drawnDefs.map { HandCard("hc_${seq++}", it) }
        val startArmor = if (state.player.heroClass == HeroClass.WARRIOR) 1 else 0
        val updatedState = state.copy(
            phase = BattlePhase.PLAYER_TURN,
            player = state.player.copy(hand = newHand, deck = remainingDeck, armor = state.player.armor + startArmor),
            mulliganSelectedIds = emptySet(),
            nextInstanceSeq = seq
        )
        // Draw 1st turn card for player
        val withDraw = drawCards(updatedState, Side.PLAYER, 1)
            .appendLog("Ход 1: ваш ход! Мана: 1/1.", true)
        return if (startArmor > 0) {
            withDraw.appendLog("Пассивный навык «Закалённая сталь»: +1 к броне.", true)
        } else withDraw
    }

    fun validTargetsFor(state: BattleState, targetingMode: TargetingMode?): Set<String> {
        if (targetingMode == null || state.phase != BattlePhase.PLAYER_TURN) return emptySet()
        return when (targetingMode) {
            is TargetingMode.MinionAttack, TargetingMode.HeroAttack -> {
                val enemyTaunts = state.enemy.board.filter { Keyword.TAUNT in it.keywords }
                if (enemyTaunts.isNotEmpty()) {
                    enemyTaunts.map { it.instanceId }.toSet()
                } else {
                    (state.enemy.board.map { it.instanceId } + BattleState.HERO_TARGET_ENEMY).toSet()
                }
            }
            is TargetingMode.SpellCast -> {
                val req = targetingMode.handCard.definition.effects.firstOrNull()?.targetRequirement
                    ?: TargetRequirement.NONE
                when (req) {
                    TargetRequirement.ANY_ENEMY -> (state.enemy.board.map { it.instanceId } + BattleState.HERO_TARGET_ENEMY).toSet()
                    TargetRequirement.ANY_CHARACTER -> (
                        state.enemy.board.map { it.instanceId } +
                            state.player.board.map { it.instanceId } +
                            BattleState.HERO_TARGET_ENEMY +
                            BattleState.HERO_TARGET_PLAYER
                        ).toSet()
                    TargetRequirement.FRIENDLY_MINION -> state.player.board.map { it.instanceId }.toSet()
                    TargetRequirement.NONE -> emptySet()
                }
            }
            TargetingMode.HeroPowerTarget -> {
                (state.enemy.board.map { it.instanceId } + BattleState.HERO_TARGET_ENEMY).toSet()
            }
        }
    }

    fun effectiveManaCost(state: BattleState, side: Side, card: CardDefinition): Int {
        val actor = if (side == Side.PLAYER) state.player else state.enemy
        val mageDiscount = if (
            actor.heroClass == HeroClass.MAGE &&
            card.type == CardType.SPELL &&
            actor.spellsCastThisTurn == 0 &&
            card.manaCost > 0
        ) 1 else 0
        val auraDiscount = if (
            actor.activeAura == HeroAura.RUNE_SINGULARITY &&
            card.type == CardType.SPELL
        ) 2 else 0
        return (card.manaCost - mageDiscount - auraDiscount).coerceAtLeast(0)
    }

    fun canPlayCard(state: BattleState, side: Side, handCard: HandCard): Boolean {
        val actor = if (side == Side.PLAYER) state.player else state.enemy
        val def = handCard.definition
        if (actor.mana < effectiveManaCost(state, side, def)) return false
        if (def.type == CardType.MINION && actor.board.size >= BattleState.MAX_BOARD_SIZE) return false
        val req = def.effects.firstOrNull()?.targetRequirement ?: TargetRequirement.NONE
        if (req == TargetRequirement.FRIENDLY_MINION && actor.board.isEmpty()) return false
        return true
    }

    fun playHandCard(
        state: BattleState,
        side: Side,
        handCardId: String,
        targetId: String? = null
    ): BattleState {
        if (state.phase == BattlePhase.GAME_OVER) return state
        val actor = if (side == Side.PLAYER) state.player else state.enemy
        val handCard = actor.hand.firstOrNull { it.instanceId == handCardId } ?: return state
        if (!canPlayCard(state, side, handCard)) return state

        val def = handCard.definition
        val req = def.effects.firstOrNull()?.targetRequirement ?: TargetRequirement.NONE

        // If player tapped a targeted spell without choosing a target yet, enter targeting mode
        if (side == Side.PLAYER && req != TargetRequirement.NONE && targetId == null) {
            return state.copy(targetingMode = TargetingMode.SpellCast(handCard))
        }

        val cost = effectiveManaCost(state, side, def)
        var next = updateSide(state, side) {
            it.copy(
                mana = it.mana - cost,
                spellsCastThisTurn = it.spellsCastThisTurn + if (def.type == CardType.SPELL) 1 else 0,
                hand = it.hand.filterNot { c -> c.instanceId == handCardId }
            )
        }.copy(targetingMode = null, recentImpacts = emptyList())

        next = next.appendLog(
            "${if (side == Side.PLAYER) "Вы разыграли" else "${state.enemy.nameRu} разыгрывает"} «${def.nameRu}».",
            side == Side.PLAYER
        )

        if (def.type == CardType.MINION) {
            val seq = next.nextInstanceSeq
            val attacks = when {
                Keyword.CHARGE !in def.keywords -> 0
                Keyword.WINDFURY in def.keywords -> 2
                else -> 1
            }
            val warriorTauntBonus = if (actor.heroClass == HeroClass.WARRIOR && Keyword.TAUNT in def.keywords) 1 else 0
            val totalHealth = def.health + warriorTauntBonus
            val minion = BoardMinion(
                instanceId = "m_$seq",
                definition = def,
                attack = def.attack,
                currentHealth = totalHealth,
                maxHealth = totalHealth,
                keywords = def.keywords,
                attacksRemainingThisTurn = attacks
            )
            next = updateSide(next, side) {
                if (it.board.size < BattleState.MAX_BOARD_SIZE) it.copy(board = it.board + minion) else it
            }.copy(nextInstanceSeq = seq + 1)

            // Trigger Battlecries
            for (effect in def.effects.filter { it.timing == EffectTiming.BATTLECRY }) {
                next = applyEffect(next, side, effect, targetId, isSpell = false)
            }
        } else {
            for (effect in def.effects.filter { it.timing == EffectTiming.SPELL }) {
                next = applyEffect(next, side, effect, targetId, isSpell = true)
            }
        }

        return checkWinCondition(resolveDeaths(next))
    }

    fun useHeroPower(state: BattleState, side: Side, targetId: String? = null): BattleState {
        if (state.phase == BattlePhase.GAME_OVER) return state
        val actor = if (side == Side.PLAYER) state.player else state.enemy
        if (actor.usedHeroPowerThisTurn || actor.mana < actor.heroPowerCost) return state

        // Player Mage needs target selection
        if (side == Side.PLAYER && actor.heroClass == HeroClass.MAGE && targetId == null) {
            return state.copy(targetingMode = TargetingMode.HeroPowerTarget)
        }

        var next = updateSide(state, side) {
            it.copy(
                mana = it.mana - it.heroPowerCost,
                usedHeroPowerThisTurn = true
            )
        }.copy(targetingMode = null, recentImpacts = emptyList())

        // Boss-specific overrides for Campaign bosses
        if (side == Side.ENEMY && state.bossId != null) {
            next = when (state.bossId) {
                "boss_grog" -> {
                    next.appendLog("${actor.nameRu} пьёт эль (+2 брони).", false).let {
                        updateSide(it, Side.ENEMY) { e -> e.copy(armor = e.armor + 2) }
                    }
                }
                "boss_elza" -> {
                    val chosen = targetId ?: next.player.board.maxByOrNull { it.attack }?.instanceId ?: BattleState.HERO_TARGET_PLAYER
                    next.appendLog("${actor.nameRu} бросает Ледяной осколок.", false)
                        .let { dealDamageToTarget(it, Side.ENEMY, chosen, 1, freeze = true, lifesteal = false, poisonous = false) }
                }
                "boss_mort" -> {
                    next.appendLog("${actor.nameRu} поднимает скелета 1/1.", false)
                        .let { summonToken(it, Side.ENEMY, "tok_skeleton", 1) }
                }
                "boss_ignis" -> {
                    var s = next.appendLog("${actor.nameRu} выдыхает пламя по вашим существам!", false)
                    for (m in s.player.board) {
                        s = dealDamageToTarget(s, Side.ENEMY, m.instanceId, 1, freeze = false, lifesteal = false, poisonous = false)
                    }
                    s
                }
                else -> next
            }
            return checkWinCondition(resolveDeaths(next))
        }

        next = when (actor.heroClass) {
            HeroClass.WARRIOR -> {
                val armorGain = if (actor.heroPowerLevel >= 2) 4 else 2
                val atkGain = if (actor.heroPowerLevel >= 2) 3 else 1
                next.appendLog(
                    "${if (side == Side.PLAYER) "Вы используете" else "${actor.nameRu} использует"} «${actor.heroPowerNameRu}» (+$armorGain брони, +$atkGain к атаке).",
                    side == Side.PLAYER
                ).let {
                    updateSide(it, side) { h ->
                        h.copy(armor = h.armor + armorGain, attackThisTurn = h.attackThisTurn + atkGain)
                    }
                }
            }
            HeroClass.MAGE -> {
                val chosen = targetId ?: if (side == Side.PLAYER) BattleState.HERO_TARGET_ENEMY else BattleState.HERO_TARGET_PLAYER
                val dmg = if (actor.heroPowerLevel >= 2) 3 else 1
                val freeze = actor.heroPowerLevel >= 2
                next.appendLog(
                    "${if (side == Side.PLAYER) "Вы применяете" else "${actor.nameRu} применяет"} «${actor.heroPowerNameRu}».",
                    side == Side.PLAYER
                ).let { dealDamageToTarget(it, side, chosen, dmg, freeze = freeze, lifesteal = false, poisonous = false) }
            }
            HeroClass.WARLOCK -> {
                if (actor.heroPowerLevel >= 2) {
                    next.appendLog(
                        "${if (side == Side.PLAYER) "Вы применяете" else "${actor.nameRu} применяет"} «${actor.heroPowerNameRu}» (+1 карта, 2 урона врагу, +2 HP).",
                        side == Side.PLAYER
                    )
                        .let { drawCards(it, side, 1) }
                        .let {
                            val enemyTarget = if (side == Side.PLAYER) BattleState.HERO_TARGET_ENEMY else BattleState.HERO_TARGET_PLAYER
                            dealDamageToTarget(it, side, enemyTarget, 2, freeze = false, lifesteal = false, poisonous = false)
                        }
                        .let { healHero(it, side, 2) }
                } else {
                    next.appendLog(
                        "${if (side == Side.PLAYER) "Вы применяете" else "${actor.nameRu} применяет"} «${actor.heroPowerNameRu}» (-2 HP, +1 карта).",
                        side == Side.PLAYER
                    )
                        .let { dealDamageToHero(it, side, 2) }
                        .let { drawCards(it, side, 1) }
                }
            }
        }

        // Trigger INSPIRE effects on friendly minions currently on the board
        val boardSnapshot = (if (side == Side.PLAYER) next.player.board else next.enemy.board)
        for (minion in boardSnapshot) {
            val inspireEffects = minion.definition.effects.filter { it.timing == EffectTiming.INSPIRE }
            for (effect in inspireEffects) {
                next = applyEffect(next, side, effect, targetId = null, isSpell = false, sourceMinionId = minion.instanceId)
            }
        }
        return checkWinCondition(resolveDeaths(next))
    }

    fun performMinionAttack(
        state: BattleState,
        side: Side,
        attackerId: String,
        targetId: String
    ): BattleState {
        if (state.phase == BattlePhase.GAME_OVER) return state
        val attackerSide = if (side == Side.PLAYER) state.player else state.enemy
        val defenderSideEnum = if (side == Side.PLAYER) Side.ENEMY else Side.PLAYER
        val defenderSide = if (defenderSideEnum == Side.PLAYER) state.player else state.enemy

        val attacker = attackerSide.board.firstOrNull { it.instanceId == attackerId } ?: return state
        if (!attacker.canAttack) return state

        // Taunt check
        val taunts = defenderSide.board.filter { Keyword.TAUNT in it.keywords }
        if (taunts.isNotEmpty() && taunts.none { it.instanceId == targetId }) {
            return state
        }

        var next = updateSide(state, side) { hero ->
            hero.copy(
                board = hero.board.map { m ->
                    if (m.instanceId == attackerId) {
                        m.copy(attacksRemainingThisTurn = max(0, m.attacksRemainingThisTurn - 1))
                    } else m
                }
            )
        }.copy(targetingMode = null, recentImpacts = emptyList())

        val enemyHeroTarget = if (side == Side.PLAYER) BattleState.HERO_TARGET_ENEMY else BattleState.HERO_TARGET_PLAYER

        if (targetId == enemyHeroTarget) {
            next = next.appendLog(
                "«${attacker.definition.nameRu}» атакует героя (${attacker.attack} урона).",
                side == Side.PLAYER
            )
            next = dealDamageToTarget(
                next,
                sourceSide = side,
                targetId = targetId,
                amount = attacker.attack,
                freeze = false,
                lifesteal = Keyword.LIFESTEAL in attacker.keywords,
                poisonous = Keyword.POISONOUS in attacker.keywords
            )
        } else {
            val defender = defenderSide.board.firstOrNull { it.instanceId == targetId } ?: return state
            next = next.appendLog(
                "«${attacker.definition.nameRu}» (${attacker.attack}) бьёт «${defender.definition.nameRu}» (${defender.attack}).",
                side == Side.PLAYER
            )
            // Simultaneous combat damage
            next = dealDamageToTarget(
                next,
                sourceSide = side,
                targetId = defender.instanceId,
                amount = attacker.attack,
                freeze = false,
                lifesteal = Keyword.LIFESTEAL in attacker.keywords,
                poisonous = Keyword.POISONOUS in attacker.keywords
            )
            next = dealDamageToTarget(
                next,
                sourceSide = defenderSideEnum,
                targetId = attacker.instanceId,
                amount = defender.attack,
                freeze = false,
                lifesteal = Keyword.LIFESTEAL in defender.keywords,
                poisonous = Keyword.POISONOUS in defender.keywords
            )
        }

        return checkWinCondition(resolveDeaths(next))
    }

    fun performHeroAttack(
        state: BattleState,
        side: Side,
        targetId: String
    ): BattleState {
        if (state.phase == BattlePhase.GAME_OVER) return state
        val attackerSide = if (side == Side.PLAYER) state.player else state.enemy
        val defenderSideEnum = if (side == Side.PLAYER) Side.ENEMY else Side.PLAYER
        val defenderSide = if (defenderSideEnum == Side.PLAYER) state.player else state.enemy
        if (!attackerSide.canHeroAttack) return state

        val taunts = defenderSide.board.filter { Keyword.TAUNT in it.keywords }
        if (taunts.isNotEmpty() && taunts.none { it.instanceId == targetId }) return state

        val atk = attackerSide.attackThisTurn
        var next = updateSide(state, side) { it.copy(heroAttackedThisTurn = true) }
            .copy(targetingMode = null, recentImpacts = emptyList())

        val enemyHeroTarget = if (side == Side.PLAYER) BattleState.HERO_TARGET_ENEMY else BattleState.HERO_TARGET_PLAYER
        if (targetId == enemyHeroTarget) {
            next = next.appendLog("${attackerSide.nameRu} атакует героя на $atk.", side == Side.PLAYER)
            next = dealDamageToTarget(next, side, targetId, atk, freeze = false, lifesteal = false, poisonous = false)
        } else {
            val defender = defenderSide.board.firstOrNull { it.instanceId == targetId } ?: return state
            next = next.appendLog("${attackerSide.nameRu} атакует «${defender.definition.nameRu}» ($atk).", side == Side.PLAYER)
            next = dealDamageToTarget(next, side, defender.instanceId, atk, freeze = false, lifesteal = false, poisonous = false)
            if (defender.attack > 0) {
                next = dealDamageToHero(next, side, defender.attack)
            }
        }
        return checkWinCondition(resolveDeaths(next))
    }

    fun endPlayerTurn(state: BattleState): BattleState {
        if (state.phase != BattlePhase.PLAYER_TURN) return state
        val clearedPlayer = state.player.copy(
            attackThisTurn = 0,
            heroAttackedThisTurn = false,
            heroFrozen = false,
            board = state.player.board.map { it.copy(frozen = false) }
        )
        val newEnemyMaxMana = (state.enemy.maxMana + 1).coerceAtMost(BattleState.MAX_MANA)
        val enemyTurnArmor = if (state.enemy.heroClass == HeroClass.WARRIOR) 1 else 0
        val refreshedEnemy = state.enemy.copy(
            maxMana = newEnemyMaxMana,
            mana = newEnemyMaxMana,
            armor = state.enemy.armor + enemyTurnArmor,
            usedHeroPowerThisTurn = false,
            spellsCastThisTurn = 0,
            attackThisTurn = 0,
            heroAttackedThisTurn = false,
            board = state.enemy.board.map { m ->
                m.copy(
                    attacksRemainingThisTurn = if (Keyword.WINDFURY in m.keywords) 2 else 1
                )
            }
        )
        var next = state.copy(
            phase = BattlePhase.AI_THINKING,
            player = clearedPlayer,
            enemy = refreshedEnemy,
            targetingMode = null,
            recentImpacts = emptyList()
        ).appendLog("Ход противника (${refreshedEnemy.nameRu}).", false)
        next = applyTurnStartAura(next, Side.ENEMY)
        return checkWinCondition(drawCards(next, Side.ENEMY, 1))
    }

    fun startNextPlayerTurn(state: BattleState): BattleState {
        if (state.phase == BattlePhase.GAME_OVER) return state
        val clearedEnemy = state.enemy.copy(
            attackThisTurn = 0,
            heroAttackedThisTurn = false,
            heroFrozen = false,
            board = state.enemy.board.map { it.copy(frozen = false) }
        )
        val nextTurn = state.turnNumber + 1
        val newMaxMana = (state.player.maxMana + 1).coerceAtMost(BattleState.MAX_MANA)
        val playerTurnArmor = if (state.player.heroClass == HeroClass.WARRIOR) 1 else 0
        val refreshedPlayer = state.player.copy(
            maxMana = newMaxMana,
            mana = newMaxMana,
            armor = state.player.armor + playerTurnArmor,
            usedHeroPowerThisTurn = false,
            spellsCastThisTurn = 0,
            attackThisTurn = 0,
            heroAttackedThisTurn = false,
            board = state.player.board.map { m ->
                m.copy(
                    attacksRemainingThisTurn = if (Keyword.WINDFURY in m.keywords) 2 else 1
                )
            }
        )
        var next = state.copy(
            phase = BattlePhase.PLAYER_TURN,
            turnNumber = nextTurn,
            player = refreshedPlayer,
            enemy = clearedEnemy,
            targetingMode = null,
            recentImpacts = emptyList()
        ).appendLog("Ход $nextTurn: ваш ход! Мана: $newMaxMana/$newMaxMana.", true)
        next = applyTurnStartAura(next, Side.PLAYER)
        return checkWinCondition(drawCards(next, Side.PLAYER, 1))
    }

    private fun applyTurnStartAura(state: BattleState, side: Side): BattleState {
        val actor = if (side == Side.PLAYER) state.player else state.enemy
        return when (actor.activeAura) {
            HeroAura.TITAN_FORGE -> {
                var s = updateSide(state, side) { it.copy(armor = it.armor + 3) }
                s = summonToken(s, side, "tok_golem", 1)
                s.appendLog("Аура «Клятва Титана»: +3 брони и Рунный голем 3/3.", side == Side.PLAYER)
            }
            HeroAura.ABYSS_GATE -> {
                var s = updateSide(state, side) { hero ->
                    hero.copy(
                        board = hero.board.map { m ->
                            m.copy(
                                attack = m.attack + 1,
                                currentHealth = m.currentHealth + 1,
                                maxHealth = m.maxHealth + 1
                            )
                        }
                    )
                }
                val def = CardCatalog.getById("tok_skeleton")
                if (def != null) {
                    val cur = if (side == Side.PLAYER) s.player else s.enemy
                    if (cur.board.size < BattleState.MAX_BOARD_SIZE) {
                        val seq = s.nextInstanceSeq
                        val risen = BoardMinion(
                            instanceId = "m_$seq",
                            definition = def,
                            attack = 2,
                            currentHealth = 2,
                            maxHealth = 2,
                            keywords = setOf(Keyword.LIFESTEAL),
                            attacksRemainingThisTurn = 0
                        )
                        s = updateSide(s, side) { it.copy(board = it.board + risen) }.copy(nextInstanceSeq = seq + 1)
                    }
                }
                s.appendLog("Аура «Врата Бездны»: скелет 2/2 с Вампиризмом и +1/+1 союзникам.", side == Side.PLAYER)
            }
            HeroAura.RUNE_SINGULARITY, null -> state
        }
    }

    fun concede(state: BattleState): BattleState {
        if (state.phase == BattlePhase.GAME_OVER) return state
        return state.copy(
            phase = BattlePhase.GAME_OVER,
            winner = MatchWinner.ENEMY,
            goldEarned = 10,
            targetingMode = null
        ).appendLog("Вы признали поражение.", true)
    }

    private fun applyEffect(
        state: BattleState,
        sourceSide: Side,
        effect: CardEffect,
        targetId: String?,
        isSpell: Boolean,
        sourceMinionId: String? = null
    ): BattleState {
        val actor = if (sourceSide == Side.PLAYER) state.player else state.enemy
        val spellBonus = if (isSpell) actor.spellDamageBonus else 0
        val fallbackEnemyTarget = if (sourceSide == Side.PLAYER) BattleState.HERO_TARGET_ENEMY else BattleState.HERO_TARGET_PLAYER

        return when (effect) {
            is CardEffect.DamageTarget -> {
                val chosen = targetId ?: fallbackEnemyTarget
                dealDamageToTarget(state, sourceSide, chosen, effect.amount + spellBonus, freeze = false, lifesteal = false, poisonous = false)
            }
            is CardEffect.DamageAllEnemies -> {
                val dmg = effect.amount + spellBonus
                val enemySide = if (sourceSide == Side.PLAYER) Side.ENEMY else Side.PLAYER
                val enemyBoard = (if (enemySide == Side.PLAYER) state.player.board else state.enemy.board)
                var s = state
                for (m in enemyBoard) {
                    s = dealDamageToTarget(s, sourceSide, m.instanceId, dmg, freeze = false, lifesteal = false, poisonous = false)
                }
                val heroTarget = if (enemySide == Side.PLAYER) BattleState.HERO_TARGET_PLAYER else BattleState.HERO_TARGET_ENEMY
                dealDamageToTarget(s, sourceSide, heroTarget, dmg, freeze = false, lifesteal = false, poisonous = false)
            }
            is CardEffect.DamageAllMinions -> {
                val dmg = effect.amount + spellBonus
                var s = state
                for (m in state.player.board + state.enemy.board) {
                    s = dealDamageToTarget(s, sourceSide, m.instanceId, dmg, freeze = false, lifesteal = false, poisonous = false)
                }
                s
            }
            is CardEffect.HealHero -> healHero(state, sourceSide, effect.amount)
            is CardEffect.GainArmor -> updateSide(state, sourceSide) { it.copy(armor = it.armor + effect.amount) }
            is CardEffect.DrawCards -> drawCards(state, sourceSide, effect.count)
            is CardEffect.SummonToken -> summonToken(state, sourceSide, effect.tokenId, effect.count)
            is CardEffect.BuffAllAllies -> {
                updateSide(state, sourceSide) { hero ->
                    hero.copy(
                        board = hero.board.map { m ->
                            m.copy(
                                attack = m.attack + effect.attackBonus,
                                currentHealth = m.currentHealth + effect.healthBonus,
                                maxHealth = m.maxHealth + effect.healthBonus,
                                keywords = if (effect.grantLifesteal) m.keywords + Keyword.LIFESTEAL else m.keywords
                            )
                        }
                    )
                }
            }
            is CardEffect.BuffSelf -> {
                if (sourceMinionId == null) return state
                updateSide(state, sourceSide) { hero ->
                    hero.copy(
                        board = hero.board.map { m ->
                            if (m.instanceId == sourceMinionId) {
                                m.copy(
                                    attack = m.attack + effect.attackBonus,
                                    currentHealth = m.currentHealth + effect.healthBonus,
                                    maxHealth = m.maxHealth + effect.healthBonus
                                )
                            } else m
                        }
                    )
                }
            }
            is CardEffect.BuffTargetMinion -> {
                val chosen = targetId ?: actor.board.firstOrNull()?.instanceId ?: return state
                updateSide(state, sourceSide) { hero ->
                    hero.copy(
                        board = hero.board.map { m ->
                            if (m.instanceId == chosen) {
                                val nextKw = m.keywords.toMutableSet().apply {
                                    if (effect.grantTaunt) add(Keyword.TAUNT)
                                    if (effect.grantDivineShield) add(Keyword.DIVINE_SHIELD)
                                }
                                m.copy(
                                    attack = m.attack + effect.attackBonus,
                                    currentHealth = m.currentHealth + effect.healthBonus,
                                    maxHealth = m.maxHealth + effect.healthBonus,
                                    keywords = nextKw
                                )
                            } else m
                        }
                    )
                }
            }
            is CardEffect.FreezeTarget -> {
                val chosen = targetId ?: fallbackEnemyTarget
                dealDamageToTarget(state, sourceSide, chosen, effect.damage + spellBonus, freeze = true, lifesteal = false, poisonous = false)
            }
            is CardEffect.FreezeAllEnemyMinions -> {
                val dmg = effect.damage + spellBonus
                val enemyBoard = if (sourceSide == Side.PLAYER) state.enemy.board else state.player.board
                var s = state
                for (m in enemyBoard) {
                    s = dealDamageToTarget(s, sourceSide, m.instanceId, dmg, freeze = true, lifesteal = false, poisonous = false)
                }
                s
            }
            is CardEffect.DrainTarget -> {
                val chosen = targetId ?: fallbackEnemyTarget
                dealDamageToTarget(state, sourceSide, chosen, effect.damage + spellBonus, freeze = false, lifesteal = true, poisonous = false)
            }
            is CardEffect.ArmorAndDraw -> {
                updateSide(state, sourceSide) { it.copy(armor = it.armor + effect.armor) }
                    .let { drawCards(it, sourceSide, effect.draw) }
            }
            is CardEffect.GainTurnMana -> {
                updateSide(state, sourceSide) { it.copy(mana = (it.mana + effect.amount).coerceAtMost(BattleState.MAX_MANA)) }
            }
            is CardEffect.DamageTargetByArmor -> {
                val chosen = targetId ?: fallbackEnemyTarget
                val dmg = (actor.armor + spellBonus).coerceAtLeast(0)
                dealDamageToTarget(state, sourceSide, chosen, dmg, freeze = false, lifesteal = false, poisonous = false)
            }
            is CardEffect.DamageTargetBonusIfFrozen -> {
                val chosen = targetId ?: fallbackEnemyTarget
                val isTargetFrozen = when (chosen) {
                    BattleState.HERO_TARGET_PLAYER -> state.player.heroFrozen
                    BattleState.HERO_TARGET_ENEMY -> state.enemy.heroFrozen
                    else -> (state.player.board + state.enemy.board).firstOrNull { it.instanceId == chosen }?.frozen == true
                }
                val base = if (isTargetFrozen) effect.frozenDamage else effect.baseDamage
                dealDamageToTarget(state, sourceSide, chosen, base + spellBonus, freeze = false, lifesteal = false, poisonous = false)
            }
            is CardEffect.DamageEnemyHeroAndHeal -> {
                val dmg = effect.amount + spellBonus
                dealDamageToTarget(state, sourceSide, fallbackEnemyTarget, dmg, freeze = false, lifesteal = true, poisonous = false)
            }
            is CardEffect.UpgradeHeroPower -> {
                updateSide(state, sourceSide) {
                    it.copy(
                        heroPowerLevel = maxOf(it.heroPowerLevel, 2),
                        heroPowerCost = effect.newCost,
                        heroPowerNameRu = effect.newNameRu,
                        heroPowerDescRu = effect.newDescRu
                    )
                }.appendLog("Сила героя улучшена: «${effect.newNameRu}» (${effect.newCost} м.)!", sourceSide == Side.PLAYER)
            }
            is CardEffect.RefreshHeroPower -> {
                updateSide(state, sourceSide) { it.copy(usedHeroPowerThisTurn = false) }
            }
            is CardEffect.ActivateHeroAura -> {
                updateSide(state, sourceSide) { it.copy(activeAura = effect.aura) }
                    .appendLog("Активирована аура «${effect.aura.titleRu}»!", sourceSide == Side.PLAYER)
            }
        }
    }

    private fun summonToken(state: BattleState, side: Side, tokenId: String, count: Int): BattleState {
        val def = CardCatalog.getById(tokenId) ?: return state
        var s = state
        repeat(count) {
            val actor = if (side == Side.PLAYER) s.player else s.enemy
            if (actor.board.size < BattleState.MAX_BOARD_SIZE) {
                val seq = s.nextInstanceSeq
                val token = BoardMinion(
                    instanceId = "m_$seq",
                    definition = def,
                    attack = def.attack,
                    currentHealth = def.health,
                    maxHealth = def.health,
                    keywords = def.keywords,
                    attacksRemainingThisTurn = if (Keyword.CHARGE in def.keywords) 1 else 0
                )
                s = updateSide(s, side) { it.copy(board = it.board + token) }.copy(nextInstanceSeq = seq + 1)
            }
        }
        return s
    }

    private fun drawCards(state: BattleState, side: Side, count: Int): BattleState {
        var s = state
        repeat(count) {
            val actor = if (side == Side.PLAYER) s.player else s.enemy
            if (actor.deck.isEmpty()) {
                val nextFatigue = actor.fatigueCount + 1
                s = updateSide(s, side) { it.copy(fatigueCount = nextFatigue) }
                s = dealDamageToHero(s, side, nextFatigue)
                s = s.appendLog(
                    "${if (side == Side.PLAYER) "Усталость! Вы получаете" else "Усталость противника:"} $nextFatigue урона.",
                    side == Side.PLAYER
                )
            } else {
                val top = actor.deck.first()
                val rest = actor.deck.drop(1)
                if (actor.hand.size >= BattleState.MAX_HAND_SIZE) {
                    s = updateSide(s, side) { it.copy(deck = rest) }
                    s = s.appendLog("Рука полна! Карта «${top.nameRu}» сгорает.", side == Side.PLAYER)
                } else {
                    val seq = s.nextInstanceSeq
                    s = updateSide(s, side) {
                        it.copy(deck = rest, hand = it.hand + HandCard("hc_$seq", top))
                    }.copy(nextInstanceSeq = seq + 1)
                }
            }
        }
        return s
    }

    private fun dealDamageToTarget(
        state: BattleState,
        sourceSide: Side,
        targetId: String,
        amount: Int,
        freeze: Boolean,
        lifesteal: Boolean,
        poisonous: Boolean
    ): BattleState {
        if (amount <= 0 && !freeze) return state
        var next = state
        if (targetId == BattleState.HERO_TARGET_PLAYER || targetId == BattleState.HERO_TARGET_ENEMY) {
            val victimSide = if (targetId == BattleState.HERO_TARGET_PLAYER) Side.PLAYER else Side.ENEMY
            next = dealDamageToHero(next, victimSide, amount, freeze)
            if (sourceSide == Side.PLAYER && victimSide == Side.ENEMY) {
                next = next.copy(totalDamageDealt = next.totalDamageDealt + amount)
            }
            if (lifesteal && amount > 0) {
                next = healHero(next, sourceSide, amount)
            }
            return next
        }

        // Target is a minion
        val onPlayerBoard = next.player.board.any { it.instanceId == targetId }
        val onEnemyBoard = next.enemy.board.any { it.instanceId == targetId }
        if (!onPlayerBoard && !onEnemyBoard) return next
        val victimSide = if (onPlayerBoard) Side.PLAYER else Side.ENEMY

        var damageApplied = 0
        next = updateSide(next, victimSide) { hero ->
            hero.copy(
                board = hero.board.map { m ->
                    if (m.instanceId != targetId) m
                    else if (Keyword.DIVINE_SHIELD in m.keywords && amount > 0) {
                        m.copy(
                            keywords = m.keywords - Keyword.DIVINE_SHIELD,
                            frozen = m.frozen || freeze
                        )
                    } else {
                        damageApplied = amount
                        val nextHp = if (poisonous && amount > 0) 0 else m.currentHealth - amount
                        m.copy(
                            currentHealth = nextHp,
                            frozen = m.frozen || freeze
                        )
                    }
                }
            )
        }
        val impactLabel = if (damageApplied == 0 && amount > 0) "Щит!" else "-$damageApplied"
        next = next.addImpact(targetId, impactLabel, isHeal = false)
        if (sourceSide == Side.PLAYER && victimSide == Side.ENEMY && damageApplied > 0) {
            next = next.copy(totalDamageDealt = next.totalDamageDealt + damageApplied)
        }
        if (lifesteal && damageApplied > 0) {
            next = healHero(next, sourceSide, damageApplied)
        }
        return next
    }

    private fun dealDamageToHero(
        state: BattleState,
        victimSide: Side,
        amount: Int,
        freeze: Boolean = false
    ): BattleState {
        if (amount <= 0 && !freeze) return state
        val victim = if (victimSide == Side.PLAYER) state.player else state.enemy
        val absorbed = minOf(victim.armor, amount)
        val remainingDmg = amount - absorbed
        val targetId = if (victimSide == Side.PLAYER) BattleState.HERO_TARGET_PLAYER else BattleState.HERO_TARGET_ENEMY
        return updateSide(state, victimSide) {
            it.copy(
                armor = it.armor - absorbed,
                hp = (it.hp - remainingDmg).coerceAtLeast(0),
                heroFrozen = it.heroFrozen || freeze
            )
        }.addImpact(targetId, "-$amount", isHeal = false)
    }

    private fun healHero(state: BattleState, side: Side, amount: Int): BattleState {
        if (amount <= 0) return state
        val targetId = if (side == Side.PLAYER) BattleState.HERO_TARGET_PLAYER else BattleState.HERO_TARGET_ENEMY
        return updateSide(state, side) {
            it.copy(hp = (it.hp + amount).coerceAtMost(it.maxHp))
        }.addImpact(targetId, "+$amount", isHeal = true)
    }

    private fun resolveDeaths(state: BattleState, depth: Int = 0): BattleState {
        if (depth > 4) return state
        val deadPlayer = state.player.board.filter { it.currentHealth <= 0 }
        val deadEnemy = state.enemy.board.filter { it.currentHealth <= 0 }
        if (deadPlayer.isEmpty() && deadEnemy.isEmpty()) return state

        var next = state.copy(
            player = state.player.copy(board = state.player.board.filter { it.currentHealth > 0 }),
            enemy = state.enemy.copy(board = state.enemy.board.filter { it.currentHealth > 0 })
        )

        for (m in deadPlayer) {
            if (next.player.heroClass == HeroClass.WARLOCK) {
                next = healHero(next, Side.PLAYER, 2)
                next = dealDamageToTarget(next, Side.PLAYER, BattleState.HERO_TARGET_ENEMY, 1, freeze = false, lifesteal = false, poisonous = false)
            }
            for (eff in m.definition.effects.filter { it.timing == EffectTiming.DEATHRATTLE }) {
                next = applyEffect(next, Side.PLAYER, eff, targetId = null, isSpell = false)
            }
        }
        for (m in deadEnemy) {
            if (next.enemy.heroClass == HeroClass.WARLOCK) {
                next = healHero(next, Side.ENEMY, 2)
                next = dealDamageToTarget(next, Side.ENEMY, BattleState.HERO_TARGET_PLAYER, 1, freeze = false, lifesteal = false, poisonous = false)
            }
            for (eff in m.definition.effects.filter { it.timing == EffectTiming.DEATHRATTLE }) {
                next = applyEffect(next, Side.ENEMY, eff, targetId = null, isSpell = false)
            }
        }
        return resolveDeaths(next, depth + 1)
    }

    private fun checkWinCondition(state: BattleState): BattleState {
        if (state.phase == BattlePhase.GAME_OVER) return state
        val playerDead = state.player.hp <= 0
        val enemyDead = state.enemy.hp <= 0
        if (!playerDead && !enemyDead) return state

        val winner = if (enemyDead && !playerDead) MatchWinner.PLAYER else if (enemyDead && playerDead) MatchWinner.PLAYER else MatchWinner.ENEMY
        val bossReward = state.bossId?.let { id -> CardCatalog.campaignBosses.firstOrNull { it.id == id }?.goldReward }
        val gold = if (winner == MatchWinner.PLAYER) {
            when {
                state.mode == MatchMode.TUTORIAL && state.tutorialStage == 6 -> 60
                state.mode == MatchMode.TUTORIAL -> 20
                else -> bossReward ?: 40
            }
        } else {
            if (state.mode == MatchMode.TUTORIAL) 0 else 15
        }
        return state.copy(
            phase = BattlePhase.GAME_OVER,
            winner = winner,
            goldEarned = gold,
            targetingMode = null
        ).appendLog(
            if (winner == MatchWinner.PLAYER) "Победа! Награда: $gold золота." else "Поражение! Вы получили $gold золота за опыт.",
            winner == MatchWinner.PLAYER
        )
    }

    private inline fun updateSide(
        state: BattleState,
        side: Side,
        transform: (HeroCombatState) -> HeroCombatState
    ): BattleState = when (side) {
        Side.PLAYER -> state.copy(player = transform(state.player))
        Side.ENEMY -> state.copy(enemy = transform(state.enemy))
    }

    private fun BattleState.appendLog(text: String, isPlayer: Boolean): BattleState {
        val seq = nextInstanceSeq
        val entry = BattleLogEntry("log_$seq", turnNumber, text, isPlayer)
        return copy(
            battleLog = (listOf(entry) + battleLog).take(15),
            nextInstanceSeq = seq + 1
        )
    }

    private fun BattleState.addImpact(targetId: String, text: String, isHeal: Boolean): BattleState {
        val seq = nextInstanceSeq
        val flash = ImpactFlash("imp_$seq", targetId, text, isHeal)
        return copy(
            recentImpacts = (recentImpacts + flash).takeLast(6),
            nextInstanceSeq = seq + 1
        )
    }
}
