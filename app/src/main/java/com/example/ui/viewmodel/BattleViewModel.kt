package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.engine.AiDecision
import com.example.game.engine.AiTactician
import com.example.game.engine.BattleEngine
import com.example.game.engine.BattlePhase
import com.example.game.engine.BattleState
import com.example.game.engine.BoardMinion
import com.example.game.engine.HandCard
import com.example.game.engine.Side
import com.example.game.engine.TargetingMode
import com.example.game.model.CampaignBoss
import com.example.game.model.CardDefinition
import com.example.game.model.HeroClass
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BattleViewModel : ViewModel() {

    private val _battleState = MutableStateFlow<BattleState?>(null)
    val battleState: StateFlow<BattleState?> = _battleState.asStateFlow()

    private var aiJob: Job? = null
    private var matchRecorded = false
    private var onMatchFinishedCallback: ((BattleState) -> Unit)? = null

    fun startDuel(
        playerHero: HeroClass,
        playerDeckIds: List<String>,
        enemyHero: HeroClass,
        onMatchFinished: (BattleState) -> Unit
    ) {
        aiJob?.cancel()
        matchRecorded = false
        onMatchFinishedCallback = onMatchFinished
        _battleState.value = BattleEngine.createDuelMatch(
            playerHero = playerHero,
            playerDeckIds = playerDeckIds,
            enemyHero = enemyHero
        )
    }

    fun startCampaign(
        playerHero: HeroClass,
        playerDeckIds: List<String>,
        boss: CampaignBoss,
        onMatchFinished: (BattleState) -> Unit
    ) {
        aiJob?.cancel()
        matchRecorded = false
        onMatchFinishedCallback = onMatchFinished
        _battleState.value = BattleEngine.createCampaignMatch(
            playerHero = playerHero,
            playerDeckIds = playerDeckIds,
            boss = boss
        )
    }

    fun toggleMulliganCard(handCardId: String) {
        updateState { BattleEngine.toggleMulliganCard(it, handCardId) }
    }

    fun confirmMulligan() {
        updateState { BattleEngine.confirmMulligan(it) }
    }

    fun onHandCardClicked(handCard: HandCard) {
        val state = _battleState.value ?: return
        if (state.phase != BattlePhase.PLAYER_TURN) return

        // If already targeting with this same card, cancel
        val currentTarget = state.targetingMode
        if (currentTarget is TargetingMode.SpellCast && currentTarget.handCard.instanceId == handCard.instanceId) {
            cancelTargeting()
            return
        }

        if (BattleEngine.canPlayCard(state, Side.PLAYER, handCard)) {
            updateState { BattleEngine.playHandCard(it, Side.PLAYER, handCard.instanceId) }
        } else {
            inspectCard(handCard.definition)
        }
    }

    fun onPlayerMinionClicked(minion: BoardMinion) {
        val state = _battleState.value ?: return
        if (state.phase != BattlePhase.PLAYER_TURN) return

        val mode = state.targetingMode
        if (mode is TargetingMode.SpellCast) {
            val valid = BattleEngine.validTargetsFor(state, mode)
            if (minion.instanceId in valid) {
                updateState {
                    BattleEngine.playHandCard(it, Side.PLAYER, mode.handCard.instanceId, minion.instanceId)
                }
                return
            }
        }

        if (mode is TargetingMode.MinionAttack && mode.attackerInstanceId == minion.instanceId) {
            cancelTargeting()
            return
        }

        if (minion.canAttack) {
            _battleState.value = state.copy(targetingMode = TargetingMode.MinionAttack(minion.instanceId))
        } else {
            inspectCard(minion.definition)
        }
    }

    fun onPlayerHeroClicked() {
        val state = _battleState.value ?: return
        if (state.phase != BattlePhase.PLAYER_TURN) return

        val mode = state.targetingMode
        if (mode is TargetingMode.SpellCast) {
            val valid = BattleEngine.validTargetsFor(state, mode)
            if (BattleState.HERO_TARGET_PLAYER in valid) {
                updateState {
                    BattleEngine.playHandCard(it, Side.PLAYER, mode.handCard.instanceId, BattleState.HERO_TARGET_PLAYER)
                }
                return
            }
        }

        if (mode is TargetingMode.HeroAttack) {
            cancelTargeting()
            return
        }

        if (state.player.canHeroAttack) {
            _battleState.value = state.copy(targetingMode = TargetingMode.HeroAttack)
        }
    }

    fun onEnemyMinionClicked(minion: BoardMinion) {
        val state = _battleState.value ?: return
        if (state.phase != BattlePhase.PLAYER_TURN) {
            inspectCard(minion.definition)
            return
        }
        val mode = state.targetingMode
        if (mode == null) {
            inspectCard(minion.definition)
            return
        }
        val valid = BattleEngine.validTargetsFor(state, mode)
        if (minion.instanceId !in valid) return

        applyTargetingAction(mode, minion.instanceId)
    }

    fun onEnemyHeroClicked() {
        val state = _battleState.value ?: return
        if (state.phase != BattlePhase.PLAYER_TURN) return
        val mode = state.targetingMode ?: return
        val valid = BattleEngine.validTargetsFor(state, mode)
        if (BattleState.HERO_TARGET_ENEMY !in valid) return

        applyTargetingAction(mode, BattleState.HERO_TARGET_ENEMY)
    }

    fun onHeroPowerClicked() {
        val state = _battleState.value ?: return
        if (state.phase != BattlePhase.PLAYER_TURN) return
        if (state.targetingMode is TargetingMode.HeroPowerTarget) {
            cancelTargeting()
            return
        }
        updateState { BattleEngine.useHeroPower(it, Side.PLAYER) }
    }

    private fun applyTargetingAction(mode: TargetingMode, targetId: String) {
        when (mode) {
            is TargetingMode.MinionAttack -> {
                updateState { BattleEngine.performMinionAttack(it, Side.PLAYER, mode.attackerInstanceId, targetId) }
            }
            TargetingMode.HeroAttack -> {
                updateState { BattleEngine.performHeroAttack(it, Side.PLAYER, targetId) }
            }
            is TargetingMode.SpellCast -> {
                updateState { BattleEngine.playHandCard(it, Side.PLAYER, mode.handCard.instanceId, targetId) }
            }
            TargetingMode.HeroPowerTarget -> {
                updateState { BattleEngine.useHeroPower(it, Side.PLAYER, targetId) }
            }
        }
    }

    fun cancelTargeting() {
        _battleState.value = _battleState.value?.copy(targetingMode = null)
    }

    fun inspectCard(card: CardDefinition) {
        _battleState.value = _battleState.value?.copy(inspectedCard = card)
    }

    fun dismissInspect() {
        _battleState.value = _battleState.value?.copy(inspectedCard = null)
    }

    fun endTurn() {
        val state = _battleState.value ?: return
        if (state.phase != BattlePhase.PLAYER_TURN) return
        updateState { BattleEngine.endPlayerTurn(it) }
        launchAiTurnLoop()
    }

    fun concedeMatch() {
        aiJob?.cancel()
        updateState { BattleEngine.concede(it) }
    }

    fun clearBattle() {
        aiJob?.cancel()
        _battleState.value = null
    }

    private fun launchAiTurnLoop() {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            delay(750L)
            var guard = 0
            while (guard < 24) {
                val current = _battleState.value ?: break
                if (current.phase != BattlePhase.AI_THINKING) break

                when (val decision = AiTactician.decideNextAction(current)) {
                    is AiDecision.PlayCard -> {
                        updateState { BattleEngine.playHandCard(it, Side.ENEMY, decision.handCardId, decision.targetId) }
                    }
                    is AiDecision.UseHeroPower -> {
                        updateState { BattleEngine.useHeroPower(it, Side.ENEMY, decision.targetId) }
                    }
                    is AiDecision.MinionAttack -> {
                        updateState { BattleEngine.performMinionAttack(it, Side.ENEMY, decision.attackerId, decision.targetId) }
                    }
                    is AiDecision.HeroAttack -> {
                        updateState { BattleEngine.performHeroAttack(it, Side.ENEMY, decision.targetId) }
                    }
                    AiDecision.EndTurn -> {
                        updateState { BattleEngine.startNextPlayerTurn(it) }
                        break
                    }
                }
                guard++
                delay(650L)
            }
            val after = _battleState.value
            if (after != null && after.phase == BattlePhase.AI_THINKING) {
                updateState { BattleEngine.startNextPlayerTurn(it) }
            }
        }
    }

    private inline fun updateState(transform: (BattleState) -> BattleState) {
        val current = _battleState.value ?: return
        val next = transform(current)
        _battleState.value = next
        if (next.phase == BattlePhase.GAME_OVER && !matchRecorded) {
            matchRecorded = true
            onMatchFinishedCallback?.invoke(next)
        }
    }
}
