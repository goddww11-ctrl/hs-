package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomDeck
import com.example.data.PlayerProfile
import com.example.game.model.ArenaTheme
import com.example.game.model.CampaignBoss
import com.example.game.model.CardCatalog
import com.example.game.model.CardDefinition
import com.example.game.model.CardType
import com.example.game.model.DeckArchetype
import com.example.game.model.HeroClass
import com.example.game.model.PresetDeck
import com.example.game.tutorial.TutorialCatalog
import com.example.ui.components.CardArtworkBackdrop
import com.example.ui.components.CardDetailDialog
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ManaCrystalBlue
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ReadyEmerald
import com.example.ui.theme.TavernBorder
import com.example.ui.theme.TavernMahogany
import com.example.ui.theme.TavernObsidian
import com.example.ui.theme.TavernWoodElevated
import com.example.ui.theme.TavernWoodSurface

@Composable
fun TavernPlayTab(
    profile: PlayerProfile?,
    decks: List<CustomDeck>,
    onSelectHero: (HeroClass) -> Unit,
    onSelectPresetDeck: (PresetDeck) -> Unit,
    completedTutorialStages: Set<Int> = emptySet(),
    onStartTutorial: (stageIndex: Int, heroClass: HeroClass) -> Unit = { _, _ -> },
    onStartDuel: (enemyHero: HeroClass, arenaTheme: ArenaTheme) -> Unit,
    onStartCampaign: (boss: CampaignBoss) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeHero = profile?.heroClass ?: HeroClass.WARRIOR
    val heroPresets = remember(activeHero) { CardCatalog.presetDecksFor(activeHero) }
    val activeCustomDeck = decks.firstOrNull { it.id == profile?.selectedDeckId }
    val activePresetDeck = remember(profile?.selectedDeckId, heroPresets) {
        heroPresets.firstOrNull { it.id == profile?.selectedDeckId }
            ?: if (activeCustomDeck == null) heroPresets.firstOrNull() else null
    }
    val activeDeckTitle = activeCustomDeck?.name
        ?: activePresetDeck?.let { "${it.nameRu} (${it.archetype.labelRu})" }
        ?: "Стартовая колода (${activeHero.titleRu})"
    var selectedOpponent by remember { mutableStateOf(HeroClass.MAGE) }
    var selectedArena by remember { mutableStateOf(ArenaTheme.INFERNAL) }
    var showHeroSelector by remember { mutableStateOf(false) }
    var inspectedSignature by remember { mutableStateOf<CardDefinition?>(null) }

    val signatureCard = remember(activeHero) { CardCatalog.signatureCardFor(activeHero) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tutorial Hub Card for Newcomers
            item {
                val rounds = TutorialCatalog.rounds
                val doneCount = completedTutorialStages.count { it in 1..rounds.size }
                val nextStage = (1..rounds.size).firstOrNull { it !in completedTutorialStages } ?: 1
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
                    border = BorderStroke(1.5.dp, ReadyEmerald.copy(alpha = 0.72f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = ReadyEmerald.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, ReadyEmerald)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.School,
                                        contentDescription = "Обучение",
                                        tint = ReadyEmerald,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Обучение для новичков",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ParchmentCream
                                    )
                                    Text(
                                        text = "6 раундов с подсветкой и финальный бой • $doneCount/${rounds.size}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (doneCount == rounds.size) ReadyEmerald else ParchmentMuted
                                    )
                                }
                            }
                            Button(
                                onClick = { onStartTutorial(nextStage, activeHero) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ReadyEmerald,
                                    contentColor = TavernObsidian
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("start_tutorial_button")
                            ) {
                                Text(
                                    text = when {
                                        doneCount == 0 -> "Начать"
                                        doneCount == rounds.size -> "Ещё раз"
                                        else -> "Раунд $nextStage"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Compact 2x3 grid of clickable tutorial rounds
                        rounds.chunked(3).forEach { rowRounds ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowRounds.forEach { round ->
                                    val done = round.stageIndex in completedTutorialStages
                                    val isNext = round.stageIndex == nextStage && !done
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            done -> ReadyEmerald.copy(alpha = 0.16f)
                                            isNext -> BurnishedGold.copy(alpha = 0.16f)
                                            else -> TavernObsidian.copy(alpha = 0.62f)
                                        },
                                        border = BorderStroke(
                                            width = if (isNext || done) 1.2.dp else 1.dp,
                                            color = when {
                                                done -> ReadyEmerald
                                                isNext -> BurnishedGold
                                                else -> TavernBorder
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clickable { onStartTutorial(round.stageIndex, activeHero) }
                                            .testTag("tutorial_stage_${round.stageIndex}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = if (done) "✓ ${round.stageIndex}" else "${round.stageIndex}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = when {
                                                    done -> ReadyEmerald
                                                    isNext -> BurnishedGold
                                                    else -> ParchmentMuted
                                                }
                                            )
                                            Text(
                                                text = round.shortTitleRu,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ParchmentCream,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Header Hero Showcase + Hero Selector Toggle
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
                    border = BorderStroke(1.5.dp, activeHero.accentColor.copy(alpha = 0.75f))
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Crossfade(
                            targetState = activeHero,
                            animationSpec = tween(260),
                            label = "hero_banner_art"
                        ) { hero ->
                            Image(
                                painter = painterResource(id = hero.bannerArtRes),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp),
                                alpha = 0.34f
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            activeHero.accentColor.copy(alpha = 0.22f),
                                            TavernMahogany.copy(alpha = 0.84f),
                                            TavernWoodSurface
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Crossfade(
                                targetState = activeHero,
                                animationSpec = tween(240),
                                label = "hero_header_info"
                            ) { hero ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        modifier = Modifier.size(72.dp),
                                        shape = CircleShape,
                                        border = BorderStroke(2.5.dp, BurnishedGold),
                                        shadowElevation = 6.dp
                                    ) {
                                        Image(
                                            painter = painterResource(id = hero.portraitRes),
                                            contentDescription = hero.heroNameRu,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${hero.titleRu} • ${hero.titleBadgeRu}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BurnishedGold
                                        )
                                        Text(
                                            text = hero.heroNameRu,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = ParchmentCream
                                        )
                                        Text(
                                            text = "Колода: $activeDeckTitle",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ManaCrystalBlue
                                        )
                                    }
                                }
                            }

                        // Passive Ability Card
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = activeHero.accentColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, activeHero.accentColor.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Пассивная способность: ${activeHero.passiveNameRu}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BurnishedGold
                                    )
                                    Text(
                                        text = activeHero.passiveDescRu,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ParchmentCream
                                    )
                                }
                            }
                        }

                        // Active Hero Power
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TavernObsidian.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, TavernBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = ManaCrystalBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Сила героя (${activeHero.heroPowerCost} маны): ${activeHero.heroPowerNameRu}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ManaCrystalBlue
                                    )
                                    Text(
                                        text = activeHero.heroPowerDescRu,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ParchmentMuted
                                    )
                                }
                            }
                        }

                        // Unique Class Signature Card Preview
                        if (signatureCard != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = TavernObsidian.copy(alpha = 0.72f),
                                border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { inspectedSignature = signatureCard }
                                    .testTag("inspect_signature_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = TavernObsidian,
                                        border = BorderStroke(1.dp, BurnishedGold),
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        CardArtworkBackdrop(
                                            card = signatureCard,
                                            glyphFontSize = 12.sp,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Уникальная карта класса • ${signatureCard.manaCost} маны",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BurnishedGold
                                        )
                                        Text(
                                            text = if (signatureCard.type == CardType.MINION) {
                                                "${signatureCard.nameRu} (${signatureCard.attack}/${signatureCard.health})"
                                            } else {
                                                signatureCard.nameRu
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ParchmentCream
                                        )
                                        Text(
                                            text = signatureCard.descriptionRu,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ParchmentMuted
                                        )
                                    }
                                }
                            }
                        }

                        // Switch Hero Class row + Full Comparison Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroClass.entries.forEach { hero ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectHero(hero) }
                                        .testTag("select_hero_${hero.name.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (hero == activeHero) hero.accentColor.copy(alpha = 0.35f) else TavernWoodElevated,
                                    border = BorderStroke(
                                        width = if (hero == activeHero) 2.dp else 1.dp,
                                        color = if (hero == activeHero) BurnishedGold else TavernBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = hero.titleRu,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (hero == activeHero) BurnishedGold else ParchmentCream
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { showHeroSelector = !showHeroSelector },
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toggle_hero_comparison_button")
                        ) {
                            Text(
                                text = if (showHeroSelector) "Скрыть сравнение героев" else "Сравнить всех героев, пассивки и карты",
                                color = BurnishedGold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = showHeroSelector,
                    enter = expandVertically(tween(240)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeroClass.entries.forEach { hero ->
                            HeroSelectionDetailCard(
                                hero = hero,
                                selected = hero == activeHero,
                                onSelect = {
                                    onSelectHero(hero)
                                    showHeroSelector = false
                                },
                                onInspectSignature = { card -> inspectedSignature = card }
                            )
                        }
                    }
                }
            }

            // 3 Ready-Made Unique Archetype Decks for the active hero
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
                    border = BorderStroke(1.dp, activeHero.accentColor.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Готовые колоды: ${activeHero.titleRu}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = BurnishedGold
                                )
                                Text(
                                    text = "3 уникальные сборки • нажмите на карту для подробностей",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentMuted
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.Layers,
                                contentDescription = null,
                                tint = BurnishedGold
                            )
                        }

                        heroPresets.forEach { preset ->
                            val isSelected = activeCustomDeck == null && activePresetDeck?.id == preset.id
                            PresetDeckSelectorCard(
                                preset = preset,
                                selected = isSelected,
                                accentColor = activeHero.accentColor,
                                onSelect = { onSelectPresetDeck(preset) },
                                onInspectKeyCard = { card -> inspectedSignature = card }
                            )
                        }
                    }
                }
            }

            // Quick Duel Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
                    border = BorderStroke(1.dp, TavernBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "Быстрая дуэль",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = BurnishedGold
                                )
                                Text(
                                    text = "Тренировочный бой на 30 HP • +40 золота за победу",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ParchmentMuted
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = BurnishedGold
                            )
                        }

                        Text(
                            text = "Противник:",
                            style = MaterialTheme.typography.labelMedium,
                            color = ParchmentCream
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroClass.entries.forEach { opp ->
                                FilterChip(
                                    selected = selectedOpponent == opp,
                                    onClick = { selectedOpponent = opp },
                                    label = { Text(opp.titleRu) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = opp.accentColor.copy(alpha = 0.4f),
                                        selectedLabelColor = ParchmentCream
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("duel_opp_${opp.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = "3D-арена:",
                            style = MaterialTheme.typography.labelMedium,
                            color = ParchmentCream
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArenaTheme.entries.forEach { arena ->
                                val isSelected = selectedArena == arena
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TavernObsidian,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) arena.accentColor else TavernBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(68.dp)
                                        .clickable { selectedArena = arena }
                                        .testTag("duel_arena_${arena.name.lowercase()}")
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Image(
                                            painter = painterResource(id = arena.boardRes),
                                            contentDescription = arena.titleRu,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                            alpha = if (isSelected) 0.78f else 0.45f
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            TavernObsidian.copy(alpha = 0.1f),
                                                            TavernObsidian.copy(alpha = 0.85f)
                                                        )
                                                    )
                                                )
                                        )
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = arena.titleRu,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) arena.accentColor else ParchmentCream,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { onStartDuel(selectedOpponent, selectedArena) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BurnishedGold,
                                contentColor = TavernObsidian
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_duel_button")
                        ) {
                            Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "В бой!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Campaign Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Кампания: Поход по Тавернам",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BurnishedGold
                    )
                    Text(
                        text = "Одолейте всех 4 боссов с уникальными способностями",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentMuted
                    )
                }
            }

            items(CardCatalog.campaignBosses, key = { it.id }) { boss ->
                val defeated = boss.id in (profile?.defeatedBossIds ?: emptyList())
                CampaignBossCard(
                    boss = boss,
                    defeated = defeated,
                    onChallenge = { onStartCampaign(boss) }
                )
            }
        }
    }

    inspectedSignature?.let { card ->
        CardDetailDialog(
            card = card,
            unlocked = true,
            onDismiss = { inspectedSignature = null }
        )
    }
}

@Composable
private fun PresetDeckSelectorCard(
    preset: PresetDeck,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    onSelect: () -> Unit,
    onInspectKeyCard: (CardDefinition) -> Unit
) {
    val keyCard = remember(preset.keyCardId) { CardCatalog.getById(preset.keyCardId) }
    val badgeColor = when (preset.archetype) {
        DeckArchetype.IMBA -> BurnishedGold
        DeckArchetype.MECHANIC -> ManaCrystalBlue
        DeckArchetype.HERO_POWER -> ReadyEmerald
    }
    val badgeIcon = when (preset.archetype) {
        DeckArchetype.IMBA -> Icons.Filled.WorkspacePremium
        DeckArchetype.MECHANIC -> Icons.Filled.Layers
        DeckArchetype.HERO_POWER -> Icons.Filled.Bolt
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor.copy(alpha = 0.22f) else TavernObsidian.copy(alpha = 0.58f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) BurnishedGold else TavernBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onSelect() }
            .testTag("preset_deck_${preset.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (keyCard != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TavernObsidian,
                    border = BorderStroke(1.2.dp, badgeColor),
                    modifier = Modifier
                        .size(56.dp)
                        .minimumInteractiveComponentSize()
                        .clickable { onInspectKeyCard(keyCard) }
                        .testTag("inspect_preset_key_${preset.id}")
                ) {
                    CardArtworkBackdrop(
                        card = keyCard,
                        glyphFontSize = 11.sp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(alpha = 0.18f),
                        border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = preset.archetype.labelRu,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "${preset.cardIds.size} карт",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentMuted
                    )
                }
                Text(
                    text = preset.nameRu,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) BurnishedGold else ParchmentCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.taglineRu,
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Выбрана",
                    tint = BurnishedGold,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroSelectionDetailCard(
    hero: HeroClass,
    selected: Boolean,
    onSelect: () -> Unit,
    onInspectSignature: (CardDefinition) -> Unit
) {
    val sig = remember(hero) { CardCatalog.signatureCardFor(hero) }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BurnishedGold else hero.accentColor.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    border = BorderStroke(2.dp, BurnishedGold)
                ) {
                    Image(
                        painter = painterResource(id = hero.portraitRes),
                        contentDescription = hero.heroNameRu,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${hero.titleRu} • ${hero.heroNameRu}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ParchmentCream
                    )
                    Text(
                        text = hero.loreRu,
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentMuted
                    )
                }
            }
            Text(
                text = "Пассивная способность «${hero.passiveNameRu}»: ${hero.passiveDescRu}",
                style = MaterialTheme.typography.bodySmall,
                color = BurnishedGold
            )
            Text(
                text = "Сила героя «${hero.heroPowerNameRu}» (${hero.heroPowerCost}): ${hero.heroPowerDescRu}",
                style = MaterialTheme.typography.bodySmall,
                color = ManaCrystalBlue
            )
            if (sig != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TavernObsidian.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, TavernBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onInspectSignature(sig) }
                ) {
                    Text(
                        text = "Уникальная карта: ${sig.glyphSymbol} ${sig.nameRu} (${sig.manaCost} м.) — ${sig.descriptionRu}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentCream,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Button(
                onClick = onSelect,
                enabled = !selected,
                colors = ButtonDefaults.buttonColors(
                    containerColor = hero.accentColor,
                    contentColor = ParchmentCream
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("choose_hero_detail_${hero.name.lowercase()}")
            ) {
                Text(if (selected) "Текущий герой" else "Выбрать: ${hero.titleRu}")
            }
        }
    }
}

@Composable
private fun CampaignBossCard(
    boss: CampaignBoss,
    defeated: Boolean,
    onChallenge: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (defeated) ReadyEmerald.copy(alpha = 0.65f) else boss.heroClass.accentColor.copy(alpha = 0.6f)
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = boss.heroClass.bannerArtRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                alpha = 0.24f
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                boss.heroClass.accentColor.copy(alpha = 0.16f),
                                TavernWoodSurface
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    modifier = Modifier.size(54.dp),
                    shape = CircleShape,
                    border = BorderStroke(2.dp, if (defeated) ReadyEmerald else BurnishedGold)
                ) {
                    Image(
                        painter = painterResource(id = boss.heroClass.portraitRes),
                        contentDescription = boss.nameRu,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = boss.titleRu,
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGold
                    )
                    Text(
                        text = boss.nameRu,
                        style = MaterialTheme.typography.titleLarge,
                        color = ParchmentCream
                    )
                    Text(
                        text = "${boss.maxHp} HP • Сила: ${boss.heroPowerNameRu} (${boss.heroPowerDescRu})",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentMuted
                    )
                }
                if (defeated) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Побеждён",
                        tint = ReadyEmerald,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Text(
                text = "«${boss.introQuoteRu}»",
                style = MaterialTheme.typography.bodySmall,
                color = ParchmentMuted.copy(alpha = 0.9f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BurnishedGold.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+${boss.goldReward} золота",
                            style = MaterialTheme.typography.labelMedium,
                            color = BurnishedGold
                        )
                    }
                }

                Button(
                    onClick = onChallenge,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (defeated) TavernWoodElevated else boss.heroClass.accentColor,
                        contentColor = ParchmentCream
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("challenge_${boss.id}")
                ) {
                    Text(
                        text = if (defeated) "Реванш" else "Сразиться",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        }
    }
}
