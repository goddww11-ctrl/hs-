package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.BoardMinion
import com.example.game.engine.HeroCombatState
import com.example.game.model.CardDefinition
import com.example.game.model.CardType
import com.example.game.model.Keyword
import com.example.ui.theme.ArmorSteel
import com.example.ui.theme.AttackAmber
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

@Composable
fun HandCardView(
    card: CardDefinition,
    playable: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    effectiveManaCost: Int = card.manaCost,
    onClick: () -> Unit
) {
    val accent = card.heroClass?.accentColor ?: BurnishedGold
    val isDiscounted = effectiveManaCost < card.manaCost
    val borderColor = when {
        selected -> BurnishedGold
        playable -> ReadyEmerald
        else -> TavernBorder
    }
    val borderWidth = if (selected || playable) 2.2.dp else 1.dp

    Box(
        modifier = modifier
            .width(96.dp)
            .height(138.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(14.dp),
            color = TavernWoodSurface,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = if (playable) 8.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.24f),
                                TavernMahogany,
                                TavernObsidian
                            )
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Card Emblem Box
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TavernObsidian.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, card.rarity.color.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = card.glyphSymbol,
                            fontSize = 22.sp
                        )
                    }
                }

                Text(
                    text = card.nameRu,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentCream,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 12.sp
                )

                Text(
                    text = card.descriptionRu,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.5.sp, lineHeight = 10.sp),
                    color = ParchmentMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Mana Gem (Top-Left)
        StatPillBadge(
            value = effectiveManaCost.toString(),
            containerColor = if (isDiscounted) ReadyEmerald else ManaCrystalBlue,
            contentColor = TavernObsidian,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(4.dp)
        )

        // Rarity Gem (Top-Right)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(7.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(card.rarity.color)
        )

        if (card.type == CardType.MINION) {
            StatPillBadge(
                value = card.attack.toString(),
                containerColor = AttackAmber,
                contentColor = TavernObsidian,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
            )
            StatPillBadge(
                value = card.health.toString(),
                containerColor = HealthCrimson,
                contentColor = ParchmentCream,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
            )
        } else {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = ManaCrystalDark,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
            ) {
                Text(
                    text = "Заклинание",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = ManaCrystalBlue,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
fun BoardMinionCardView(
    minion: BoardMinion,
    canAttack: Boolean,
    isSelected: Boolean,
    isValidTarget: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val hasTaunt = Keyword.TAUNT in minion.keywords
    val hasDivineShield = Keyword.DIVINE_SHIELD in minion.keywords
    val borderColor = when {
        isValidTarget -> HealthCrimson
        isSelected -> BurnishedGold
        canAttack -> ReadyEmerald
        hasTaunt -> BurnishedGold.copy(alpha = 0.8f)
        else -> TavernBorder
    }

    Box(
        modifier = modifier
            .width(74.dp)
            .height(92.dp)
            .clip(if (hasTaunt) RoundedCornerShape(16.dp) else RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = if (hasTaunt) RoundedCornerShape(16.dp) else RoundedCornerShape(12.dp),
            color = if (minion.frozen) ManaCrystalDark else TavernWoodElevated,
            border = BorderStroke(if (isSelected || canAttack || isValidTarget) 2.5.dp else 1.5.dp, borderColor),
            shadowElevation = if (canAttack || isSelected) 8.dp else 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (hasDivineShield) {
                                listOf(BurnishedGold.copy(alpha = 0.25f), TavernWoodSurface)
                            } else {
                                listOf(TavernWoodElevated, TavernMahogany)
                            }
                        )
                    )
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top keyword indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasTaunt) {
                        Text("🛡", fontSize = 10.sp)
                    }
                    if (hasDivineShield) {
                        Text("✨", fontSize = 10.sp)
                    }
                    if (minion.frozen) {
                        Text("❄", fontSize = 10.sp)
                    }
                    if (Keyword.LIFESTEAL in minion.keywords) {
                        Text("🩸", fontSize = 10.sp)
                    }
                    if (Keyword.POISONOUS in minion.keywords) {
                        Text("☠", fontSize = 10.sp)
                    }
                    if (Keyword.SPELL_DAMAGE in minion.keywords) {
                        Text("✦", fontSize = 10.sp, color = ManaCrystalBlue)
                    }
                }

                Text(
                    text = minion.definition.glyphSymbol,
                    fontSize = 22.sp
                )

                Text(
                    text = minion.definition.nameRu,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = if (minion.frozen) FrostCyan else ParchmentCream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        StatPillBadge(
            value = minion.attack.toString(),
            containerColor = AttackAmber,
            contentColor = TavernObsidian,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(3.dp)
        )

        val hpColor = if (minion.currentHealth < minion.maxHealth) Color(0xFFDC2626) else HealthCrimson
        StatPillBadge(
            value = minion.currentHealth.toString(),
            containerColor = hpColor,
            contentColor = ParchmentCream,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(3.dp)
        )
    }
}

@Composable
fun HeroPortraitBadge(
    heroState: HeroCombatState,
    isTargetable: Boolean,
    isSelectedAttacker: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val borderColor = when {
        isTargetable -> HealthCrimson
        isSelectedAttacker -> BurnishedGold
        heroState.canHeroAttack -> ReadyEmerald
        else -> BurnishedGold.copy(alpha = 0.65f)
    }

    Box(
        modifier = modifier
            .size(64.dp)
            .clickable(onClick = onClick)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            border = BorderStroke(if (isTargetable || heroState.canHeroAttack) 3.dp else 2.dp, borderColor),
            color = TavernMahogany,
            shadowElevation = 6.dp
        ) {
            Image(
                painter = painterResource(id = heroState.heroClass.portraitRes),
                contentDescription = heroState.nameRu,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }

        // HP Badge bottom-right
        StatPillBadge(
            value = heroState.hp.toString(),
            containerColor = HealthCrimson,
            contentColor = ParchmentCream,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 4.dp, y = 4.dp)
        )

        // Armor Badge top-right if > 0
        if (heroState.armor > 0) {
            StatPillBadge(
                value = heroState.armor.toString(),
                containerColor = ArmorSteel,
                contentColor = TavernObsidian,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-2).dp)
            )
        }

        // Hero Attack Badge bottom-left if > 0
        if (heroState.attackThisTurn > 0) {
            StatPillBadge(
                value = heroState.attackThisTurn.toString(),
                containerColor = AttackAmber,
                contentColor = TavernObsidian,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-4).dp, y = 4.dp)
            )
        }
    }
}

@Composable
fun StatPillBadge(
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(22.dp),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, TavernObsidian.copy(alpha = 0.8f)),
        shadowElevation = 3.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                fontWeight = FontWeight.ExtraBold,
                color = contentColor
            )
        }
    }
}

@Composable
fun CollectionCardTile(
    card: CardDefinition,
    unlocked: Boolean,
    countInDeck: Int? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = card.heroClass?.accentColor ?: BurnishedGold
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .alpha(if (unlocked) 1f else 0.72f),
        shape = RoundedCornerShape(14.dp),
        color = TavernWoodSurface,
        border = BorderStroke(
            width = if (countInDeck != null && countInDeck > 0) 2.dp else 1.dp,
            color = if (countInDeck != null && countInDeck > 0) BurnishedGold else TavernBorder
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.2f), TavernMahogany)
                    )
                )
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatPillBadge(
                    value = card.manaCost.toString(),
                    containerColor = ManaCrystalBlue,
                    contentColor = TavernObsidian
                )
                if (!unlocked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Заблокировано",
                        tint = BurnishedGold,
                        modifier = Modifier.size(16.dp)
                    )
                } else if (countInDeck != null && countInDeck > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BurnishedGold
                    ) {
                        Text(
                            text = "x$countInDeck",
                            style = MaterialTheme.typography.labelSmall,
                            color = TavernObsidian,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(card.rarity.color)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TavernObsidian.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = card.glyphSymbol, fontSize = 24.sp)
            }

            Text(
                text = card.nameRu,
                style = MaterialTheme.typography.labelMedium,
                color = ParchmentCream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = card.descriptionRu,
                style = MaterialTheme.typography.bodySmall,
                color = ParchmentMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (card.isSignature) "★ Только ${card.heroClass?.titleRu}" else card.heroClass?.titleRu ?: "Общая",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (card.isSignature) BurnishedGold else accent
                )
                if (card.type == CardType.MINION) {
                    Text(
                        text = "${card.attack} / ${card.health}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BurnishedGold
                    )
                } else {
                    Text(
                        text = "Заклинание",
                        style = MaterialTheme.typography.labelSmall,
                        color = ManaCrystalBlue
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardDetailDialog(
    card: CardDefinition,
    unlocked: Boolean = true,
    playerGold: Long = 0L,
    onCraft: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TavernMahogany,
        titleContentColor = BurnishedGold,
        textContentColor = ParchmentCream,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPillBadge(
                    value = card.manaCost.toString(),
                    containerColor = ManaCrystalBlue,
                    contentColor = TavernObsidian
                )
                Text(
                    text = card.nameRu,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = TavernObsidian,
                    border = BorderStroke(1.5.dp, card.rarity.color)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = card.glyphSymbol, fontSize = 40.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (card.isSignature) {
                            "Уникальная • Только ${card.heroClass?.titleRu}"
                        } else {
                            "${card.rarity.titleRu} • ${card.heroClass?.titleRu ?: "Нейтральная"}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (card.isSignature) BurnishedGold else card.rarity.color
                    )
                    if (card.type == CardType.MINION) {
                        Text(
                            text = "Атака ${card.attack}  •  Здоровье ${card.health}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BurnishedGold
                        )
                    } else {
                        Text(
                            text = "Заклинание",
                            style = MaterialTheme.typography.labelMedium,
                            color = ManaCrystalBlue
                        )
                    }
                }

                if (card.keywords.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        card.keywords.forEach { kw ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TavernWoodElevated,
                                border = BorderStroke(1.dp, TavernBorder)
                            ) {
                                Text(
                                    text = kw.titleRu,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = card.descriptionRu,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParchmentCream
                )

                if (!unlocked && onCraft != null) {
                    val canAfford = playerGold >= card.rarity.craftCost
                    Button(
                        onClick = {
                            onCraft()
                            onDismiss()
                        },
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = TavernObsidian
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("craft_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (canAfford) "Создать за ${card.rarity.craftCost} золота" else "Нужно ${card.rarity.craftCost} золота",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть", color = BurnishedGold)
            }
        }
    )
}
