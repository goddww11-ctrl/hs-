package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.engine.BattleEngine
import com.example.game.engine.BattlePhase
import com.example.game.engine.BattleState
import com.example.game.engine.MatchWinner
import com.example.game.engine.Side
import com.example.game.engine.TargetingMode
import com.example.ui.components.BoardMinionCardView
import com.example.ui.components.CardDetailDialog
import com.example.ui.components.HandCardView
import com.example.ui.components.HeroPortraitBadge
import com.example.ui.theme.BurnishedGold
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

@Composable
fun BattleScreen(
    state: BattleState,
    onToggleMulligan: (String) -> Unit,
    onConfirmMulligan: () -> Unit,
    onHandCardClick: (com.example.game.engine.HandCard) -> Unit,
    onPlayerMinionClick: (com.example.game.engine.BoardMinion) -> Unit,
    onEnemyMinionClick: (com.example.game.engine.BoardMinion) -> Unit,
    onPlayerHeroClick: () -> Unit,
    onEnemyHeroClick: () -> Unit,
    onHeroPowerClick: () -> Unit,
    onCancelTargeting: () -> Unit,
    onEndTurn: () -> Unit,
    onConcede: () -> Unit,
    onDismissInspect: () -> Unit,
    onExitToTavern: () -> Unit
) {
    var showLogDialog by remember { mutableStateOf(false) }
    var showConcedeDialog by remember { mutableStateOf(false) }
    var showPassiveDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (state.phase == BattlePhase.GAME_OVER) {
            onExitToTavern()
        } else if (state.targetingMode != null) {
            onCancelTargeting()
        } else {
            showConcedeDialog = true
        }
    }

    val validTargets = remember(state) {
        BattleEngine.validTargetsFor(state, state.targetingMode)
    }

    val hasAnyPlayableAction = remember(state) {
        state.phase == BattlePhase.PLAYER_TURN && (
            state.player.hand.any { BattleEngine.canPlayCard(state, Side.PLAYER, it) } ||
                state.player.board.any { it.canAttack } ||
                state.player.canHeroAttack ||
                (!state.player.usedHeroPowerThisTurn && state.player.mana >= state.player.heroPowerCost)
            )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TavernObsidian)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_tavern_board),
            contentDescription = "Игровой стол таверны",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = 0.48f
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            TavernObsidian.copy(alpha = 0.78f),
                            TavernMahogany.copy(alpha = 0.56f),
                            TavernObsidian.copy(alpha = 0.88f)
                        )
                    )
                )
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
                        modifier = Modifier.testTag("enemy_hero_portrait"),
                        onClick = onEnemyHeroClick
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

                Row {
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

            // === ENEMY BOARD ===
            BoardZoneRow(
                emptyHint = "Стол противника пуст",
                minions = state.enemy.board,
                isPlayerBoard = false,
                validTargets = validTargets,
                selectedAttackerId = null,
                onMinionClick = onEnemyMinionClick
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
                    color = TavernMahogany.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, TavernBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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

                        if (state.targetingMode != null) {
                            OutlinedButton(
                                onClick = onCancelTargeting,
                                border = BorderStroke(1.dp, HealthCrimson),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("cancel_targeting_button")
                            ) {
                                Text("Отмена", color = HealthCrimson, style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            Button(
                                onClick = onEndTurn,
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
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("end_turn_button")
                            ) {
                                Text(
                                    text = if (state.phase == BattlePhase.AI_THINKING) "Ждите..." else "Конец хода",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // === PLAYER BOARD ===
            BoardZoneRow(
                emptyHint = "Разыграйте существ из руки",
                minions = state.player.board,
                isPlayerBoard = true,
                validTargets = validTargets,
                selectedAttackerId = (state.targetingMode as? TargetingMode.MinionAttack)?.attackerInstanceId,
                onMinionClick = onPlayerMinionClick
            )

            // === PLAYER HUD ===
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
                        heroState = state.player,
                        isTargetable = BattleState.HERO_TARGET_PLAYER in validTargets,
                        isSelectedAttacker = state.targetingMode is TargetingMode.HeroAttack,
                        modifier = Modifier.testTag("player_hero_portrait"),
                        onClick = onPlayerHeroClick
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = state.player.heroClass.titleRu,
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentCream
                        )
                        // Mana crystals row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "${state.player.mana}/${state.player.maxMana}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ManaCrystalBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            repeat(state.player.maxMana) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(
                                            color = if (idx < state.player.mana) ManaCrystalBlue else ManaCrystalDark,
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

                // Passive badge + Hero Power button
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TavernWoodElevated,
                        border = BorderStroke(1.dp, state.player.heroClass.accentColor),
                        modifier = Modifier
                            .clickable { showPassiveDialog = true }
                            .testTag("passive_ability_badge")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = "Пассивная способность",
                                tint = BurnishedGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Пассив",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentCream
                            )
                        }
                    }

                    val heroPowerReady = state.phase == BattlePhase.PLAYER_TURN &&
                        !state.player.usedHeroPowerThisTurn &&
                        state.player.mana >= state.player.heroPowerCost
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (heroPowerReady) state.player.heroClass.accentColor.copy(alpha = 0.4f) else TavernWoodSurface,
                        border = BorderStroke(
                            width = if (heroPowerReady) 2.dp else 1.dp,
                            color = if (state.targetingMode is TargetingMode.HeroPowerTarget) BurnishedGold else if (heroPowerReady) ReadyEmerald else TavernBorder
                        ),
                        modifier = Modifier
                            .clickable(enabled = heroPowerReady || state.targetingMode is TargetingMode.HeroPowerTarget) {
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

            // === PLAYER HAND ===
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(state.player.hand, key = { it.instanceId }) { handCard ->
                    val playable = state.phase == BattlePhase.PLAYER_TURN &&
                        BattleEngine.canPlayCard(state, Side.PLAYER, handCard)
                    val selected = (state.targetingMode as? TargetingMode.SpellCast)?.handCard?.instanceId == handCard.instanceId
                    val effectiveCost = BattleEngine.effectiveManaCost(state, Side.PLAYER, handCard.definition)
                    HandCardView(
                        card = handCard.definition,
                        playable = playable,
                        selected = selected,
                        effectiveManaCost = effectiveCost,
                        modifier = Modifier.testTag("hand_card_${handCard.definition.id}"),
                        onClick = { onHandCardClick(handCard) }
                    )
                }
            }
        }

        // === MULLIGAN OVERLAY ===
        if (state.phase == BattlePhase.MULLIGAN) {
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
                        text = "Нажмите на карты, которые хотите заменить перед первым ходом",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentMuted,
                        textAlign = TextAlign.Center
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                    ) {
                        items(state.player.hand, key = { it.instanceId }) { handCard ->
                            val markedForSwap = handCard.instanceId in state.mulliganSelectedIds
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HandCardView(
                                    card = handCard.definition,
                                    playable = !markedForSwap,
                                    selected = markedForSwap,
                                    onClick = { onToggleMulligan(handCard.instanceId) }
                                )
                                Text(
                                    text = if (markedForSwap) "Заменить" else "Оставить",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (markedForSwap) HealthCrimson else ReadyEmerald
                                )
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

    // Card Inspection Dialog
    state.inspectedCard?.let { card ->
        CardDetailDialog(
            card = card,
            unlocked = true,
            onDismiss = onDismissInspect
        )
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
        AlertDialog(
            onDismissRequest = {},
            containerColor = TavernMahogany,
            titleContentColor = if (won) BurnishedGold else HealthCrimson,
            textContentColor = ParchmentCream,
            title = {
                Text(
                    text = if (won) "Победа!" else "Поражение",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (won) {
                            "Вы одолели «${state.enemy.nameRu}»!"
                        } else {
                            "«${state.enemy.nameRu}» оказался сильнее в этот раз."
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
            confirmButton = {
                Button(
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
        )
    }
}

@Composable
private fun BoardZoneRow(
    emptyHint: String,
    minions: List<com.example.game.engine.BoardMinion>,
    isPlayerBoard: Boolean,
    validTargets: Set<String>,
    selectedAttackerId: String?,
    onMinionClick: (com.example.game.engine.BoardMinion) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TavernObsidian.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, TavernBorder.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
    ) {
        if (minions.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = emptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentMuted.copy(alpha = 0.65f)
                )
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                items(minions, key = { it.instanceId }) { minion ->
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
