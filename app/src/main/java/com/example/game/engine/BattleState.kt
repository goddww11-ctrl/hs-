package com.example.game.engine

import com.example.game.model.ArenaTheme
import com.example.game.model.CardDefinition
import com.example.game.model.HeroAura
import com.example.game.model.HeroClass
import com.example.game.model.Keyword

enum class MatchMode {
    CAMPAIGN,
    DUEL,
    TUTORIAL
}

enum class BattlePhase {
    MULLIGAN,
    PLAYER_TURN,
    AI_THINKING,
    GAME_OVER
}

enum class MatchWinner {
    PLAYER,
    ENEMY
}

enum class Side {
    PLAYER,
    ENEMY
}

data class HandCard(
    val instanceId: String,
    val definition: CardDefinition
)

data class BoardMinion(
    val instanceId: String,
    val definition: CardDefinition,
    val attack: Int,
    val currentHealth: Int,
    val maxHealth: Int,
    val keywords: Set<Keyword>,
    val attacksRemainingThisTurn: Int,
    val frozen: Boolean = false
) {
    val canAttack: Boolean
        get() = attacksRemainingThisTurn > 0 && !frozen && attack > 0
}

data class HeroCombatState(
    val side: Side,
    val nameRu: String,
    val heroClass: HeroClass,
    val hp: Int,
    val maxHp: Int,
    val armor: Int = 0,
    val attackThisTurn: Int = 0,
    val heroAttackedThisTurn: Boolean = false,
    val heroFrozen: Boolean = false,
    val mana: Int = 1,
    val maxMana: Int = 1,
    val usedHeroPowerThisTurn: Boolean = false,
    val heroPowerLevel: Int = 1,
    val heroPowerNameRu: String = heroClass.heroPowerNameRu,
    val heroPowerDescRu: String = heroClass.heroPowerDescRu,
    val heroPowerCost: Int = heroClass.heroPowerCost,
    val activeAura: HeroAura? = null,
    val spellsCastThisTurn: Int = 0,
    val fatigueCount: Int = 0,
    val deck: List<CardDefinition> = emptyList(),
    val hand: List<HandCard> = emptyList(),
    val board: List<BoardMinion> = emptyList()
) {
    val canHeroAttack: Boolean
        get() = attackThisTurn > 0 && !heroAttackedThisTurn && !heroFrozen

    val spellDamageBonus: Int
        get() = board.count { Keyword.SPELL_DAMAGE in it.keywords } +
            if (activeAura == HeroAura.RUNE_SINGULARITY) 2 else 0
}

sealed interface TargetingMode {
    data class MinionAttack(val attackerInstanceId: String) : TargetingMode
    data object HeroAttack : TargetingMode
    data class SpellCast(val handCard: HandCard) : TargetingMode
    data object HeroPowerTarget : TargetingMode
}

data class BattleLogEntry(
    val id: String,
    val turn: Int,
    val textRu: String,
    val isPlayerAction: Boolean
)

data class ImpactFlash(
    val id: String,
    val targetId: String, // "PLAYER_HERO", "ENEMY_HERO", or minion instanceId
    val text: String,
    val isHeal: Boolean
)

data class BattleState(
    val mode: MatchMode,
    val arenaTheme: ArenaTheme = ArenaTheme.INFERNAL,
    val bossId: String? = null,
    val tutorialStage: Int? = null,
    val phase: BattlePhase = BattlePhase.MULLIGAN,
    val turnNumber: Int = 1,
    val player: HeroCombatState,
    val enemy: HeroCombatState,
    val mulliganSelectedIds: Set<String> = emptySet(),
    val targetingMode: TargetingMode? = null,
    val inspectedCard: CardDefinition? = null,
    val battleLog: List<BattleLogEntry> = emptyList(),
    val recentImpacts: List<ImpactFlash> = emptyList(),
    val totalDamageDealt: Int = 0,
    val winner: MatchWinner? = null,
    val goldEarned: Int = 0,
    val nextInstanceSeq: Int = 100
) {
    companion object {
        const val MAX_BOARD_SIZE = 6
        const val MAX_HAND_SIZE = 8
        const val MAX_MANA = 10
        const val HERO_TARGET_PLAYER = "PLAYER_HERO"
        const val HERO_TARGET_ENEMY = "ENEMY_HERO"
    }
}
