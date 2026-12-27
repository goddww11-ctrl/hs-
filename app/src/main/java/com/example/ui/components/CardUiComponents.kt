package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.roundToInt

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
    val pulseAlpha = rememberPulseAlpha(active = playable || selected, minAlpha = 0.55f, maxAlpha = 1f)

    val entryScale = remember { Animatable(0.82f) }
    LaunchedEffect(Unit) {
        entryScale.animateTo(
            1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        )
    }

    val liftY by animateDpAsState(
        targetValue = when {
            selected -> (-10).dp
            playable -> (-3).dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "hand_lift"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "hand_scale"
    )

    val borderColor = when {
        selected -> BurnishedGold.copy(alpha = pulseAlpha)
        playable -> ReadyEmerald.copy(alpha = pulseAlpha)
        else -> TavernBorder
    }
    val borderWidth = if (selected || playable) 2.2.dp else 1.dp

    Box(
        modifier = modifier
            .offset(y = liftY)
            .graphicsLayer {
                val combinedScale = entryScale.value * cardScale
                scaleX = combinedScale
                scaleY = combinedScale
            }
            .width(98.dp)
            .height(140.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(14.dp),
            color = TavernWoodSurface,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = if (selected) 12.dp else if (playable) 8.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.28f),
                                TavernMahogany,
                                TavernObsidian
                            )
                        )
                    )
                    .padding(horizontal = 5.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Illustrated Portrait Frame
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = TavernObsidian,
                    border = BorderStroke(1.dp, card.rarity.color.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    CardArtworkBackdrop(
                        card = card,
                        glyphFontSize = 12.sp,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    text = card.nameRu,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentCream,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 11.5.sp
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
    val pulseAlpha = rememberPulseAlpha(
        active = canAttack || isSelected || isValidTarget,
        minAlpha = 0.52f,
        maxAlpha = 1f,
        durationMillis = 750
    )

    val summonAnim = remember { Animatable(0.62f) }
    LaunchedEffect(Unit) {
        summonAnim.animateTo(
            1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        )
    }

    val stateScale by animateFloatAsState(
        targetValue = when {
            isSelected -> 1.12f
            isValidTarget -> 1.05f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "minion_scale"
    )
    val tiltX by animateFloatAsState(
        targetValue = when {
            isSelected -> 4f
            isValidTarget -> 10f
            else -> 22f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "minion_3d_tilt"
    )
    val liftY by animateDpAsState(
        targetValue = if (isSelected) (-6).dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "minion_lift"
    )

    val hitReaction = rememberCombatHitReaction(minion.currentHealth)
    val flashOverlay by animateColorAsState(
        targetValue = hitReaction.flashColor,
        animationSpec = tween(160),
        label = "minion_hit_flash"
    )

    val borderColor = when {
        isValidTarget -> HealthCrimson.copy(alpha = pulseAlpha)
        isSelected -> BurnishedGold.copy(alpha = pulseAlpha)
        canAttack -> ReadyEmerald.copy(alpha = pulseAlpha)
        hasTaunt -> BurnishedGold.copy(alpha = 0.9f)
        else -> Color(0xFFB48C48)
    }

    Box(
        modifier = modifier
            .offset(y = liftY)
            .offset { IntOffset(hitReaction.shakeOffsetPx.roundToInt(), 0) }
            .graphicsLayer {
                val combinedScale = summonAnim.value * stateScale
                scaleX = combinedScale
                scaleY = combinedScale
                alpha = summonAnim.value.coerceIn(0f, 1f)
                rotationX = tiltX
                cameraDistance = 12f * density
            }
            .width(80.dp)
            .height(98.dp),
        contentAlignment = Alignment.Center
    ) {
        // 3D cast drop shadow underneath the oval resting on the table
        Box(
            modifier = Modifier
                .width(74.dp)
                .height(86.dp)
                .offset(y = 6.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = if (isSelected) 0.45f else 0.68f))
        )

        // Outer 3D Oval Medallion
        Surface(
            modifier = Modifier
                .width(74.dp)
                .height(92.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick),
            shape = CircleShape,
            color = if (minion.frozen) ManaCrystalDark else TavernWoodElevated,
            border = BorderStroke(
                width = when {
                    isSelected || isValidTarget || canAttack -> 3.dp
                    hasTaunt -> 3.2.dp
                    else -> 2.dp
                },
                color = borderColor
            ),
            shadowElevation = if (canAttack || isSelected) 12.dp else 6.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Minion illustration cropped inside the 3D oval
                CardArtworkBackdrop(
                    card = minion.definition,
                    showCornerGlyph = false,
                    tintColor = when {
                        minion.frozen -> FrostCyan.copy(alpha = 0.30f)
                        hasDivineShield -> BurnishedGold.copy(alpha = 0.18f)
                        else -> Color.Transparent
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // 3D curved metallic rim highlight + top dome sheen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (hasDivineShield) 0.24f else 0.12f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.48f)
                                )
                            )
                        )
                )

                if (flashOverlay != Color.Transparent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(flashOverlay)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 5.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top keyword pills inside oval arc
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasTaunt) Text("🛡", fontSize = 10.sp)
                        if (hasDivineShield) Text("✨", fontSize = 10.sp)
                        if (minion.frozen) Text("❄", fontSize = 10.sp)
                        if (Keyword.LIFESTEAL in minion.keywords) Text("🩸", fontSize = 10.sp)
                        if (Keyword.POISONOUS in minion.keywords) Text("☠", fontSize = 10.sp)
                        if (Keyword.SPELL_DAMAGE in minion.keywords) Text("✦", fontSize = 10.sp, color = ManaCrystalBlue)
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = TavernObsidian.copy(alpha = 0.80f)
                    ) {
                        Text(
                            text = minion.definition.nameRu,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                            color = if (minion.frozen) FrostCyan else ParchmentCream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // Attack gem anchored on bottom-left rim of oval
        StatPillBadge(
            value = minion.attack.toString(),
            containerColor = AttackAmber,
            contentColor = TavernObsidian,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 1.dp, y = (-2).dp)
        )

        // Health gem anchored on bottom-right rim of oval
        val hpColor = if (minion.currentHealth < minion.maxHealth) Color(0xFFDC2626) else HealthCrimson
        StatPillBadge(
            value = minion.currentHealth.toString(),
            containerColor = hpColor,
            contentColor = ParchmentCream,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-1).dp, y = (-2).dp)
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
    val pulseAlpha = rememberPulseAlpha(
        active = isTargetable || isSelectedAttacker || heroState.canHeroAttack,
        minAlpha = 0.5f,
        maxAlpha = 1f,
        durationMillis = 750
    )
    val hitReaction = rememberCombatHitReaction(heroState.hp)
    val flashOverlay by animateColorAsState(
        targetValue = hitReaction.flashColor,
        animationSpec = tween(160),
        label = "hero_hit_flash"
    )
    val portraitScale by animateFloatAsState(
        targetValue = if (isSelectedAttacker) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "hero_scale"
    )

    val borderColor = when {
        isTargetable -> HealthCrimson.copy(alpha = pulseAlpha)
        isSelectedAttacker -> BurnishedGold.copy(alpha = pulseAlpha)
        heroState.canHeroAttack -> ReadyEmerald.copy(alpha = pulseAlpha)
        else -> BurnishedGold.copy(alpha = 0.65f)
    }

    Box(
        modifier = modifier
            .offset { IntOffset(hitReaction.shakeOffsetPx.roundToInt(), 0) }
            .graphicsLayer {
                scaleX = portraitScale
                scaleY = portraitScale
            }
            .size(66.dp)
            .clickable(onClick = onClick)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = CircleShape,
            border = BorderStroke(if (isTargetable || heroState.canHeroAttack || isSelectedAttacker) 3.dp else 2.dp, borderColor),
            color = TavernMahogany,
            shadowElevation = 6.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = heroState.heroClass.portraitRes),
                    contentDescription = heroState.nameRu,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
                if (flashOverlay != Color.Transparent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(flashOverlay)
                    )
                }
            }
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
            .alpha(if (unlocked) 1f else 0.76f),
        shape = RoundedCornerShape(14.dp),
        color = TavernWoodSurface,
        border = BorderStroke(
            width = if (countInDeck != null && countInDeck > 0) 2.dp else if (card.isSignature) 1.5.dp else 1.dp,
            color = if (countInDeck != null && countInDeck > 0) BurnishedGold else if (card.isSignature) BurnishedGold.copy(alpha = 0.75f) else TavernBorder
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.22f), TavernMahogany)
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

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp),
                shape = RoundedCornerShape(10.dp),
                color = TavernObsidian,
                border = BorderStroke(1.dp, card.rarity.color.copy(alpha = 0.55f))
            ) {
                CardArtworkBackdrop(
                    card = card,
                    glyphFontSize = 14.sp,
                    modifier = Modifier.fillMaxSize()
                )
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
    boardMinion: BoardMinion? = null,
    effectiveManaCost: Int = card.manaCost,
    onCraft: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val activeKeywords = boardMinion?.keywords ?: card.keywords
    val isFrozen = boardMinion?.frozen == true
    val displayAttack = boardMinion?.attack ?: card.attack
    val displayHealth = boardMinion?.currentHealth ?: card.health
    val displayMaxHealth = boardMinion?.maxHealth ?: card.health
    val tooltips = remember(card.id, activeKeywords, isFrozen) {
        card.mechanicTooltips(activeKeywords = activeKeywords, isFrozen = isFrozen)
    }
    val isDiscounted = effectiveManaCost < card.manaCost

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
                    value = effectiveManaCost.toString(),
                    containerColor = if (isDiscounted) ReadyEmerald else ManaCrystalBlue,
                    contentColor = TavernObsidian
                )
                Text(
                    text = card.nameRu,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = TavernObsidian,
                    border = BorderStroke(
                        1.5.dp,
                        if (isFrozen) FrostCyan else card.rarity.color
                    )
                ) {
                    CardArtworkBackdrop(
                        card = card,
                        glyphFontSize = 20.sp,
                        tintColor = if (isFrozen) FrostCyan.copy(alpha = 0.25f) else Color.Transparent,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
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
                            text = if (boardMinion != null && displayHealth < displayMaxHealth) {
                                "⚔ $displayAttack  •  ❤ $displayHealth/$displayMaxHealth"
                            } else {
                                "⚔ $displayAttack  •  ❤ $displayHealth"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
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

                Text(
                    text = card.descriptionRu,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParchmentCream
                )

                if (tooltips.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_mechanic_tooltips")
                    ) {
                        Text(
                            text = "Пояснения механик",
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGold.copy(alpha = 0.9f),
                            fontWeight = FontWeight.SemiBold
                        )
                        tooltips.forEach { tooltip ->
                            val isFreezeTip = tooltip.titleRu == "Заморозка"
                            val accent = if (isFreezeTip) FrostCyan else BurnishedGold
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TavernObsidian.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = tooltip.titleRu,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = tooltip.descriptionRu,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ParchmentMuted
                                    )
                                }
                            }
                        }
                    }
                }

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
