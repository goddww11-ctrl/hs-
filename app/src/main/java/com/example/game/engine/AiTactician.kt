package com.example.game.engine

import com.example.game.model.CardEffect
import com.example.game.model.CardType
import com.example.game.model.EffectTiming
import com.example.game.model.HeroClass
import com.example.game.model.Keyword
import com.example.game.model.TargetRequirement

sealed interface AiDecision {
    data class PlayCard(val handCardId: String, val targetId: String?) : AiDecision
    data class UseHeroPower(val targetId: String?) : AiDecision
    data class MinionAttack(val attackerId: String, val targetId: String) : AiDecision
    data class HeroAttack(val targetId: String) : AiDecision
    data object EndTurn : AiDecision
}

data class HintRecommendation(
    val decision: AiDecision,
    val reasonRu: String
)

object AiTactician {

    fun decideNextAction(state: BattleState): AiDecision {
        if (state.phase != BattlePhase.AI_THINKING) return AiDecision.EndTurn
        return recommendBestMove(state, Side.ENEMY).decision
    }

    /**
     * Computes the strongest likely move for either PLAYER (used by the universal "Подсказка" button)
     * or ENEMY (used by the AI opponent).
     */
    fun recommendBestMove(state: BattleState, side: Side): HintRecommendation {
        val actor = if (side == Side.PLAYER) state.player else state.enemy
        val opponent = if (side == Side.PLAYER) state.enemy else state.player
        val enemyHeroTarget = if (side == Side.PLAYER) BattleState.HERO_TARGET_ENEMY else BattleState.HERO_TARGET_PLAYER
        val validPhase = if (side == Side.PLAYER) BattlePhase.PLAYER_TURN else BattlePhase.AI_THINKING
        if (state.phase != validPhase) {
            return HintRecommendation(AiDecision.EndTurn, "Сейчас не ваш ход")
        }

        val enemyTaunts = opponent.board.filter { Keyword.TAUNT in it.keywords }
        val opponentEffectiveHp = opponent.hp + opponent.armor

        // 1. Check immediate board + hero lethal when no Taunt blocks face
        if (enemyTaunts.isEmpty()) {
            val totalBoardDamage = actor.board.filter { it.canAttack }.sumOf { it.attack * it.attacksRemainingThisTurn } +
                (if (actor.canHeroAttack) actor.attackThisTurn else 0)
            if (totalBoardDamage >= opponentEffectiveHp) {
                val readyMinion = actor.board.firstOrNull { it.canAttack }
                if (readyMinion != null) {
                    return HintRecommendation(
                        AiDecision.MinionAttack(readyMinion.instanceId, enemyHeroTarget),
                        "Летальная атака «${readyMinion.definition.nameRu}»!"
                    )
                }
                if (actor.canHeroAttack) {
                    return HintRecommendation(
                        AiDecision.HeroAttack(enemyHeroTarget),
                        "Финальный удар героем!"
                    )
                }
            }
        }

        // 2. Check immediate lethal direct-damage spell
        val lethalSpell = actor.hand
            .filter { it.definition.type == CardType.SPELL && BattleEngine.canPlayCard(state, side, it) }
            .firstOrNull { hc ->
                val dmg = directFaceDamageOf(state, side, hc)
                dmg >= opponentEffectiveHp && dmg > 0
            }
        if (lethalSpell != null) {
            val req = lethalSpell.definition.effects.firstOrNull()?.targetRequirement ?: TargetRequirement.NONE
            val targetId = if (req == TargetRequirement.NONE) null else enemyHeroTarget
            return HintRecommendation(
                AiDecision.PlayCard(lethalSpell.instanceId, targetId),
                "Добивание заклинанием «${lethalSpell.definition.nameRu}»!"
            )
        }

        // 3. Check immediate lethal Mage Hero Power
        if (!actor.usedHeroPowerThisTurn && actor.mana >= actor.heroPowerCost && actor.heroClass == HeroClass.MAGE) {
            val hpDmg = if (actor.heroPowerLevel >= 2) 3 else 1
            if (hpDmg >= opponentEffectiveHp) {
                return HintRecommendation(
                    AiDecision.UseHeroPower(enemyHeroTarget),
                    "Добивание силой героя «${actor.heroPowerNameRu}»!"
                )
            }
        }

        // 4. Play Coin if it unlocks a stronger card in hand
        val coin = actor.hand.firstOrNull { it.definition.id == "tok_coin" }
        if (coin != null && actor.hand.any {
                it.definition.id != "tok_coin" &&
                    BattleEngine.effectiveManaCost(state, side, it.definition) == actor.mana + 1
            }
        ) {
            return HintRecommendation(
                AiDecision.PlayCard(coin.instanceId, null),
                "Монетка даёт ману на более сильную карту!"
            )
        }

        // 5. Evaluate best playable card
        val playableCards = actor.hand
            .filter { it.definition.id != "tok_coin" && BattleEngine.canPlayCard(state, side, it) }
            .map { it to scorePlayableCard(state, side, it) }
            .sortedByDescending { it.second }

        val bestPair = playableCards.firstOrNull()
        if (bestPair != null && bestPair.second > 0) {
            val bestCard = bestPair.first
            val targetId = chooseCardTarget(state, side, bestCard)
            val req = bestCard.definition.effects.firstOrNull()?.targetRequirement ?: TargetRequirement.NONE
            if (req == TargetRequirement.NONE || targetId != null) {
                return HintRecommendation(
                    AiDecision.PlayCard(bestCard.instanceId, targetId),
                    reasonForCard(bestCard.definition.nameRu, bestCard.definition.type)
                )
            }
        }

        // 6. High-value Hero Power before attacks if it upgrades/empowers board via INSPIRE or kills Taunt/1-HP threat
        if (!actor.usedHeroPowerThisTurn && actor.mana >= actor.heroPowerCost) {
            val hasInspire = actor.board.any { m -> m.definition.effects.any { it.timing == EffectTiming.INSPIRE } }
            val hasShieldSlam = actor.heroClass == HeroClass.WARRIOR && actor.hand.any { it.definition.id == "w_shield_slam" }
            val safeWarlockDraw = !(actor.heroClass == HeroClass.WARLOCK && actor.heroPowerLevel < 2 && actor.hp <= 8)
            val hasRoom = !(side == Side.ENEMY && state.bossId == "boss_mort" && actor.board.size >= BattleState.MAX_BOARD_SIZE)
            if ((hasInspire || hasShieldSlam) && safeWarlockDraw && hasRoom) {
                val hpTarget = chooseHeroPowerTarget(state, side)
                return HintRecommendation(
                    AiDecision.UseHeroPower(hpTarget),
                    "Сила героя «${actor.heroPowerNameRu}» усиливает стол!"
                )
            }
        }

        // 7. Smart minion attacks
        val readyAttacker = actor.board
            .filter { it.canAttack }
            .maxByOrNull { it.attack }
        if (readyAttacker != null) {
            val targetId = chooseAttackTarget(state, side, readyAttacker)
            val targetLabel = when (targetId) {
                enemyHeroTarget -> "героя врага"
                else -> opponent.board.firstOrNull { it.instanceId == targetId }?.definition?.nameRu ?: "врага"
            }
            return HintRecommendation(
                AiDecision.MinionAttack(readyAttacker.instanceId, targetId),
                "Атака «${readyAttacker.definition.nameRu}» → $targetLabel"
            )
        }

        // 8. Hero Attack if available
        if (actor.canHeroAttack) {
            val heroTarget = if (enemyTaunts.isNotEmpty()) {
                enemyTaunts.minByOrNull { it.currentHealth }!!.instanceId
            } else {
                val killable = opponent.board.firstOrNull { it.currentHealth <= actor.attackThisTurn && it.attack <= 3 }
                killable?.instanceId ?: enemyHeroTarget
            }
            val label = if (heroTarget == enemyHeroTarget) "героя врага" else "вражеское существо"
            return HintRecommendation(
                AiDecision.HeroAttack(heroTarget),
                "Удар героем → $label"
            )
        }

        // 9. Spare-mana Hero Power
        if (!actor.usedHeroPowerThisTurn && actor.mana >= actor.heroPowerCost) {
            val canDraw = !(actor.heroClass == HeroClass.WARLOCK && actor.heroPowerLevel < 2 && actor.hp <= 8)
            val hasRoom = !(side == Side.ENEMY && state.bossId == "boss_mort" && actor.board.size >= BattleState.MAX_BOARD_SIZE)
            if (canDraw && hasRoom) {
                val hpTarget = chooseHeroPowerTarget(state, side)
                return HintRecommendation(
                    AiDecision.UseHeroPower(hpTarget),
                    "Сила героя: «${actor.heroPowerNameRu}»"
                )
            }
        }

        return HintRecommendation(AiDecision.EndTurn, "Полезных ходов нет — передача хода")
    }

    private fun reasonForCard(nameRu: String, type: CardType): String =
        if (type == CardType.SPELL) "Сыграно заклинание «$nameRu»" else "Призвано существо «$nameRu»"

    private fun directFaceDamageOf(state: BattleState, side: Side, handCard: HandCard): Int {
        val actor = if (side == Side.PLAYER) state.player else state.enemy
        val opponent = if (side == Side.PLAYER) state.enemy else state.player
        val spellBonus = actor.spellDamageBonus
        var total = 0
        for (eff in handCard.definition.effects) {
            total += when (eff) {
                is CardEffect.DamageTarget -> eff.amount + spellBonus
                is CardEffect.DamageAllEnemies -> eff.amount + spellBonus
                is CardEffect.DrainTarget -> eff.damage + spellBonus
                is CardEffect.FreezeTarget -> eff.damage + spellBonus
                is CardEffect.DamageTargetByArmor -> actor.armor + spellBonus
                is CardEffect.DamageTargetBonusIfFrozen -> {
                    (if (opponent.heroFrozen) eff.frozenDamage else eff.baseDamage) + spellBonus
                }
                is CardEffect.DamageEnemyHeroAndHeal -> eff.amount + spellBonus
                else -> 0
            }
        }
        return total
    }

    private fun chooseHeroPowerTarget(state: BattleState, side: Side): String {
        val actor = if (side == Side.PLAYER) state.player else state.enemy
        val opponent = if (side == Side.PLAYER) state.enemy else state.player
        val enemyHeroTarget = if (side == Side.PLAYER) BattleState.HERO_TARGET_ENEMY else BattleState.HERO_TARGET_PLAYER
        val dmg = if (actor.heroPowerLevel >= 2) 3 else 1
        return opponent.board.firstOrNull { it.currentHealth <= dmg }?.instanceId
            ?: opponent.board.maxByOrNull { it.attack }?.instanceId
            ?: enemyHeroTarget
    }

    private fun scorePlayableCard(state: BattleState, side: Side, handCard: HandCard): Int {
        val def = handCard.definition
        val actor = if (side == Side.PLAYER) state.player else state.enemy
        val opponent = if (side == Side.PLAYER) state.enemy else state.player

        if (def.type == CardType.MINION) {
            val hasUpgradeHp = def.effects.any { it is CardEffect.UpgradeHeroPower }
            val hasInspire = def.effects.any { it.timing == EffectTiming.INSPIRE }
            val hasSpellDmg = Keyword.SPELL_DAMAGE in def.keywords
            val hasCharge = Keyword.CHARGE in def.keywords
            return def.manaCost * 10 +
                def.attack + def.health +
                def.keywords.size * 3 +
                (if (hasUpgradeHp && actor.heroPowerLevel < 2) 55 else 0) +
                (if (hasInspire) 16 else 0) +
                (if (hasSpellDmg && actor.hand.any { it.definition.type == CardType.SPELL }) 22 else 0) +
                (if (hasCharge) 10 else 0)
        }

        val firstEff = def.effects.firstOrNull() ?: return 1
        return when (firstEff) {
            is CardEffect.ActivateHeroAura -> 95
            is CardEffect.DamageAllMinions -> {
                val enemyPower = opponent.board.sumOf { it.attack + it.currentHealth }
                val ownPower = actor.board.sumOf { it.attack + it.currentHealth }
                if (enemyPower > ownPower + 2) 50 else -10
            }
            is CardEffect.DamageAllEnemies, is CardEffect.FreezeAllEnemyMinions -> {
                if (opponent.board.size >= 2) 58 else 18
            }
            is CardEffect.FreezeTarget -> {
                val hasShatter = actor.hand.any { it.definition.id == "m_frost_shatter" }
                if (opponent.board.isNotEmpty() || opponent.hp <= 8) {
                    if (hasShatter) 60 else 42
                } else 10
            }
            is CardEffect.DamageTarget, is CardEffect.DrainTarget -> {
                if (opponent.board.isNotEmpty() || opponent.hp <= 8) {
                    val healBonus = if (firstEff is CardEffect.DrainTarget && actor.hp <= actor.maxHp - 3) 14 else 0
                    42 + healBonus
                } else 12
            }
            is CardEffect.DamageTargetByArmor -> if (actor.armor >= 3 && (opponent.board.isNotEmpty() || opponent.hp <= 10)) 52 else -5
            is CardEffect.DamageTargetBonusIfFrozen -> {
                val anyFrozen = opponent.board.any { it.frozen } || opponent.heroFrozen
                if (anyFrozen) 64 else if (opponent.board.isNotEmpty() || opponent.hp <= 8) 30 else 8
            }
            is CardEffect.DrawCards -> if (actor.hand.size <= 5) 32 else 5
            is CardEffect.BuffTargetMinion -> if (actor.board.isNotEmpty()) 40 else -10
            is CardEffect.BuffAllAllies -> if (actor.board.size >= 2) 54 else 16
            else -> def.manaCost * 8 + 14
        }
    }

    private fun chooseCardTarget(state: BattleState, side: Side, handCard: HandCard): String? {
        val actor = if (side == Side.PLAYER) state.player else state.enemy
        val opponent = if (side == Side.PLAYER) state.enemy else state.player
        val enemyHeroTarget = if (side == Side.PLAYER) BattleState.HERO_TARGET_ENEMY else BattleState.HERO_TARGET_PLAYER
        val req = handCard.definition.effects.firstOrNull()?.targetRequirement ?: return null
        return when (req) {
            TargetRequirement.NONE -> null
            TargetRequirement.FRIENDLY_MINION -> actor.board.maxByOrNull { it.attack + it.currentHealth }?.instanceId
            TargetRequirement.ANY_ENEMY, TargetRequirement.ANY_CHARACTER -> {
                val dmg = when (val eff = handCard.definition.effects.firstOrNull()) {
                    is CardEffect.DamageTarget -> eff.amount + actor.spellDamageBonus
                    is CardEffect.FreezeTarget -> eff.damage + actor.spellDamageBonus
                    is CardEffect.DrainTarget -> eff.damage + actor.spellDamageBonus
                    is CardEffect.DamageTargetByArmor -> actor.armor + actor.spellDamageBonus
                    is CardEffect.DamageTargetBonusIfFrozen -> {
                        val frozenMinion = opponent.board.firstOrNull { it.frozen }
                        if (frozenMinion != null) return frozenMinion.instanceId
                        if (opponent.heroFrozen) return enemyHeroTarget
                        eff.baseDamage + actor.spellDamageBonus
                    }
                    else -> 2
                }
                if (opponent.hp + opponent.armor <= dmg) {
                    enemyHeroTarget
                } else {
                    opponent.board
                        .filter { it.currentHealth <= dmg || Keyword.TAUNT in it.keywords }
                        .maxByOrNull { it.attack }?.instanceId
                        ?: opponent.board.maxByOrNull { it.attack }?.instanceId
                        ?: enemyHeroTarget
                }
            }
        }
    }

    private fun chooseAttackTarget(state: BattleState, side: Side, attacker: BoardMinion): String {
        val opponent = if (side == Side.PLAYER) state.enemy else state.player
        val enemyHeroTarget = if (side == Side.PLAYER) BattleState.HERO_TARGET_ENEMY else BattleState.HERO_TARGET_PLAYER
        val taunts = opponent.board.filter { Keyword.TAUNT in it.keywords }
        if (taunts.isNotEmpty()) {
            return taunts.firstOrNull { it.currentHealth <= attacker.attack && it.attack < attacker.currentHealth }?.instanceId
                ?: taunts.minByOrNull { it.currentHealth }!!.instanceId
        }

        // Deathrattle sweepers (like Алхимик костей) strongly favor trading into a big enemy to pop their board-wide effect
        val hasBoardDeathrattle = attacker.definition.effects.any {
            it.timing == EffectTiming.DEATHRATTLE && it is CardEffect.DamageAllEnemies
        }
        if (hasBoardDeathrattle && opponent.board.isNotEmpty()) {
            return opponent.board.maxByOrNull { it.attack }!!.instanceId
        }

        // Look for clean favorable trade (kills enemy without dying, or poisonous trade up)
        val favorable = opponent.board
            .filter { enemy ->
                val canKill = attacker.attack >= enemy.currentHealth || Keyword.POISONOUS in attacker.keywords
                val survives = Keyword.DIVINE_SHIELD in attacker.keywords || enemy.attack < attacker.currentHealth
                canKill && (survives || enemy.attack >= 4 || Keyword.SPELL_DAMAGE in enemy.keywords)
            }
            .maxByOrNull { it.attack }

        return favorable?.instanceId ?: enemyHeroTarget
    }
}
