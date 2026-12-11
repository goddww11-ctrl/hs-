package com.example.ui.screens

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CustomDeck
import com.example.data.PlayerProfile
import com.example.game.model.CampaignBoss
import com.example.game.model.CardCatalog
import com.example.game.model.CardDefinition
import com.example.game.model.CardType
import com.example.game.model.HeroClass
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
    onStartDuel: (enemyHero: HeroClass) -> Unit,
    onStartCampaign: (boss: CampaignBoss) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeHero = profile?.heroClass ?: HeroClass.WARRIOR
    val activeCustomDeck = decks.firstOrNull { it.id == profile?.selectedDeckId }
    val activeDeckTitle = activeCustomDeck?.name ?: "Стартовая колода (${activeHero.titleRu})"
    var selectedOpponent by remember { mutableStateOf(HeroClass.MAGE) }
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
            // Header Hero Showcase + Hero Selector Toggle
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
                    border = BorderStroke(1.5.dp, activeHero.accentColor.copy(alpha = 0.75f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        activeHero.accentColor.copy(alpha = 0.28f),
                                        TavernMahogany
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                modifier = Modifier.size(72.dp),
                                shape = CircleShape,
                                border = BorderStroke(2.5.dp, BurnishedGold)
                            ) {
                                Image(
                                    painter = painterResource(id = activeHero.portraitRes),
                                    contentDescription = activeHero.heroNameRu,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${activeHero.titleRu} • ${activeHero.titleBadgeRu}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BurnishedGold
                                )
                                Text(
                                    text = activeHero.heroNameRu,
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
                                        color = activeHero.accentColor.copy(alpha = 0.25f),
                                        border = BorderStroke(1.dp, BurnishedGold),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = signatureCard.glyphSymbol, fontSize = 22.sp)
                                        }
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

            if (showHeroSelector) {
                items(HeroClass.entries, key = { "hero_detail_${it.name}" }) { hero ->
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

                        Button(
                            onClick = { onStartDuel(selectedOpponent) },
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
