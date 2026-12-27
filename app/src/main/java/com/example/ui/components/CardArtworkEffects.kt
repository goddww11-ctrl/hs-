package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.CardDefinition
import com.example.game.model.CardRarity
import com.example.game.model.CardType
import com.example.game.model.HeroClass
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.ReadyEmerald
import com.example.ui.theme.TavernObsidian

@DrawableRes
fun cardArtworkRes(card: CardDefinition): Int = when (card.id) {
    // Tokens
    "tok_coin" -> R.drawable.img_card_tok_coin
    "tok_skeleton" -> R.drawable.img_card_tok_skeleton
    "tok_golem" -> R.drawable.img_card_tok_golem
    "tok_wisp" -> R.drawable.img_card_tok_wisp

    // Neutral
    "n_squire" -> R.drawable.img_card_n_squire
    "n_wolf" -> R.drawable.img_card_n_wolf
    "n_scholar" -> R.drawable.img_card_n_scholar
    "n_cleric" -> R.drawable.img_card_n_cleric
    "n_viper" -> R.drawable.img_card_n_viper
    "n_crusader" -> R.drawable.img_card_n_crusader
    "n_sentinel" -> R.drawable.img_card_n_sentinel
    "n_dragonling" -> R.drawable.img_card_n_dragonling
    "n_ragnaros" -> R.drawable.img_card_n_ragnaros

    // Warrior
    "w_shieldbearer" -> R.drawable.img_card_w_shieldbearer
    "w_bash" -> R.drawable.img_card_w_bash
    "w_berserker" -> R.drawable.img_card_w_berserker
    "w_block" -> R.drawable.img_card_w_block
    "w_captain" -> R.drawable.img_card_w_captain
    "w_whirlwind" -> R.drawable.img_card_w_whirlwind
    "w_champion" -> R.drawable.img_card_w_champion
    "w_colossus" -> R.drawable.img_card_w_colossus
    "w_grom" -> R.drawable.img_card_w_grom
    "w_sig_bulwark" -> R.drawable.img_art_warrior
    "w_titan_oath" -> R.drawable.img_card_w_titan_oath
    "w_shield_slam" -> R.drawable.img_card_w_shield_slam
    "w_iron_forgemaster" -> R.drawable.img_card_w_iron_forgemaster
    "w_banner_inspire" -> R.drawable.img_card_w_banner_inspire
    "w_justicar_blade" -> R.drawable.img_card_w_justicar_blade

    // Mage
    "m_bolt" -> R.drawable.img_card_m_bolt
    "m_apprentice" -> R.drawable.img_art_mage
    "m_intellect" -> R.drawable.img_card_m_intellect
    "m_elemental" -> R.drawable.img_card_m_elemental
    "m_fireball" -> R.drawable.img_card_m_fireball
    "m_nova" -> R.drawable.img_card_m_nova
    "m_spellweaver" -> R.drawable.img_card_m_spellweaver
    "m_flamestrike" -> R.drawable.img_card_m_flamestrike
    "m_antonidas" -> R.drawable.img_hero_mage
    "m_sig_chronomancy" -> R.drawable.img_card_m_sig_chronomancy
    "m_nexus_anomaly" -> R.drawable.img_card_m_nexus_anomaly
    "m_frost_shatter" -> R.drawable.img_card_m_frost_shatter
    "m_glacier_sage" -> R.drawable.img_card_m_glacier_sage
    "m_arcane_warden" -> R.drawable.img_card_m_arcane_warden
    "m_phoenix_crown" -> R.drawable.img_card_m_phoenix_crown

    // Warlock
    "k_imp" -> R.drawable.img_card_k_imp
    "k_drain" -> R.drawable.img_card_k_drain
    "k_acolyte" -> R.drawable.img_card_k_acolyte
    "k_necromancer" -> R.drawable.img_card_k_necromancer
    "k_hellfire" -> R.drawable.img_card_k_hellfire
    "k_ritual" -> R.drawable.img_card_k_ritual
    "k_voidwalker" -> R.drawable.img_card_k_voidwalker
    "k_lich" -> R.drawable.img_card_k_lich
    "k_malganis" -> R.drawable.img_card_k_malganis
    "k_sig_soulreaper" -> R.drawable.img_card_k_sig_soulreaper
    "k_abyss_gate" -> R.drawable.img_card_k_abyss_gate
    "k_grave_pact" -> R.drawable.img_card_k_grave_pact
    "k_soul_alchemist" -> R.drawable.img_card_k_soul_alchemist
    "k_dark_catalyst" -> R.drawable.img_card_k_dark_catalyst
    "k_blood_chalice" -> R.drawable.img_card_k_blood_chalice

    else -> when {
        card.type == CardType.SPELL -> R.drawable.img_art_spell
        card.heroClass == HeroClass.WARRIOR -> R.drawable.img_art_warrior
        card.heroClass == HeroClass.MAGE -> R.drawable.img_art_mage
        card.heroClass == HeroClass.WARLOCK -> R.drawable.img_art_warlock
        else -> R.drawable.img_art_neutral
    }
}

@Composable
fun CardArtworkBackdrop(
    card: CardDefinition,
    modifier: Modifier = Modifier,
    glyphFontSize: TextUnit = 13.sp,
    showCornerGlyph: Boolean = true,
    tintColor: Color = Color.Transparent
) {
    val shimmer = card.isSignature || card.rarity == CardRarity.LEGENDARY
    val infiniteTransition = rememberInfiniteTransition(label = "card_shimmer")
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = cardArtworkRes(card)),
            contentDescription = card.nameRu,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            TavernObsidian.copy(alpha = 0.25f),
                            TavernObsidian.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        if (tintColor != Color.Transparent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tintColor)
            )
        }

        if (shimmer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                BurnishedGold.copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(shimmerOffset * 320f, 0f),
                            end = Offset(shimmerOffset * 320f + 140f, 220f)
                        )
                    )
            )
        }

        if (showCornerGlyph) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = TavernObsidian.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
            ) {
                Text(
                    text = card.glyphSymbol,
                    fontSize = glyphFontSize,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
fun rememberPulseAlpha(
    active: Boolean,
    minAlpha: Float = 0.45f,
    maxAlpha: Float = 1f,
    durationMillis: Int = 900
): Float {
    if (!active) return 1f
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = minAlpha,
        targetValue = maxAlpha,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    return alpha
}

data class HitReactionState(
    val shakeOffsetPx: Float,
    val flashColor: Color
)

@Composable
fun rememberCombatHitReaction(currentHp: Int): HitReactionState {
    var previousHp by remember { mutableIntStateOf(currentHp) }
    val shakeAnim = remember { Animatable(0f) }
    var flashColor by remember { mutableStateOf(Color.Transparent) }

    LaunchedEffect(currentHp) {
        if (currentHp < previousHp) {
            flashColor = HealthCrimson.copy(alpha = 0.45f)
            shakeAnim.snapTo(0f)
            shakeAnim.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 260
                    (-14f) at 50
                    14f at 110
                    (-9f) at 170
                    6f at 220
                    0f at 260
                }
            )
            flashColor = Color.Transparent
        } else if (currentHp > previousHp) {
            flashColor = ReadyEmerald.copy(alpha = 0.36f)
            kotlinx.coroutines.delay(240)
            flashColor = Color.Transparent
        }
        previousHp = currentHp
    }

    return HitReactionState(
        shakeOffsetPx = shakeAnim.value,
        flashColor = flashColor
    )
}
