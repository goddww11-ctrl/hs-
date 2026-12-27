package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CustomDeck
import com.example.data.PlayerProfile
import com.example.game.model.CardCatalog
import com.example.game.model.CardDefinition
import com.example.game.model.CardRarity
import com.example.game.model.HeroClass
import com.example.ui.components.CardDetailDialog
import com.example.ui.components.CollectionCardTile
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.ManaCrystalBlue
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ReadyEmerald
import com.example.ui.theme.TavernBorder
import com.example.ui.theme.TavernMahogany
import com.example.ui.theme.TavernObsidian
import com.example.ui.theme.TavernWoodElevated
import com.example.ui.theme.TavernWoodSurface

private enum class CollectionFilter(val label: String) {
    ALL("Все"),
    WARRIOR("Воин"),
    MAGE("Маг"),
    WARLOCK("Чернокнижник"),
    NEUTRAL("Общие")
}

@Composable
fun DeckBuilderTab(
    profile: PlayerProfile?,
    decks: List<CustomDeck>,
    onSelectDeck: (CustomDeck) -> Unit,
    onSaveDeck: (deckId: String?, name: String, heroClass: HeroClass, cardIds: List<String>) -> Unit,
    onDeleteDeck: (CustomDeck) -> Unit,
    onCraftCard: (CardDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingDeck by remember { mutableStateOf<CustomDeck?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var inspectedCard by remember { mutableStateOf<CardDefinition?>(null) }
    var filter by remember { mutableStateOf(CollectionFilter.ALL) }

    val unlockedIds = (profile?.unlockedCardIds ?: CardCatalog.starterUnlockedIds()).toSet()
    val playerGold = profile?.gold ?: 0L

    if (isCreatingNew || editingDeck != null) {
        DeckEditorView(
            initialDeck = editingDeck,
            unlockedIds = unlockedIds,
            onSave = { id, name, hero, cardIds ->
                onSaveDeck(id, name, hero, cardIds)
                isCreatingNew = false
                editingDeck = null
            },
            onCancel = {
                isCreatingNew = false
                editingDeck = null
            },
            modifier = modifier
        )
        return
    }

    val filteredCards = remember(filter) {
        CardCatalog.collectibleCards.filter { card ->
            when (filter) {
                CollectionFilter.ALL -> true
                CollectionFilter.WARRIOR -> card.heroClass == HeroClass.WARRIOR
                CollectionFilter.MAGE -> card.heroClass == HeroClass.MAGE
                CollectionFilter.WARLOCK -> card.heroClass == HeroClass.WARLOCK
                CollectionFilter.NEUTRAL -> card.heroClass == null
            }
        }.sortedBy { it.manaCost }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Мои колоды",
                        style = MaterialTheme.typography.headlineSmall,
                        color = BurnishedGold
                    )
                    Text(
                        text = "Создавайте свои колоды до 20 карт",
                        style = MaterialTheme.typography.bodySmall,
                        color = ParchmentMuted
                    )
                }
                Button(
                    onClick = { isCreatingNew = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurnishedGold,
                        contentColor = TavernObsidian
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("new_deck_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Создать", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (decks.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
                    border = BorderStroke(1.dp, TavernBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "У вас пока нет своих колод — сейчас используется стартовая колода героя. Нажмите «Создать», чтобы собрать уникальную!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentMuted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(decks, key = { it.id }) { deck ->
                        val isActive = profile?.selectedDeckId == deck.id
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = TavernWoodSurface),
                            border = BorderStroke(
                                width = if (isActive) 2.dp else 1.dp,
                                color = if (isActive) BurnishedGold else TavernBorder
                            ),
                            modifier = Modifier.width(220.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = deck.hero.titleRu,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = deck.hero.accentColor
                                    )
                                    Text(
                                        text = "${deck.cardIds.size}/20",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ManaCrystalBlue
                                    )
                                }
                                Text(
                                    text = deck.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ParchmentCream,
                                    maxLines = 1
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { onSelectDeck(deck) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        border = BorderStroke(1.dp, if (isActive) ReadyEmerald else BurnishedGold),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        if (isActive) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = ReadyEmerald, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = if (isActive) "Активна" else "Выбрать",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isActive) ReadyEmerald else BurnishedGold
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { editingDeck = deck },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Редактировать", tint = ParchmentMuted, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeleteDeck(deck) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Удалить", tint = HealthCrimson, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Коллекция и создание карт (${unlockedIds.size}/${CardCatalog.collectibleCards.size})",
                style = MaterialTheme.typography.titleMedium,
                color = ParchmentCream
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(CollectionFilter.entries) { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BurnishedGold,
                            selectedLabelColor = TavernObsidian
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredCards, key = { it.id }) { card ->
                    val unlocked = card.id in unlockedIds
                    CollectionCardTile(
                        card = card,
                        unlocked = unlocked,
                        onClick = { inspectedCard = card }
                    )
                }
            }
        }
    }

    inspectedCard?.let { card ->
        CardDetailDialog(
            card = card,
            unlocked = card.id in unlockedIds,
            playerGold = playerGold,
            onCraft = { onCraftCard(card) },
            onDismiss = { inspectedCard = null }
        )
    }
}

@Composable
private fun DeckEditorView(
    initialDeck: CustomDeck?,
    unlockedIds: Set<String>,
    onSave: (deckId: String?, name: String, heroClass: HeroClass, cardIds: List<String>) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onCancel() }

    var deckName by remember { mutableStateOf(initialDeck?.name ?: "Моя колода") }
    var selectedHero by remember { mutableStateOf(initialDeck?.hero ?: HeroClass.WARRIOR) }
    val deckCards = remember {
        mutableStateListOf<String>().apply {
            if (initialDeck != null) addAll(initialDeck.cardIds)
            else addAll(CardCatalog.starterDeckFor(HeroClass.WARRIOR).take(12))
        }
    }

    val availableCards = remember(selectedHero, unlockedIds) {
        CardCatalog.collectibleCards.filter {
            (it.heroClass == null || it.heroClass == selectedHero) && it.id in unlockedIds
        }.sortedBy { it.manaCost }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = BurnishedGold)
                        }
                        Text(
                            text = if (initialDeck == null) "Новая колода" else "Редактор колоды",
                            style = MaterialTheme.typography.headlineSmall,
                            color = BurnishedGold
                        )
                    }
                    Text(
                        text = "${deckCards.size}/20 карт",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (deckCards.size == 20) ReadyEmerald else ManaCrystalBlue
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = deckName,
                    onValueChange = { if (it.length <= 40) deckName = it },
                    label = { Text("Название колоды") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BurnishedGold,
                        unfocusedBorderColor = TavernBorder,
                        focusedLabelColor = BurnishedGold,
                        focusedTextColor = ParchmentCream,
                        unfocusedTextColor = ParchmentCream
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deck_name_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroClass.entries.forEach { hero ->
                        FilterChip(
                            selected = selectedHero == hero,
                            onClick = {
                                if (selectedHero != hero) {
                                    selectedHero = hero
                                    // Remove cards belonging to another class
                                    deckCards.removeAll { id ->
                                        val c = CardCatalog.getById(id)
                                        c?.heroClass != null && c.heroClass != hero
                                    }
                                }
                            },
                            label = { Text(hero.titleRu) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = hero.accentColor.copy(alpha = 0.45f),
                                selectedLabelColor = ParchmentCream
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Mana Curve Chart
            item {
                ManaCurveCard(cardIds = deckCards)
            }

            item {
                Text(
                    text = "Нажмите на карту, чтобы добавить (до 2 копий, 1 для легенд):",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentMuted
                )
            }

            items(availableCards.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { card ->
                        val count = deckCards.count { it == card.id }
                        val maxCopies = if (card.rarity == CardRarity.LEGENDARY) 1 else 2
                        Box(modifier = Modifier.weight(1f)) {
                            CollectionCardTile(
                                card = card,
                                unlocked = true,
                                countInDeck = count,
                                onClick = {
                                    if (count >= maxCopies || deckCards.size >= 20) {
                                        if (count > 0) deckCards.remove(card.id)
                                    } else {
                                        deckCards.add(card.id)
                                    }
                                }
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            deckCards.clear()
                            deckCards.addAll(CardCatalog.starterDeckFor(selectedHero).filter { it in unlockedIds }.take(20))
                        },
                        border = BorderStroke(1.dp, TavernBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Автоподбор", color = ParchmentCream)
                    }
                    Button(
                        onClick = {
                            if (deckName.isNotBlank() && deckCards.isNotEmpty()) {
                                onSave(initialDeck?.id, deckName, selectedHero, deckCards.toList())
                            }
                        },
                        enabled = deckName.isNotBlank() && deckCards.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = TavernObsidian
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_deck_button")
                    ) {
                        Text("Сохранить", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManaCurveCard(cardIds: List<String>) {
    val buckets = remember(cardIds.toList()) {
        val counts = IntArray(8)
        cardIds.mapNotNull { CardCatalog.getById(it) }.forEach { c ->
            val idx = c.manaCost.coerceIn(0, 7)
            counts[idx]++
        }
        counts
    }
    val maxCount = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TavernMahogany,
        border = BorderStroke(1.dp, TavernBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Кривая маны",
                style = MaterialTheme.typography.labelMedium,
                color = ManaCrystalBlue
            )
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                val barCount = 8
                val gap = 10.dp.toPx()
                val barWidth = (size.width - gap * (barCount - 1)) / barCount
                for (i in 0 until barCount) {
                    val ratio = buckets[i].toFloat() / maxCount.toFloat()
                    val barHeight = (size.height * ratio).coerceAtLeast(if (buckets[i] > 0) 6.dp.toPx() else 2.dp.toPx())
                    val left = i * (barWidth + gap)
                    drawRoundRect(
                        color = if (buckets[i] > 0) ManaCrystalBlue else TavernWoodElevated,
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("0", "1", "2", "3", "4", "5", "6", "7+").forEachIndexed { idx, label ->
                    Text(
                        text = "$label (${buckets[idx]})",
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentMuted
                    )
                }
            }
        }
    }
}
