package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.game.engine.BattleEngine
import com.example.game.engine.BattlePhase
import com.example.game.engine.BattleState
import com.example.game.engine.BoardMinion
import com.example.game.engine.HandCard
import com.example.game.engine.MatchMode
import com.example.game.engine.MatchWinner
import com.example.game.engine.Side
import com.example.game.engine.TargetingMode
import com.example.game.model.ArenaTheme
import com.example.game.model.HeroClass
import com.example.game.model.Keyword
import com.example.game.model.TargetRequirement
import com.example.game.tutorial.TutorialCatalog
import com.example.ui.components.BattleBoardCoordinates
import com.example.ui.components.BoardDropZoneGlow
import com.example.ui.components.BoardMinionCardView
import com.example.ui.components.CardDetailDialog
import com.example.ui.components.DragKind
import com.example.ui.components.FloatingCombatPopupsOverlay
import com.example.ui.components.FloatingDraggedCardOverlay
import com.example.ui.components.HandCardView
import com.example.ui.components.HeroPortraitBadge
import com.example.ui.components.TargetingArrowCanvas
import com.example.ui.components.TutorialSpotlightOverlay
import com.example.ui.components.computeTutorialGuidance
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.ManaCrystalBlue
import com.example.ui.theme.ManaCrystalDark
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ReadyEmerald
import com.example.ui.theme.TavernBorder
import com.example.ui.theme.TavernMahogany
import com.example.ui.theme.TavernObsidian
import com.example.ui.theme.TavernWoodElevated
import com.example.ui.theme.TavernWoodSurface
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BattleScreen(
    state: BattleState,
    onToggleMulligan: (String) -> Unit,
    onConfirmMulligan: () -> Unit,
    onHandCardClick: (HandCard) -> Unit,
    onPlayHandCardWithTarget: (HandCard, String?) -> Unit = { card, _ -> onHandCardClick(card) },
    onDragMinionAttack: (String, String) -> Unit = { _, _ -> },
    onDragHeroAttack: (String) -> Unit = {},
    onDragHeroPower: (String) -> Unit = {},
    onPlayerMinionClick: (com.example.game.engine.BoardMinion) -> Unit,
    onEnemyMinionClick: (com.example.game.engine.BoardMinion) -> Unit,
    onPlayerHeroClick: () -> Unit,
    onEnemyHeroClick: () -> Unit,
    onHeroPowerClick: () -> Unit,
    onCancelTargeting: () -> Unit,
    onEndTurn: () -> Unit,
    onConcede: () -> Unit,
    onDismissInspect: () -> Unit,
    onExitToTavern: () -> Unit,
    onSwitchArena: () -> Unit = {},
    hintToastText: String? = null,
    onUseHint: () -> Unit = {},
    onNextTutorialStage: ((Int) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coords = remember { BattleBoardCoordinates() }
    val hitPaddingPx = with(density) { 22.dp.toPx() }
    val dropMarginPx = with(density) { 30.dp.toPx() }
    val latestState by rememberUpdatedState(state)

    var showLogDialog by remember { mutableStateOf(false) }
    var showConcedeDialog by remember { mutableStateOf(false) }
    var showPassiveDialog by remember { mutableStateOf(false) }
    var turnBannerText by remember { mutableStateOf<String?>(null) }
    var isHandFocused by remember { mutableStateOf(false) }
    var previousHandSize by remember { mutableIntStateOf(state.player.hand.size) }
    var activeDrag by remember { mutableStateOf<DragKind?>(null) }
    var lastHoveredTargetId by remember { mutableStateOf<String?>(null) }
    var inspectedBoardMinion by remember { mutableStateOf<BoardMinion?>(null) }
    var inspectedHandCard by remember { mutableStateOf<HandCard?>(null) }

    // Clear stale minion and hand card coordinates whenever membership changes
    LaunchedEffect(state.player.board, state.enemy.board) {
        val aliveIds = (state.player.board + state.enemy.board).map { it.instanceId }.toSet()
        coords.minionRects.keys.filterNot { it in aliveIds }.forEach { coords.minionRects.remove(it) }
    }
    LaunchedEffect(state.player.hand) {
        val handIds = state.player.hand.map { it.instanceId }.toSet()
        coords.handCardRects.keys.filterNot { it in handIds }.forEach { coords.handCardRects.remove(it) }
    }

    LaunchedEffect(state.turnNumber, state.phase) {
        when (state.phase) {
            BattlePhase.PLAYER_TURN -> {
                turnBannerText = "Ваш ход • Ход ${state.turnNumber}"
                delay(950)
                turnBannerText = null
            }
            BattlePhase.AI_THINKING -> {
                isHandFocused = false
                activeDrag = null
                turnBannerText = "Ход противника"
                delay(700)
                turnBannerText = null
            }
            else -> {
                isHandFocused = false
                activeDrag = null
                turnBannerText = null
            }
        }
    }

    LaunchedEffect(state.targetingMode) {
        if (state.targetingMode != null) {
            isHandFocused = false
        }
    }

    LaunchedEffect(state.player.hand.size) {
        if (state.player.hand.size < previousHandSize) {
            isHandFocused = false
        }
        previousHandSize = state.player.hand.size
    }

    BackHandler {
        when {
            activeDrag != null -> activeDrag = null
            state.phase == BattlePhase.GAME_OVER -> onExitToTavern()
            state.targetingMode != null -> onCancelTargeting()
            isHandFocused -> isHandFocused = false
            else -> showConcedeDialog = true
        }
    }

    val effectiveTargetingMode: TargetingMode? = remember(state.targetingMode, activeDrag) {
        when (val drag = activeDrag) {
            is DragKind.MinionAttack -> TargetingMode.MinionAttack(drag.attackerId)
            is DragKind.HeroAttack -> TargetingMode.HeroAttack
            is DragKind.HeroPowerTarget -> TargetingMode.HeroPowerTarget
            is DragKind.PlayCard -> if (drag.isTargeted) TargetingMode.SpellCast(drag.handCard) else null
            null -> state.targetingMode
        }
    }

    val validTargets = remember(state, effectiveTargetingMode) {
        BattleEngine.validTargetsFor(state, effectiveTargetingMode)
    }

    val hoveredTargetId: String? = remember(activeDrag, validTargets, hitPaddingPx) {
        val drag = activeDrag ?: return@remember null
        if (drag is DragKind.PlayCard && !drag.isTargeted) return@remember null
        coords.findValidTargetAt(drag.currentLocal, validTargets, hitPaddingPx)
    }

    LaunchedEffect(hoveredTargetId) {
        if (hoveredTargetId != null && hoveredTargetId != lastHoveredTargetId) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        lastHoveredTargetId = hoveredTargetId
    }

    val hasAnyPlayableAction = remember(state) {
        state.phase == BattlePhase.PLAYER_TURN && (
            state.player.hand.any { BattleEngine.canPlayCard(state, Side.PLAYER, it) } ||
                state.player.board.any { it.canAttack } ||
                state.player.canHeroAttack ||
                (!state.player.usedHeroPowerThisTurn && state.player.mana >= state.player.heroPowerCost)
            )
    }

    val handContainerHeight by animateDpAsState(
        targetValue = if (isHandFocused) 152.dp else 82.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "hand_container_height"
    )
    val handAlpha by animateFloatAsState(
        targetValue = if (isHandFocused) 1f else 0.90f,
        animationSpec = tween(220),
        label = "hand_alpha"
    )

    val boardInteractionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TavernObsidian)
            .onGloballyPositioned { coords.rootOrigin = it.positionInRoot() }
            .clickable(
                interactionSource = boardInteractionSource,
                indication = null
            ) {
                if (isHandFocused) isHandFocused = false
            }
    ) {
        // === 3D ARENA BACKDROP ===
        Crossfade(
            targetState = state.arenaTheme,
            animationSpec = tween(durationMillis = 420),
            label = "arena_backdrop_crossfade"
        ) { arena ->
            Image(
                painter = painterResource(id = arena.boardRes),
                contentDescription = "3D-арена: ${arena.titleRu}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.84f
            )
        }

        // Top & bottom contrast vignette preserving crisp 3D arena center
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to TavernObsidian.copy(alpha = 0.72f),
                        0.26f to TavernObsidian.copy(alpha = 0.16f),
                        0.50f to Color.Transparent,
                        0.74f to TavernObsidian.copy(alpha = 0.20f),
                        1.0f to TavernObsidian.copy(alpha = 0.78f)
                    )
                )
        )

        ArenaAtmosphereCanvas(
            arenaTheme = state.arenaTheme,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // === ENEMY HUD ===
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    HeroPortraitBadge(
                        heroState = state.enemy,
                        isTargetable = BattleState.HERO_TARGET_ENEMY in validTargets,
                        isSelectedAttacker = false,
                        modifier = Modifier
                            .testTag("enemy_hero_portrait")
                            .onGloballyPositioned {
                                coords.enemyHeroRect = it.boundsInRoot().translate(-coords.rootOrigin)
                            },
                        onClick = {
                            isHandFocused = false
                            onEnemyHeroClick()
                        }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = state.enemy.nameRu,
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Мана ${state.enemy.mana}/${state.enemy.maxMana}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ManaCrystalBlue
                            )
                            Text(
                                text = "Карт: ${state.enemy.hand.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentMuted
                            )
                            Text(
                                text = "Колода: ${state.enemy.deck.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentMuted
                            )
                        }
                        Text(
                            text = "Сила: ${state.enemy.heroPowerNameRu}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BurnishedGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TavernObsidian.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, state.arenaTheme.accentColor.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                isHandFocused = false
                                onSwitchArena()
                            }
                            .testTag("switch_arena_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Landscape,
                                contentDescription = "Сменить 3D-арену",
                                tint = state.arenaTheme.accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = state.arenaTheme.titleRu,
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentCream,
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(
                        onClick = { showLogDialog = true },
                        modifier = Modifier.testTag("battle_log_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Журнал боя",
                            tint = BurnishedGold
                        )
                    }
                    IconButton(
                        onClick = { showConcedeDialog = true },
                        modifier = Modifier.testTag("concede_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = "Сдаться",
                            tint = HealthCrimson
                        )
                    }
                }
            }

            // === ENEMY 3D TABLE BOARD ===
            BoardZoneRow(
                emptyHint = "Стол противника пуст",
                minions = state.enemy.board,
                isPlayerBoard = false,
                arenaTheme = state.arenaTheme,
                validTargets = validTargets,
                selectedAttackerId = (effectiveTargetingMode as? TargetingMode.MinionAttack)?.attackerInstanceId,
                coordinates = coords,
                dragEnabled = false,
                onMinionClick = { minion ->
                    isHandFocused = false
                    onEnemyMinionClick(minion)
                },
                onMinionLongPress = { minion ->
                    isHandFocused = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    inspectedBoardMinion = minion
                },
                onEmptySpaceClick = { isHandFocused = false },
                modifier = Modifier.onGloballyPositioned {
                    coords.enemyBoardRect = it.boundsInRoot().translate(-coords.rootOrigin)
                }
            )

            // === CENTER TURN & TARGETING STRIP ===
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (state.recentImpacts.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 2.dp)
                    ) {
                        state.recentImpacts.takeLast(3).forEach { flash ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (flash.isHeal) ReadyEmerald.copy(alpha = 0.25f) else HealthCrimson.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, if (flash.isHeal) ReadyEmerald else HealthCrimson)
                            ) {
                                Text(
                                    text = flash.text,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ParchmentCream,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TavernMahogany.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, state.arenaTheme.accentColor.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val statusText = when {
                                state.targetingMode is TargetingMode.MinionAttack || state.targetingMode is TargetingMode.HeroAttack ->
                                    "Выберите цель для атаки"
                                state.targetingMode is TargetingMode.SpellCast ->
                                    "Выберите цель: ${state.targetingMode.handCard.definition.nameRu}"
                                state.targetingMode is TargetingMode.HeroPowerTarget ->
                                    "Выберите цель для силы героя"
                                state.phase == BattlePhase.PLAYER_TURN ->
                                    "Ход ${state.turnNumber} • Ваш ход"
                                state.phase == BattlePhase.AI_THINKING ->
                                    "Ход ${state.turnNumber} • Противник думает..."
                                else -> "Бой завершён"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (state.targetingMode != null) BurnishedGold else ParchmentCream
                            )
                            state.battleLog.firstOrNull()?.let { latest ->
                                Text(
                                    text = latest.textRu,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    isHandFocused = false
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUseHint()
                                },
                                enabled = state.phase == BattlePhase.PLAYER_TURN,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (state.phase == BattlePhase.PLAYER_TURN) ReadyEmerald else TavernBorder
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .onGloballyPositioned {
                                        coords.hintButtonRect = it.boundsInRoot().translate(-coords.rootOrigin)
                                    }
                                    .testTag("hint_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lightbulb,
                                    contentDescription = "Подсказка",
                                    tint = if (state.phase == BattlePhase.PLAYER_TURN) ReadyEmerald else ParchmentMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Подсказка",
                                    color = if (state.phase == BattlePhase.PLAYER_TURN) ReadyEmerald else ParchmentMuted,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (state.targetingMode != null) {
                                OutlinedButton(
                                    onClick = onCancelTargeting,
                                    border = BorderStroke(1.dp, HealthCrimson),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("cancel_targeting_button")
                                ) {
                                    Text("Отмена", color = HealthCrimson, style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        isHandFocused = false
                                        onEndTurn()
                                    },
                                    enabled = state.phase == BattlePhase.PLAYER_TURN,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (!hasAnyPlayableAction && state.phase == BattlePhase.PLAYER_TURN) {
                                            ReadyEmerald
                                        } else {
                                            BurnishedGold
                                        },
                                        contentColor = TavernObsidian
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .onGloballyPositioned {
                                            coords.endTurnRect = it.boundsInRoot().translate(-coords.rootOrigin)
                                        }
                                        .testTag("end_turn_button")
                                ) {
                                    Text(
                                        text = if (state.phase == BattlePhase.AI_THINKING) "Ждите..." else "Конец хода",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // === PLAYER 3D TABLE BOARD ===
            BoardZoneRow(
                emptyHint = "Разыграйте существ из руки",
                minions = state.player.board,
                isPlayerBoard = true,
                arenaTheme = state.arenaTheme,
                validTargets = validTargets,
                selectedAttackerId = (effectiveTargetingMode as? TargetingMode.MinionAttack)?.attackerInstanceId,
                coordinates = coords,
                dragEnabled = state.phase == BattlePhase.PLAYER_TURN,
                onMinionDragStart = { attackerId, startLocal, touchLocal ->
                    isHandFocused = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    activeDrag = DragKind.MinionAttack(attackerId, startLocal, touchLocal)
                },
                onMinionDragMove = { touchLocal ->
                    val current = activeDrag
                    if (current is DragKind.MinionAttack) {
                        activeDrag = current.copy(currentLocal = touchLocal)
                    }
                },
                onMinionDragEnd = {
                    val current = activeDrag
                    if (current is DragKind.MinionAttack) {
                        val validForAttacker = BattleEngine.validTargetsFor(
                            latestState,
                            TargetingMode.MinionAttack(current.attackerId)
                        )
                        val target = coords.findValidTargetAt(current.currentLocal, validForAttacker, hitPaddingPx)
                        if (target != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDragMinionAttack(current.attackerId, target)
                        }
                    }
                    activeDrag = null
                },
                onMinionDragCancel = { activeDrag = null },
                onMinionClick = { minion ->
                    isHandFocused = false
                    onPlayerMinionClick(minion)
                },
                onMinionLongPress = { minion ->
                    isHandFocused = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    inspectedBoardMinion = minion
                },
                onEmptySpaceClick = { isHandFocused = false },
                modifier = Modifier.onGloballyPositioned {
                    coords.playerBoardRect = it.boundsInRoot().translate(-coords.rootOrigin)
                }
            )

            // === PLAYER HUD ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        coords.playerHudTopY = it.boundsInRoot().top - coords.rootOrigin.y
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    var playerHeroCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    val canDragHeroAttack = state.phase == BattlePhase.PLAYER_TURN && state.player.canHeroAttack
                    HeroPortraitBadge(
                        heroState = state.player,
                        isTargetable = BattleState.HERO_TARGET_PLAYER in validTargets,
                        isSelectedAttacker = effectiveTargetingMode is TargetingMode.HeroAttack,
                        modifier = Modifier
                            .testTag("player_hero_portrait")
                            .onGloballyPositioned {
                                playerHeroCoords = it
                                coords.playerHeroRect = it.boundsInRoot().translate(-coords.rootOrigin)
                            }
                            .pointerInput(canDragHeroAttack, state.phase) {
                                if (!canDragHeroAttack) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { localOffset ->
                                        val touchLocal = playerHeroCoords?.localToRoot(localOffset)?.minus(coords.rootOrigin) ?: return@detectDragGestures
                                        val startCenter = coords.playerHeroRect?.center ?: touchLocal
                                        isHandFocused = false
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        activeDrag = DragKind.HeroAttack(startCenter, touchLocal)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val touchLocal = playerHeroCoords?.localToRoot(change.position)?.minus(coords.rootOrigin) ?: return@detectDragGestures
                                        val cur = activeDrag
                                        if (cur is DragKind.HeroAttack) {
                                            activeDrag = cur.copy(currentLocal = touchLocal)
                                        }
                                    },
                                    onDragEnd = {
                                        val cur = activeDrag
                                        if (cur is DragKind.HeroAttack) {
                                            val valid = BattleEngine.validTargetsFor(latestState, TargetingMode.HeroAttack)
                                            val target = coords.findValidTargetAt(cur.currentLocal, valid, hitPaddingPx)
                                            if (target != null) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onDragHeroAttack(target)
                                            }
                                        }
                                        activeDrag = null
                                    },
                                    onDragCancel = { activeDrag = null }
                                )
                            },
                        onClick = {
                            isHandFocused = false
                            onPlayerHeroClick()
                        }
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = state.player.heroClass.titleRu,
                                style = MaterialTheme.typography.titleMedium,
                                color = ParchmentCream
                            )
                            val aura = state.player.activeAura
                            if (aura != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = BurnishedGold.copy(alpha = 0.24f),
                                    border = BorderStroke(1.dp, BurnishedGold)
                                ) {
                                    Text(
                                        text = "✦ ${aura.shortRu}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BurnishedGold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.onGloballyPositioned {
                                coords.manaRect = it.boundsInRoot().translate(-coords.rootOrigin)
                            }
                        ) {
                            Text(
                                text = "${state.player.mana}/${state.player.maxMana}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ManaCrystalBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            repeat(state.player.maxMana) { idx ->
                                val filled = idx < state.player.mana
                                val gemScale by animateFloatAsState(
                                    targetValue = if (filled) 1.1f else 0.75f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "mana_gem_$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = gemScale
                                            scaleY = gemScale
                                        }
                                        .size(9.dp)
                                        .background(
                                            color = if (filled) ManaCrystalBlue else ManaCrystalDark,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Колода: ${state.player.deck.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentMuted
                            )
                            if (state.player.spellDamageBonus > 0) {
                                Text(
                                    text = "+${state.player.spellDamageBonus} к закл.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ManaCrystalBlue
                                )
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val passiveActive = when (state.player.heroClass) {
                        HeroClass.WARRIOR -> state.player.board.any { Keyword.TAUNT in it.keywords } || state.player.armor > 0
                        HeroClass.MAGE -> state.player.spellsCastThisTurn == 0
                        HeroClass.WARLOCK -> state.player.board.isNotEmpty()
                    }
                    val passiveShortLabel = when (state.player.heroClass) {
                        HeroClass.WARRIOR -> "+1🛡/ход"
                        HeroClass.MAGE -> if (state.player.spellsCastThisTurn == 0) "-1 мана" else "Исп."
                        HeroClass.WARLOCK -> "Жатва"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (passiveActive) state.player.heroClass.accentColor.copy(alpha = 0.24f) else TavernWoodElevated,
                        border = BorderStroke(
                            width = if (passiveActive) 1.5.dp else 1.dp,
                            color = if (passiveActive) BurnishedGold else state.player.heroClass.accentColor.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable {
                                isHandFocused = false
                                showPassiveDialog = true
                            }
                            .testTag("passive_ability_badge")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = "Пассивная способность: ${state.player.heroClass.passiveNameRu}",
                                tint = if (passiveActive) BurnishedGold else ParchmentMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = passiveShortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (passiveActive) ParchmentCream else ParchmentMuted,
                                maxLines = 1
                            )
                        }
                    }

                    val heroPowerReady = state.phase == BattlePhase.PLAYER_TURN &&
                        !state.player.usedHeroPowerThisTurn &&
                        state.player.mana >= state.player.heroPowerCost
                    val canDragHeroPower = heroPowerReady && state.player.heroClass == HeroClass.MAGE
                    var heroPowerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    val isUpgradedPower = state.player.heroPowerLevel >= 2
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (heroPowerReady) {
                            if (isUpgradedPower) BurnishedGold.copy(alpha = 0.24f) else state.player.heroClass.accentColor.copy(alpha = 0.4f)
                        } else TavernWoodSurface,
                        border = BorderStroke(
                            width = if (heroPowerReady || isUpgradedPower) 2.dp else 1.dp,
                            color = when {
                                effectiveTargetingMode is TargetingMode.HeroPowerTarget -> BurnishedGold
                                isUpgradedPower && heroPowerReady -> BurnishedGold
                                heroPowerReady -> ReadyEmerald
                                isUpgradedPower -> BurnishedGold.copy(alpha = 0.55f)
                                else -> TavernBorder
                            }
                        ),
                        modifier = Modifier
                            .onGloballyPositioned {
                                heroPowerCoords = it
                                coords.heroPowerRect = it.boundsInRoot().translate(-coords.rootOrigin)
                            }
                            .pointerInput(canDragHeroPower, state.phase) {
                                if (!canDragHeroPower) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { localOffset ->
                                        val touchLocal = heroPowerCoords?.localToRoot(localOffset)?.minus(coords.rootOrigin) ?: return@detectDragGestures
                                        val startCenter = coords.heroPowerRect?.center ?: touchLocal
                                        isHandFocused = false
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        activeDrag = DragKind.HeroPowerTarget(startCenter, touchLocal)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val touchLocal = heroPowerCoords?.localToRoot(change.position)?.minus(coords.rootOrigin) ?: return@detectDragGestures
                                        val cur = activeDrag
                                        if (cur is DragKind.HeroPowerTarget) {
                                            activeDrag = cur.copy(currentLocal = touchLocal)
                                        }
                                    },
                                    onDragEnd = {
                                        val cur = activeDrag
                                        if (cur is DragKind.HeroPowerTarget) {
                                            val valid = BattleEngine.validTargetsFor(latestState, TargetingMode.HeroPowerTarget)
                                            val target = coords.findValidTargetAt(cur.currentLocal, valid, hitPaddingPx)
                                            if (target != null) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onDragHeroPower(target)
                                            }
                                        }
                                        activeDrag = null
                                    },
                                    onDragCancel = { activeDrag = null }
                                )
                            }
                            .clickable(enabled = heroPowerReady || state.targetingMode is TargetingMode.HeroPowerTarget) {
                                isHandFocused = false
                                onHeroPowerClick()
                            }
                            .testTag("hero_power_button")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = state.player.heroPowerNameRu,
                                    tint = if (heroPowerReady) BurnishedGold else ParchmentMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${state.player.heroPowerCost}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ManaCrystalBlue
                                )
                            }
                            Text(
                                text = state.player.heroPowerNameRu,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (heroPowerReady) ParchmentCream else ParchmentMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // === FOCUS-AWARE NON-SCROLLING PLAYER HAND FAN ===
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isHandFocused) {
                        BurnishedGold.copy(alpha = 0.22f)
                    } else {
                        TavernObsidian.copy(alpha = 0.68f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isHandFocused) BurnishedGold else TavernBorder.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .clickable { isHandFocused = !isHandFocused }
                        .testTag("hand_focus_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isHandFocused) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                            contentDescription = if (isHandFocused) "Свернуть руку" else "Увеличить руку",
                            tint = if (isHandFocused) BurnishedGold else ParchmentMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isHandFocused) {
                                "Рука (${state.player.hand.size}) • Зажмите карту для деталей"
                            } else {
                                "Рука (${state.player.hand.size}) • Увеличить"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isHandFocused) BurnishedGold else ParchmentCream
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(handContainerHeight)
                        .graphicsLayer { alpha = handAlpha },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val handList = state.player.hand
                    val count = handList.size
                    val baseCardW = 98.dp
                    val baseCardH = 140.dp
                    val availW = (maxWidth - 8.dp).coerceAtLeast(180.dp)

                    val targetScale = if (isHandFocused) {
                        when {
                            count <= 3 -> 0.98f
                            count <= 5 -> 0.92f
                            else -> 0.84f
                        }
                    } else {
                        when {
                            count <= 4 -> 0.56f
                            count <= 6 -> 0.52f
                            else -> 0.48f
                        }
                    }

                    val scaledCardW = baseCardW * targetScale
                    val desiredGap = if (isHandFocused) 8.dp else 4.dp
                    val naturalTotalW = scaledCardW * count + desiredGap * (count - 1).coerceAtLeast(0)
                    val stepW = if (count <= 1) {
                        0.dp
                    } else if (naturalTotalW <= availW) {
                        scaledCardW + desiredGap
                    } else {
                        ((availW - scaledCardW) / (count - 1)).coerceAtLeast(24.dp)
                    }
                    val actualFanW = if (count <= 1) scaledCardW else stepW * (count - 1) + scaledCardW
                    val startX = ((maxWidth - actualFanW) / 2f).coerceAtLeast(0.dp)
                    val midIndex = (count - 1) / 2f

                    val animatedScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "hand_fan_scale"
                    )

                    Box(modifier = Modifier.fillMaxSize()) {
                        handList.forEachIndexed { idx, handCard ->
                            val playable = state.phase == BattlePhase.PLAYER_TURN &&
                                BattleEngine.canPlayCard(state, Side.PLAYER, handCard)
                            val selected = (effectiveTargetingMode as? TargetingMode.SpellCast)?.handCard?.instanceId == handCard.instanceId
                            val isBeingDragged = (activeDrag as? DragKind.PlayCard)?.handCard?.instanceId == handCard.instanceId
                            val effectiveCost = BattleEngine.effectiveManaCost(state, Side.PLAYER, handCard.definition)
                            val targetReq = handCard.definition.effects.firstOrNull()?.targetRequirement ?: TargetRequirement.NONE
                            val isTargetedCard = targetReq != TargetRequirement.NONE
                            val isFriendlyOnly = targetReq == TargetRequirement.FRIENDLY_MINION
                            var cardLayoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                            val offsetFromCenter = idx - midIndex
                            val fanAngle = if (count <= 2) 0f else (offsetFromCenter * if (isHandFocused) 1.6f else 2.2f).coerceIn(-8f, 8f)
                            val arcDropDp = (abs(offsetFromCenter) * if (isHandFocused) 1.8f else 2.0f).dp
                            val targetX = startX + stepW * idx + (scaledCardW - baseCardW) / 2f
                            val animatedX by animateDpAsState(
                                targetValue = targetX,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
                                label = "hand_x_${handCard.instanceId}"
                            )
                            val yAdjust = (handContainerHeight - baseCardH) / 2f + arcDropDp
                            val cardZIndex = when {
                                isBeingDragged -> 50f
                                selected -> 40f
                                playable -> 10f + idx * 0.1f
                                else -> idx * 0.1f
                            }

                            Box(
                                modifier = Modifier
                                    .offset(x = animatedX, y = yAdjust)
                                    .zIndex(cardZIndex)
                                    .requiredSize(width = baseCardW, height = baseCardH)
                                    .onGloballyPositioned {
                                        cardLayoutCoords = it
                                        coords.handCardRects[handCard.instanceId] =
                                            it.boundsInRoot().translate(-coords.rootOrigin)
                                    }
                                    .graphicsLayer {
                                        scaleX = animatedScale
                                        scaleY = animatedScale
                                        rotationZ = fanAngle
                                        alpha = if (isBeingDragged && !isTargetedCard) 0.22f else 1f
                                    }
                                    .pointerInput(handCard.instanceId, playable, state.phase) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val pointerId = down.id
                                            var totalDx = 0f
                                            var totalDy = 0f
                                            var dragging = false
                                            var longPressed = false
                                            val longPressDeadline = System.currentTimeMillis() + 380L

                                            while (true) {
                                                val remaining = (longPressDeadline - System.currentTimeMillis()).coerceAtLeast(1L)
                                                val event = if (!dragging && !longPressed) {
                                                    withTimeoutOrNull(remaining) { awaitPointerEvent() }
                                                } else {
                                                    awaitPointerEvent()
                                                }

                                                if (event == null) {
                                                    // Long-press fired: open detailed card preview + mechanic tooltips
                                                    longPressed = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    inspectedBoardMinion = null
                                                    inspectedHandCard = handCard
                                                    continue
                                                }

                                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                if (!change.pressed) {
                                                    if (longPressed) {
                                                        change.consume()
                                                    } else if (dragging) {
                                                        val cur = activeDrag
                                                        if (cur is DragKind.PlayCard) {
                                                            if (cur.isTargeted) {
                                                                val validForSpell = BattleEngine.validTargetsFor(
                                                                    latestState,
                                                                    TargetingMode.SpellCast(cur.handCard)
                                                                )
                                                                val target = coords.findValidTargetAt(
                                                                    cur.currentLocal,
                                                                    validForSpell,
                                                                    hitPaddingPx
                                                                )
                                                                if (target != null) {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    onPlayHandCardWithTarget(cur.handCard, target)
                                                                }
                                                            } else if (coords.isInDropZone(cur.currentLocal, dropMarginPx)) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                onPlayHandCardWithTarget(cur.handCard, null)
                                                            }
                                                        }
                                                        activeDrag = null
                                                    }
                                                    break
                                                }

                                                if (longPressed) {
                                                    change.consume()
                                                    continue
                                                }

                                                val delta = change.positionChange()
                                                totalDx += delta.x
                                                totalDy += delta.y

                                                if (!dragging) {
                                                    if (playable && totalDy < -14f && abs(totalDy) >= abs(totalDx) * 0.75f) {
                                                        dragging = true
                                                        change.consume()
                                                        val startLocal = cardLayoutCoords?.let {
                                                            it.boundsInRoot().translate(-coords.rootOrigin).center
                                                        } ?: return@awaitEachGesture
                                                        val touchLocal = cardLayoutCoords?.localToRoot(change.position)?.minus(coords.rootOrigin)
                                                            ?: startLocal
                                                        isHandFocused = true
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        activeDrag = DragKind.PlayCard(
                                                            handCard = handCard,
                                                            effectiveManaCost = effectiveCost,
                                                            isTargeted = isTargetedCard,
                                                            isFriendlyTargetOnly = isFriendlyOnly,
                                                            startLocal = startLocal,
                                                            currentLocal = touchLocal,
                                                            lastDeltaX = delta.x
                                                        )
                                                    } else if (abs(totalDx) > 16f || abs(totalDy) > 16f) {
                                                        // Moved enough to cancel long-press
                                                        longPressed = false
                                                        break
                                                    }
                                                } else {
                                                    change.consume()
                                                    val touchLocal = cardLayoutCoords?.localToRoot(change.position)?.minus(coords.rootOrigin)
                                                        ?: continue
                                                    val cur = activeDrag
                                                    if (cur is DragKind.PlayCard) {
                                                        activeDrag = cur.copy(
                                                            currentLocal = touchLocal,
                                                            lastDeltaX = cur.lastDeltaX * 0.65f + delta.x * 0.35f
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                HandCardView(
                                    card = handCard.definition,
                                    playable = playable,
                                    selected = selected,
                                    effectiveManaCost = effectiveCost,
                                    modifier = Modifier.testTag("hand_card_${handCard.definition.id}"),
                                    onClick = {
                                        if (activeDrag != null) return@HandCardView
                                        if (!isHandFocused) {
                                            isHandFocused = true
                                        } else {
                                            onHandCardClick(handCard)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // === DRAG-TO-PLAY DROP ZONE, FLOATING CARD, TARGETING ARROW & COMBAT POPUPS ===
        val currentDrag = activeDrag
        val readyToDropUntargeted = currentDrag is DragKind.PlayCard &&
            !currentDrag.isTargeted &&
            coords.isInDropZone(currentDrag.currentLocal, dropMarginPx)

        BoardDropZoneGlow(
            visible = currentDrag is DragKind.PlayCard && !currentDrag.isTargeted,
            boardRect = coords.playerBoardRect,
            heroClass = state.player.heroClass,
            modifier = Modifier.fillMaxSize()
        )

        if (currentDrag is DragKind.PlayCard) {
            val pulledAboveHud = coords.isInDropZone(currentDrag.currentLocal, dropMarginPx)
            if (currentDrag.isTargeted && pulledAboveHud) {
                TargetingArrowCanvas(
                    start = currentDrag.startLocal,
                    end = currentDrag.currentLocal,
                    hoveredTargetRect = hoveredTargetId?.let { coords.rectForTarget(it) },
                    heroClass = state.player.heroClass,
                    isFriendlyBuff = currentDrag.isFriendlyTargetOnly,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                FloatingDraggedCardOverlay(
                    drag = currentDrag,
                    isReadyToDrop = readyToDropUntargeted,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else if (currentDrag != null) {
            TargetingArrowCanvas(
                start = currentDrag.startLocal,
                end = currentDrag.currentLocal,
                hoveredTargetRect = hoveredTargetId?.let { coords.rectForTarget(it) },
                heroClass = state.player.heroClass,
                isFriendlyBuff = false,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (state.recentImpacts.isNotEmpty() && state.phase != BattlePhase.MULLIGAN) {
            FloatingCombatPopupsOverlay(
                impacts = state.recentImpacts,
                coordinates = coords,
                modifier = Modifier.fillMaxSize()
            )
        }

        // === TUTORIAL SPOTLIGHT OVERLAY ===
        val tutorialGuidance = remember(state) { computeTutorialGuidance(state) }
        if (tutorialGuidance != null && activeDrag == null && state.phase == BattlePhase.PLAYER_TURN &&
            inspectedBoardMinion == null && inspectedHandCard == null && state.inspectedCard == null
        ) {
            TutorialSpotlightOverlay(
                guidance = tutorialGuidance,
                coordinates = coords,
                onAutoHint = onUseHint,
                modifier = Modifier.fillMaxSize()
            )
        }

        // === HINT ACTION EXPLANATION BANNER ===
        AnimatedVisibility(
            visible = hintToastText != null && state.phase != BattlePhase.GAME_OVER,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(200)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TavernMahogany.copy(alpha = 0.95f),
                border = BorderStroke(1.5.dp, ReadyEmerald),
                shadowElevation = 8.dp,
                modifier = Modifier.testTag("hint_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lightbulb,
                        contentDescription = null,
                        tint = ReadyEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = hintToastText ?: "",
                        style = MaterialTheme.typography.labelMedium,
                        color = ParchmentCream,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // === ANIMATED TURN TRANSITION BANNER ===
        AnimatedVisibility(
            visible = turnBannerText != null && state.mode != MatchMode.TUTORIAL &&
                state.phase != BattlePhase.MULLIGAN && state.phase != BattlePhase.GAME_OVER,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.86f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 1.06f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = TavernMahogany.copy(alpha = 0.94f),
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 14.dp
            ) {
                Text(
                    text = turnBannerText ?: "",
                    style = MaterialTheme.typography.headlineSmall,
                    color = BurnishedGold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                )
            }
        }

        // === MULLIGAN OVERLAY ===
        AnimatedVisibility(
            visible = state.phase == BattlePhase.MULLIGAN,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f),
            exit = fadeOut(tween(200))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TavernObsidian.copy(alpha = 0.88f))
                    .safeDrawingPadding()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Стартовая рука",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BurnishedGold
                    )
                    Text(
                        text = "Нажмите, чтобы заменить • Зажмите карту для деталей",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentMuted,
                        textAlign = TextAlign.Center
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val count = state.player.hand.size.coerceAtLeast(1)
                        val cardW = 98.dp
                        val cardH = 140.dp
                        val gap = 10.dp
                        val totalW = cardW * count + gap * (count - 1)
                        val scale = if (totalW > maxWidth) (maxWidth / totalW).coerceIn(0.68f, 1f) else 1f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gap * scale, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            state.player.hand.forEach { handCard ->
                                val markedForSwap = handCard.instanceId in state.mulliganSelectedIds
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = cardW * scale, height = cardH * scale),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .requiredSize(width = cardW, height = cardH)
                                                .graphicsLayer {
                                                    scaleX = scale
                                                    scaleY = scale
                                                }
                                                .pointerInput(handCard.instanceId) {
                                                    awaitEachGesture {
                                                        val down = awaitFirstDown(requireUnconsumed = false)
                                                        val pointerId = down.id
                                                        var totalDx = 0f
                                                        var totalDy = 0f
                                                        var longPressed = false
                                                        val deadline = System.currentTimeMillis() + 380L

                                                        while (true) {
                                                            val remaining = (deadline - System.currentTimeMillis()).coerceAtLeast(1L)
                                                            val event = if (!longPressed) {
                                                                withTimeoutOrNull(remaining) { awaitPointerEvent() }
                                                            } else {
                                                                awaitPointerEvent()
                                                            }
                                                            if (event == null) {
                                                                longPressed = true
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                inspectedBoardMinion = null
                                                                inspectedHandCard = handCard
                                                                continue
                                                            }
                                                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                            if (!change.pressed) {
                                                                if (longPressed) change.consume()
                                                                break
                                                            }
                                                            if (longPressed) {
                                                                change.consume()
                                                                continue
                                                            }
                                                            val delta = change.positionChange()
                                                            totalDx += delta.x
                                                            totalDy += delta.y
                                                            if (abs(totalDx) > 16f || abs(totalDy) > 16f) {
                                                                break
                                                            }
                                                        }
                                                    }
                                                }
                                        ) {
                                            HandCardView(
                                                card = handCard.definition,
                                                playable = !markedForSwap,
                                                selected = markedForSwap,
                                                onClick = { onToggleMulligan(handCard.instanceId) }
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (markedForSwap) "Заменить" else "Оставить",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (markedForSwap) HealthCrimson else ReadyEmerald
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onConfirmMulligan,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = TavernObsidian
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("confirm_mulligan_button")
                    ) {
                        Text(
                            text = "Начать битву!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Card Inspection Dialog (from long-press on board minion, long-press on hand/mulligan, or ViewModel)
    val liveInspectedMinion = inspectedBoardMinion
    val liveInspectedHand = inspectedHandCard
    when {
        liveInspectedMinion != null -> {
            CardDetailDialog(
                card = liveInspectedMinion.definition,
                unlocked = true,
                boardMinion = liveInspectedMinion,
                onDismiss = { inspectedBoardMinion = null }
            )
        }
        liveInspectedHand != null -> {
            val effectiveCost = BattleEngine.effectiveManaCost(state, Side.PLAYER, liveInspectedHand.definition)
            CardDetailDialog(
                card = liveInspectedHand.definition,
                unlocked = true,
                effectiveManaCost = effectiveCost,
                onDismiss = { inspectedHandCard = null }
            )
        }
        state.inspectedCard != null -> {
            CardDetailDialog(
                card = state.inspectedCard,
                unlocked = true,
                onDismiss = onDismissInspect
            )
        }
    }

    // Passive Ability Dialog
    if (showPassiveDialog) {
        val h = state.player.heroClass
        AlertDialog(
            onDismissRequest = { showPassiveDialog = false },
            containerColor = TavernMahogany,
            titleContentColor = BurnishedGold,
            textContentColor = ParchmentCream,
            title = { Text("Пассив: ${h.passiveNameRu}") },
            text = { Text(h.passiveDescRu) },
            confirmButton = {
                TextButton(onClick = { showPassiveDialog = false }) {
                    Text("Понятно", color = BurnishedGold)
                }
            }
        )
    }

    // Battle Log Dialog
    if (showLogDialog) {
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            containerColor = TavernMahogany,
            titleContentColor = BurnishedGold,
            textContentColor = ParchmentCream,
            title = { Text("Журнал боя") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.battleLog, key = { it.id }) { entry ->
                        Text(
                            text = "[Ход ${entry.turn}] ${entry.textRu}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (entry.isPlayerAction) ParchmentCream else ParchmentMuted
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLogDialog = false }) {
                    Text("Закрыть", color = BurnishedGold)
                }
            }
        )
    }

    // Concede Confirmation
    if (showConcedeDialog) {
        AlertDialog(
            onDismissRequest = { showConcedeDialog = false },
            containerColor = TavernMahogany,
            titleContentColor = BurnishedGold,
            textContentColor = ParchmentCream,
            title = { Text("Признать поражение?") },
            text = { Text("Бой будет завершён досрочно.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConcedeDialog = false
                        onConcede()
                    }
                ) {
                    Text("Сдаться", color = HealthCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConcedeDialog = false }) {
                    Text("Продолжить", color = BurnishedGold)
                }
            }
        )
    }

    // Match Result Dialog
    if (state.phase == BattlePhase.GAME_OVER) {
        val won = state.winner == MatchWinner.PLAYER
        val tutorialStage = state.tutorialStage
        val isTutorial = state.mode == MatchMode.TUTORIAL && tutorialStage != null
        val totalStages = TutorialCatalog.rounds.size
        val hasNextTutorial = isTutorial && won && tutorialStage < totalStages && onNextTutorialStage != null
        AlertDialog(
            onDismissRequest = {},
            containerColor = TavernMahogany,
            titleContentColor = if (won) BurnishedGold else HealthCrimson,
            textContentColor = ParchmentCream,
            title = {
                Text(
                    text = when {
                        isTutorial && won && tutorialStage == totalStages -> "Обучение пройдено!"
                        isTutorial && won -> "Раунд $tutorialStage/$totalStages пройден!"
                        won -> "Победа!"
                        else -> "Поражение"
                    },
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when {
                            isTutorial && won && tutorialStage == totalStages ->
                                "Вы одолели «${state.enemy.nameRu}» и освоили все механики Таверны!"
                            isTutorial && won ->
                                "Отлично! Теперь вы готовы к следующему уроку."
                            isTutorial && !won ->
                                "Не беда! Повторите раунд и используйте кнопку «Подсказка»."
                            won -> "Вы одолели «${state.enemy.nameRu}»!"
                            else -> "«${state.enemy.nameRu}» оказался сильнее в этот раз."
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TavernWoodSurface,
                        border = BorderStroke(1.dp, TavernBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Ходов сыграно: ${state.turnNumber}", style = MaterialTheme.typography.bodyMedium)
                            Text("Нанесено урона: ${state.totalDamageDealt}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Награда: +${state.goldEarned} золота",
                                style = MaterialTheme.typography.titleMedium,
                                color = BurnishedGold
                            )
                        }
                    }
                }
            },
            dismissButton = if (hasNextTutorial || (isTutorial && !won && onNextTutorialStage != null)) {
                {
                    TextButton(
                        onClick = onExitToTavern,
                        modifier = Modifier.testTag("return_to_tavern_button")
                    ) {
                        Text("В таверну", color = ParchmentMuted)
                    }
                }
            } else null,
            confirmButton = {
                when {
                    hasNextTutorial -> Button(
                        onClick = { onNextTutorialStage(tutorialStage + 1) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = TavernObsidian
                        ),
                        modifier = Modifier.testTag("next_tutorial_stage_button")
                    ) {
                        Text("Следующий раунд", fontWeight = FontWeight.Bold)
                    }
                    isTutorial && !won && onNextTutorialStage != null -> Button(
                        onClick = { onNextTutorialStage(tutorialStage) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = TavernObsidian
                        ),
                        modifier = Modifier.testTag("retry_tutorial_stage_button")
                    ) {
                        Text("Повторить раунд", fontWeight = FontWeight.Bold)
                    }
                    else -> Button(
                        onClick = onExitToTavern,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = TavernObsidian
                        ),
                        modifier = Modifier.testTag("return_to_tavern_button")
                    ) {
                        Text("В таверну", fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }
}

@Composable
private fun BoardZoneRow(
    emptyHint: String,
    minions: List<BoardMinion>,
    isPlayerBoard: Boolean,
    arenaTheme: ArenaTheme,
    validTargets: Set<String>,
    selectedAttackerId: String?,
    coordinates: BattleBoardCoordinates,
    dragEnabled: Boolean,
    onMinionDragStart: ((attackerId: String, startLocal: Offset, touchLocal: Offset) -> Unit)? = null,
    onMinionDragMove: ((touchLocal: Offset) -> Unit)? = null,
    onMinionDragEnd: (() -> Unit)? = null,
    onMinionDragCancel: (() -> Unit)? = null,
    onMinionClick: (BoardMinion) -> Unit,
    onMinionLongPress: (BoardMinion) -> Unit,
    onEmptySpaceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tapInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clickable(
                interactionSource = tapInteraction,
                indication = null,
                onClick = onEmptySpaceClick
            )
    ) {
        // 3D perspective arena tabletop tray behind the oval tokens
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = TavernObsidian.copy(alpha = 0.28f),
            border = BorderStroke(1.dp, arenaTheme.accentColor.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 4.dp)
                .graphicsLayer {
                    rotationX = if (isPlayerBoard) 10f else 14f
                    cameraDistance = 14f * density
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.22f),
                                arenaTheme.accentColor.copy(alpha = 0.06f),
                                Color.Black.copy(alpha = 0.28f)
                            )
                        )
                    )
            )
        }

        if (minions.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = emptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentCream.copy(alpha = 0.62f)
                )
            }
        } else {
            // Non-scrolling fit-all row: scales all 1..6 3D ovals to fit comfortably on screen
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val count = minions.size
                val baseW = 80.dp
                val baseH = 98.dp
                val gap = if (count >= 5) 2.dp else 6.dp
                val requiredW = baseW * count + gap * (count - 1).coerceAtLeast(0)
                val ovalScale = if (requiredW > maxWidth) (maxWidth / requiredW).coerceIn(0.58f, 1f) else 1f
                val slotW = baseW * ovalScale
                val slotH = baseH * ovalScale

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    minions.forEach { minion ->
                        val canDragThis = isPlayerBoard && dragEnabled && minion.canAttack && onMinionDragStart != null
                        var minionCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                        Box(
                            modifier = Modifier
                                .size(width = slotW, height = slotH)
                                .onGloballyPositioned {
                                    minionCoords = it
                                    coordinates.minionRects[minion.instanceId] =
                                        it.boundsInRoot().translate(-coordinates.rootOrigin)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .requiredSize(width = baseW, height = baseH)
                                    .graphicsLayer {
                                        scaleX = ovalScale
                                        scaleY = ovalScale
                                    }
                                    .pointerInput(minion.instanceId, canDragThis, minion.attacksRemainingThisTurn) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val pointerId = down.id
                                            var totalDx = 0f
                                            var totalDy = 0f
                                            var dragging = false
                                            var longPressed = false
                                            val longPressDeadline = System.currentTimeMillis() + 380L

                                            while (true) {
                                                val remaining = (longPressDeadline - System.currentTimeMillis()).coerceAtLeast(1L)
                                                val event = if (!dragging && !longPressed) {
                                                    withTimeoutOrNull(remaining) { awaitPointerEvent() }
                                                } else {
                                                    awaitPointerEvent()
                                                }

                                                if (event == null) {
                                                    longPressed = true
                                                    onMinionLongPress(minion)
                                                    continue
                                                }

                                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                                if (!change.pressed) {
                                                    if (longPressed) {
                                                        change.consume()
                                                    } else if (dragging) {
                                                        onMinionDragEnd?.invoke()
                                                    }
                                                    break
                                                }

                                                if (longPressed) {
                                                    change.consume()
                                                    continue
                                                }

                                                val delta = change.positionChange()
                                                totalDx += delta.x
                                                totalDy += delta.y

                                                if (!dragging) {
                                                    if (canDragThis && (abs(totalDx) > 14f || abs(totalDy) > 14f)) {
                                                        dragging = true
                                                        change.consume()
                                                        val touchLocal = minionCoords?.localToRoot(change.position)?.minus(coordinates.rootOrigin)
                                                            ?: return@awaitEachGesture
                                                        val startCenter = coordinates.minionRects[minion.instanceId]?.center ?: touchLocal
                                                        onMinionDragStart?.invoke(minion.instanceId, startCenter, touchLocal)
                                                    } else if (!canDragThis && (abs(totalDx) > 16f || abs(totalDy) > 16f)) {
                                                        break
                                                    }
                                                } else {
                                                    change.consume()
                                                    val touchLocal = minionCoords?.localToRoot(change.position)?.minus(coordinates.rootOrigin)
                                                        ?: continue
                                                    onMinionDragMove?.invoke(touchLocal)
                                                }
                                            }
                                        }
                                    }
                            ) {
                                BoardMinionCardView(
                                    minion = minion,
                                    canAttack = isPlayerBoard && minion.canAttack,
                                    isSelected = minion.instanceId == selectedAttackerId,
                                    isValidTarget = minion.instanceId in validTargets,
                                    onClick = { onMinionClick(minion) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaAtmosphereCanvas(
    arenaTheme: ArenaTheme,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "arena_atmosphere")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arena_particle_drift"
    )
    val seeds = remember {
        listOf(
            0.08f to 0.10f, 0.19f to 0.42f, 0.31f to 0.78f, 0.44f to 0.26f,
            0.57f to 0.62f, 0.69f to 0.15f, 0.81f to 0.51f, 0.92f to 0.85f,
            0.14f to 0.68f, 0.49f to 0.91f, 0.74f to 0.34f, 0.87f to 0.19f,
            0.25f to 0.54f, 0.63f to 0.74f
        )
    }

    Canvas(modifier = modifier) {
        seeds.forEachIndexed { idx, (xFrac, phaseOffset) ->
            val t = (progress + phaseOffset) % 1f
            val primaryColor = if (idx % 3 == 0) arenaTheme.secondaryParticleColor else arenaTheme.particleColor

            when (arenaTheme) {
                ArenaTheme.INFERNAL -> {
                    // Rising glowing magma embers
                    val y = size.height * (1f - t)
                    val drift = kotlin.math.sin((t * 6.28f + idx).toDouble()).toFloat() * 16.dp.toPx()
                    val x = size.width * xFrac + drift
                    val fadeAlpha = (1f - kotlin.math.abs(t - 0.5f) * 2f).coerceIn(0f, 1f) * 0.48f
                    drawCircle(
                        color = primaryColor.copy(alpha = fadeAlpha),
                        radius = (2.2f + (idx % 3)).dp.toPx(),
                        center = Offset(x, y)
                    )
                }
                ArenaTheme.SHADOW -> {
                    // Swirling eerie dark-magic wisps
                    val angle = t * 6.283f + idx
                    val x = size.width * xFrac + kotlin.math.cos(angle.toDouble()).toFloat() * 24.dp.toPx()
                    val y = size.height * ((phaseOffset + t * 0.4f) % 1f) + kotlin.math.sin(angle.toDouble()).toFloat() * 14.dp.toPx()
                    val fadeAlpha = (1f - kotlin.math.abs(t - 0.5f) * 2f).coerceIn(0f, 1f) * 0.44f
                    drawCircle(
                        color = primaryColor.copy(alpha = fadeAlpha * 0.35f),
                        radius = (7f + (idx % 4)).dp.toPx(),
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = fadeAlpha),
                        radius = (2.5f + (idx % 2)).dp.toPx(),
                        center = Offset(x, y)
                    )
                }
                ArenaTheme.ARCANE -> {
                    // Orbiting & drifting elemental mana motes
                    val orbit = t * 6.283f + idx * 0.7f
                    val x = size.width * xFrac + kotlin.math.sin(orbit.toDouble()).toFloat() * 20.dp.toPx()
                    val y = size.height * (0.15f + 0.7f * ((phaseOffset + kotlin.math.cos((orbit * 0.5f).toDouble()).toFloat() * 0.25f).coerceIn(0f, 1f)))
                    val pulse = 0.22f + 0.3f * kotlin.math.abs(kotlin.math.sin(orbit.toDouble())).toFloat()
                    drawCircle(
                        color = primaryColor.copy(alpha = pulse),
                        radius = (2.8f + (idx % 3)).dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

