package com.example.game.engine

import com.example.game.model.CardEffect
import com.example.game.model.CardType
import com.example.game.model.Keyword
import com.example.game.model.TargetRequirement

sealed interface AiDecision {
    data class PlayCard(val handCardId: String, val targetId: String?) : AiDecision
    data class UseHeroPower(val targetId: String?) : AiDecision
    data class MinionAttack(val attackerId: String, val targetId: String) : AiDecision
    data class HeroAttack(val targetId: String) : AiDecision
    data object EndTurn : AiDecision
}

object AiTactician {

    fun decideNextAction(state: BattleState): AiDecision {
        if (state.phase != BattlePhase.AI_THINKING) return AiDecision.EndTurn

        val ai = state.enemy
        val player = state.player

        // 1. Check lethal on player hero if no Taunt blocks face
        val playerTaunts = player.board.filter { Keyword.TAUNT in it.keywords }
        if (playerTaunts.isEmpty()) {
            val totalBoardDamage = ai.board.filter { it.canAttack }.sumOf { it.attack * it.attacksRemainingThisTurn } +
                (if (ai.canHeroAttack) ai.attackThisTurn else 0)
            if (totalBoardDamage >= player.hp + player.armor) {
                val readyMinion = ai.board.firstOrNull { it.canAttack }
                if (readyMinion != null) {
                    return AiDecision.MinionAttack(readyMinion.instanceId, BattleState.HERO_TARGET_PLAYER)
                }
                if (ai.canHeroAttack) {
                    return AiDecision.HeroAttack(BattleState.HERO_TARGET_PLAYER)
                }
            }
        }

        // 2. Play Coin if it unlocks a stronger card in hand
        val coin = ai.hand.firstOrNull { it.definition.id == "tok_coin" }
        if (coin != null && ai.hand.any { it.definition.manaCost == ai.mana + 1 && BattleEngine.canPlayCard(state, Side.ENEMY, it.copy()) }) {
            return AiDecision.PlayCard(coin.instanceId, null)
        }

        // 3. Play best affordable card (prefer minions if board has room, or efficient removal spells)
        val playableCards = ai.hand
            .filter { it.definition.id != "tok_coin" && BattleEngine.canPlayCard(state, Side.ENEMY, it) }
            .sortedByDescending { scorePlayableCard(state, it) }

        val bestCard = playableCards.firstOrNull()
        if (bestCard != null && scorePlayableCard(state, bestCard) > 0) {
            val targetId = chooseCardTarget(state, bestCard)
            val req = bestCard.definition.effects.firstOrNull()?.targetRequirement ?: TargetRequirement.NONE
            if (req == TargetRequirement.NONE || targetId != null) {
                return AiDecision.PlayCard(bestCard.instanceId, targetId)
            }
        }

        // 4. Perform smart minion attacks
        val readyAttacker = ai.board.firstOrNull { it.canAttack }
        if (readyAttacker != null) {
            val targetId = chooseAttackTarget(state, readyAttacker)
            return AiDecision.MinionAttack(readyAttacker.instanceId, targetId)
        }

        // 5. Perform Hero Attack if available
        if (ai.canHeroAttack) {
            val heroTarget = if (playerTaunts.isNotEmpty()) {
                playerTaunts.minByOrNull { it.currentHealth }!!.instanceId
            } else {
                val killable = player.board.firstOrNull { it.currentHealth <= ai.attackThisTurn && it.attack <= 3 }
                killable?.instanceId ?: BattleState.HERO_TARGET_PLAYER
            }
            return AiDecision.HeroAttack(heroTarget)
        }

        // 6. Use Hero Power if spare mana & beneficial
        if (!ai.usedHeroPowerThisTurn && ai.mana >= ai.heroPowerCost) {
            val canDraw = !(ai.heroClass == com.example.game.model.HeroClass.WARLOCK && ai.hp <= 8)
            val hasRoom = !(state.bossId == "boss_mort" && ai.board.size >= BattleState.MAX_BOARD_SIZE)
            if (canDraw && hasRoom) {
                val hpTarget = player.board.firstOrNull { it.currentHealth == 1 }?.instanceId
                    ?: player.board.maxByOrNull { it.attack }?.instanceId
                    ?: BattleState.HERO_TARGET_PLAYER
                return AiDecision.UseHeroPower(hpTarget)
            }
        }

        return AiDecision.EndTurn
    }

    private fun scorePlayableCard(state: BattleState, handCard: HandCard): Int {
        val def = handCard.definition
        val ai = state.enemy
        val player = state.player

        if (def.type == CardType.MINION) {
            return def.manaCost * 10 + def.attack + def.health + def.keywords.size * 3
        }

        val firstEff = def.effects.firstOrNull() ?: return 1
        return when (firstEff) {
            is CardEffect.DamageAllMinions -> {
                val enemyPower = player.board.sumOf { it.attack + it.currentHealth }
                val ownPower = ai.board.sumOf { it.attack + it.currentHealth }
                if (enemyPower > ownPower + 2) 45 else -10
            }
            is CardEffect.DamageAllEnemies, is CardEffect.FreezeAllEnemyMinions -> {
                if (player.board.size >= 2) 55 else 15
            }
            is CardEffect.DamageTarget, is CardEffect.FreezeTarget, is CardEffect.DrainTarget -> {
                if (player.board.isNotEmpty() || player.hp <= 8) 40 else 10
            }
            is CardEffect.DrawCards -> if (ai.hand.size <= 5) 30 else 5
            is CardEffect.BuffTargetMinion -> if (ai.board.isNotEmpty()) 38 else -10
            else -> def.manaCost * 8 + 10
        }
    }

    private fun chooseCardTarget(state: BattleState, handCard: HandCard): String? {
        val req = handCard.definition.effects.firstOrNull()?.targetRequirement ?: return null
        return when (req) {
            TargetRequirement.NONE -> null
            TargetRequirement.FRIENDLY_MINION -> state.enemy.board.maxByOrNull { it.attack + it.currentHealth }?.instanceId
            TargetRequirement.ANY_ENEMY, TargetRequirement.ANY_CHARACTER -> {
                val dmg = when (val eff = handCard.definition.effects.firstOrNull()) {
                    is CardEffect.DamageTarget -> eff.amount + state.enemy.spellDamageBonus
                    is CardEffect.FreezeTarget -> eff.damage + state.enemy.spellDamageBonus
                    is CardEffect.DrainTarget -> eff.damage + state.enemy.spellDamageBonus
                    else -> 2
                }
                if (state.player.hp + state.player.armor <= dmg) {
                    BattleState.HERO_TARGET_PLAYER
                } else {
                    state.player.board
                        .filter { it.currentHealth <= dmg || Keyword.TAUNT in it.keywords }
                        .maxByOrNull { it.attack }?.instanceId
                        ?: state.player.board.maxByOrNull { it.attack }?.instanceId
                        ?: BattleState.HERO_TARGET_PLAYER
                }
            }
        }
    }

    private fun chooseAttackTarget(state: BattleState, attacker: BoardMinion): String {
        val taunts = state.player.board.filter { Keyword.TAUNT in it.keywords }
        if (taunts.isNotEmpty()) {
            return taunts.firstOrNull { it.currentHealth <= attacker.attack && it.attack < attacker.currentHealth }?.instanceId
                ?: taunts.minByOrNull { it.currentHealth }!!.instanceId
        }

        // Look for clean favorable trade (kills enemy without dying, or poisonous trade up)
        val favorable = state.player.board
            .filter { enemy ->
                val canKill = attacker.attack >= enemy.currentHealth || Keyword.POISONOUS in attacker.keywords
                val survives = Keyword.DIVINE_SHIELD in attacker.keywords || enemy.attack < attacker.currentHealth
                canKill && (survives || enemy.attack >= 4 || Keyword.SPELL_DAMAGE in enemy.keywords)
            }
            .maxByOrNull { it.attack }

        return favorable?.instanceId ?: BattleState.HERO_TARGET_PLAYER
    }
}
