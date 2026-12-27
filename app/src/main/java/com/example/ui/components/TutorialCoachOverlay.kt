package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.engine.BattleEngine
import com.example.game.engine.BattlePhase
import com.example.game.engine.BattleState
import com.example.game.engine.MatchMode
import com.example.game.engine.Side
import com.example.game.model.Keyword
import com.example.game.tutorial.TutorialCatalog
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ManaCrystalBlue
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.ReadyEmerald
import com.example.ui.theme.TavernMahogany
import com.example.ui.theme.TavernObsidian
import kotlin.math.roundToInt

enum class TutorialFocusTarget {
    HAND_CARD,
    PLAYER_MINION,
    ENEMY_MINION,
    ENEMY_HERO,
    HERO_POWER,
    END_TURN,
    HINT_BUTTON,
    MANA
}

data class TutorialGuidance(
    val stageIndex: Int,
    val totalStages: Int,
    val badgeRu: String,
    val messageRu: String,
    val focusTarget: TutorialFocusTarget?,
    val focusId: String? = null,
    val pointerLabelRu: String? = null,
    val placeBannerNearBottom: Boolean = false
)

fun computeTutorialGuidance(state: BattleState): TutorialGuidance? {
    if (state.mode != MatchMode.TUTORIAL || state.phase != BattlePhase.PLAYER_TURN) return null
    val stage = state.tutorialStage ?: return null
    val total = TutorialCatalog.rounds.size
    val p = state.player
    val e = state.enemy
    val enemyTaunt = e.board.firstOrNull { Keyword.TAUNT in it.keywords }

    return when (stage) {
        1 -> {
            val berserker = p.hand.firstOrNull { it.definition.id == "w_berserker" }
            val squire = p.hand.firstOrNull { it.definition.id == "n_squire" }
            val readyAttacker = p.board.firstOrNull { it.canAttack }
            when {
                berserker != null && BattleEngine.canPlayCard(state, Side.PLAYER, berserker) -> TutorialGuidance(
                    stage, total, "Раунд 1 • Мана и Рывок",
                    "Нажмите или перетащите «Яростного берсерка» на стол. «Рывок» даёт атаку сразу!",
                    TutorialFocusTarget.HAND_CARD, berserker.instanceId, "Сыграйте"
                )
                readyAttacker != null -> TutorialGuidance(
                    stage, total, "Раунд 1 • Атака",
                    "Потяните стрелку от «Яростного берсерка» к герою врага или нажмите по ним!",
                    TutorialFocusTarget.PLAYER_MINION, readyAttacker.instanceId, "Атакуйте!"
                )
                squire != null && BattleEngine.canPlayCard(state, Side.PLAYER, squire) -> TutorialGuidance(
                    stage, total, "Раунд 1 • Провокация",
                    "Оставшаяся мана: сыграйте «Оруженосца» для защиты героя.",
                    TutorialFocusTarget.HAND_CARD, squire.instanceId, "Сыграйте"
                )
                else -> TutorialGuidance(
                    stage, total, "Раунд 1 • Конец хода",
                    "Ходы закончились! Нажмите «Конец хода», чтобы получить новую ману и карту.",
                    TutorialFocusTarget.END_TURN, null, "Сюда"
                )
            }
        }
        2 -> {
            val readyAttacker = p.board.firstOrNull { it.canAttack }
            val bash = p.hand.firstOrNull { it.definition.id == "w_bash" }
            when {
                enemyTaunt != null && bash != null && BattleEngine.canPlayCard(state, Side.PLAYER, bash) -> TutorialGuidance(
                    stage, total, "Раунд 2 • Провокация",
                    "Страж с «Провокацией» закрывает героя! Разбейте его «Ударом щитом» или существом.",
                    TutorialFocusTarget.ENEMY_MINION, enemyTaunt.instanceId, "Сначала щит!",
                    placeBannerNearBottom = true
                )
                enemyTaunt != null && readyAttacker != null -> TutorialGuidance(
                    stage, total, "Раунд 2 • Провокация",
                    "Атакуйте подсвеченного стража с «Провокацией», чтобы открыть путь к герою.",
                    TutorialFocusTarget.ENEMY_MINION, enemyTaunt.instanceId, "Убейте стража",
                    placeBannerNearBottom = true
                )
                readyAttacker != null -> TutorialGuidance(
                    stage, total, "Раунд 2 • Неистовство",
                    "Путь открыт! Бейте героя врага — «Неистовство» позволяет бить дважды за ход!",
                    TutorialFocusTarget.ENEMY_HERO, BattleState.HERO_TARGET_ENEMY, "Добейте!",
                    placeBannerNearBottom = true
                )
                else -> TutorialGuidance(
                    stage, total, "Раунд 2 • Конец хода",
                    "Нажмите «Конец хода» или воспользуйтесь кнопкой «Подсказка».",
                    TutorialFocusTarget.END_TURN, null, "Далее"
                )
            }
        }
        3 -> {
            val apprentice = p.hand.firstOrNull { it.definition.id == "m_apprentice" }
            val bolt = p.hand.firstOrNull { it.definition.id == "m_bolt" }
            val shatter = p.hand.firstOrNull { it.definition.id == "m_frost_shatter" }
            val sentinel = e.board.firstOrNull()
            when {
                apprentice != null && BattleEngine.canPlayCard(state, Side.PLAYER, apprentice) -> TutorialGuidance(
                    stage, total, "Раунд 3 • Урон заклинаний",
                    "Выставьте «Ученицу рун» — она добавляет +1 к урону всех ваших заклинаний!",
                    TutorialFocusTarget.HAND_CARD, apprentice.instanceId, "+1 к закл."
                )
                bolt != null && sentinel != null && !sentinel.frozen && BattleEngine.canPlayCard(state, Side.PLAYER, bolt) -> TutorialGuidance(
                    stage, total, "Раунд 3 • Заморозка",
                    "Примените «Ледяную стрелу» по стражу — она нанесёт урон и заморозит его.",
                    TutorialFocusTarget.HAND_CARD, bolt.instanceId, "Заморозка"
                )
                shatter != null && BattleEngine.canPlayCard(state, Side.PLAYER, shatter) -> TutorialGuidance(
                    stage, total, "Раунд 3 • Комбо",
                    "Враг заморожен! «Раскол льда» нанесёт удвоенный урон!",
                    TutorialFocusTarget.HAND_CARD, shatter.instanceId, "Двойной урон!"
                )
                else -> TutorialGuidance(
                    stage, total, "Раунд 3 • Сила героя",
                    "Добейте врага силой героя или зажмите любую карту, чтобы прочитать подсказки.",
                    TutorialFocusTarget.HERO_POWER, null, "Добейте"
                )
            }
        }
        4 -> {
            val justicar = p.hand.firstOrNull { it.definition.id == "w_justicar_blade" }
            val shieldSlam = p.hand.firstOrNull { it.definition.id == "w_shield_slam" }
            val readyAttacker = p.board.firstOrNull { it.canAttack }
            when {
                justicar != null && BattleEngine.canPlayCard(state, Side.PLAYER, justicar) -> TutorialGuidance(
                    stage, total, "Раунд 4 • Улучшение силы",
                    "Сыграйте «Знамя Воеводы», чтобы усилить силу героя до 1 маны (+4 брони, +3 атаки)!",
                    TutorialFocusTarget.HAND_CARD, justicar.instanceId, "Улучшить"
                )
                !p.usedHeroPowerThisTurn && p.mana >= p.heroPowerCost -> TutorialGuidance(
                    stage, total, "Раунд 4 • Вдохновение",
                    "Нажмите силу героя — она усилит броню и запустит «Вдохновение» на «Глашатае»!",
                    TutorialFocusTarget.HERO_POWER, null, "Жмите!"
                )
                shieldSlam != null && BattleEngine.canPlayCard(state, Side.PLAYER, shieldSlam) -> TutorialGuidance(
                    stage, total, "Раунд 4 • Удар броней",
                    "Теперь примените «Сокрушение щитом» в героя врага — урон равен вашей броне (${p.armor})!",
                    TutorialFocusTarget.HAND_CARD, shieldSlam.instanceId, "Бейте броней!"
                )
                readyAttacker != null -> TutorialGuidance(
                    stage, total, "Раунд 4 • Финал",
                    "Завершите бой атакой усиленного существа или героя!",
                    TutorialFocusTarget.PLAYER_MINION, readyAttacker.instanceId, "В атаку!"
                )
                else -> TutorialGuidance(
                    stage, total, "Раунд 4 • Конец хода",
                    "Передайте ход сопернику кнопкой «Конец хода».",
                    TutorialFocusTarget.END_TURN, null, "Конец хода"
                )
            }
        }
        5 -> {
            val drain = p.hand.firstOrNull { it.definition.id == "k_drain" }
            val alchemist = p.board.firstOrNull { it.definition.id == "k_soul_alchemist" && it.canAttack }
            val pact = p.hand.firstOrNull { it.definition.id == "k_grave_pact" }
            when {
                drain != null && BattleEngine.canPlayCard(state, Side.PLAYER, drain) -> TutorialGuidance(
                    stage, total, "Раунд 5 • Похищение жизни",
                    "Сыграйте «Вытягивание души» — оно нанесёт урон врагу и вылечит вас на то же число HP.",
                    TutorialFocusTarget.HAND_CARD, drain.instanceId, "Вампиризм"
                )
                pact != null && BattleEngine.canPlayCard(state, Side.PLAYER, pact) -> TutorialGuidance(
                    stage, total, "Раунд 5 • Армия склепа",
                    "Сыграйте «Зов склепа», чтобы призвать двух скелетов и восстановить здоровье.",
                    TutorialFocusTarget.HAND_CARD, pact.instanceId, "Призыв"
                )
                alchemist != null -> TutorialGuidance(
                    stage, total, "Раунд 5 • Предсмертный хрип",
                    "Зажмите «Алхимика костей» для тултипа или разменяйте его — перед гибелью он ударит всех врагов!",
                    TutorialFocusTarget.PLAYER_MINION, alchemist.instanceId, "Хрип!"
                )
                else -> TutorialGuidance(
                    stage, total, "Раунд 5 • Завершение",
                    "Нажмите «Подсказка» для лучшего хода или «Конец хода».",
                    TutorialFocusTarget.END_TURN, null, "Далее"
                )
            }
        }
        else -> {
            if (state.turnNumber <= 1) {
                TutorialGuidance(
                    stage, total, "Финал • Настоящий бой",
                    "Сразитесь самостоятельно! В любой момент нажмите «Подсказка» — она сама сделает лучший ход.",
                    TutorialFocusTarget.HINT_BUTTON, null, "Подсказка"
                )
            } else null
        }
    }
}

@Composable
fun TutorialSpotlightOverlay(
    guidance: TutorialGuidance,
    coordinates: BattleBoardCoordinates,
    onAutoHint: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val pulseTransition = rememberInfiniteTransition(label = "tut_spotlight")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tut_pulse"
    )

    val targetRect: Rect? = when (guidance.focusTarget) {
        TutorialFocusTarget.HAND_CARD -> guidance.focusId?.let { coordinates.handCardRects[it] }
        TutorialFocusTarget.PLAYER_MINION -> guidance.focusId?.let { coordinates.minionRects[it] }
        TutorialFocusTarget.ENEMY_MINION -> guidance.focusId?.let { coordinates.minionRects[it] }
        TutorialFocusTarget.ENEMY_HERO -> coordinates.enemyHeroRect
        TutorialFocusTarget.HERO_POWER -> coordinates.heroPowerRect
        TutorialFocusTarget.END_TURN -> coordinates.endTurnRect
        TutorialFocusTarget.HINT_BUTTON -> coordinates.hintButtonRect
        TutorialFocusTarget.MANA -> coordinates.manaRect
        null -> null
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Non-blocking pulsing golden highlight ring directly over the explained UI element
        if (targetRect != null && targetRect.width > 4f && targetRect.height > 4f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = (6.dp + (4.dp * pulse)).toPx()
                val inflated = targetRect.inflate(pad)
                val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())

                // Soft outer aura
                drawRoundRect(
                    color = BurnishedGold.copy(alpha = 0.16f + 0.14f * pulse),
                    topLeft = Offset(inflated.left - 4.dp.toPx(), inflated.top - 4.dp.toPx()),
                    size = Size(inflated.width + 8.dp.toPx(), inflated.height + 8.dp.toPx()),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                )
                // Crisp glowing border
                drawRoundRect(
                    color = BurnishedGold.copy(alpha = 0.72f + 0.28f * pulse),
                    topLeft = Offset(inflated.left, inflated.top),
                    size = Size(inflated.width, inflated.height),
                    cornerRadius = corner,
                    style = Stroke(width = (3.dp + 1.2.dp * pulse).toPx())
                )

                // Small pointing triangle above/below the target
                val showAbove = targetRect.top > 90.dp.toPx()
                val triSize = 10.dp.toPx()
                val bounce = (5.dp * pulse).toPx()
                val cx = targetRect.center.x
                val tipY = if (showAbove) inflated.top - 4.dp.toPx() - bounce else inflated.bottom + 4.dp.toPx() + bounce
                val path = Path().apply {
                    if (showAbove) {
                        moveTo(cx, tipY)
                        lineTo(cx - triSize, tipY - triSize)
                        lineTo(cx + triSize, tipY - triSize)
                    } else {
                        moveTo(cx, tipY)
                        lineTo(cx - triSize, tipY + triSize)
                        lineTo(cx + triSize, tipY + triSize)
                    }
                    close()
                }
                drawPath(path, color = BurnishedGold)
            }

            if (guidance.pointerLabelRu != null) {
                val showAbove = targetRect.top > with(density) { 110.dp.toPx() }
                val yOffsetPx = with(density) {
                    if (showAbove) {
                        (targetRect.top - 44.dp.toPx() - (5.dp * pulse).toPx()).roundToInt()
                    } else {
                        (targetRect.bottom + 18.dp.toPx() + (5.dp * pulse).toPx()).roundToInt()
                    }
                }
                val xOffsetPx = with(density) {
                    (targetRect.center.x - 46.dp.toPx()).roundToInt().coerceAtLeast(12)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BurnishedGold,
                    shadowElevation = 6.dp,
                    modifier = Modifier.offset { IntOffset(xOffsetPx, yOffsetPx) }
                ) {
                    Text(
                        text = guidance.pointerLabelRu,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = TavernObsidian,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Compact floating tutorial coach banner docked away from highlighted element
        val bannerAlignment = if (guidance.placeBannerNearBottom) Alignment.BottomCenter else Alignment.TopCenter
        val bannerPadding = if (guidance.placeBannerNearBottom) {
            Modifier.padding(start = 12.dp, end = 12.dp, bottom = 104.dp)
        } else {
            Modifier.padding(start = 12.dp, end = 12.dp, top = 54.dp)
        }

        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(bannerAlignment)
                .then(bannerPadding)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TavernMahogany.copy(alpha = 0.95f),
                border = BorderStroke(1.6.dp, BurnishedGold),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tutorial_coach_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BurnishedGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.School,
                                contentDescription = null,
                                tint = BurnishedGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${guidance.stageIndex}/${guidance.totalStages}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BurnishedGold
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = guidance.badgeRu,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = BurnishedGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = guidance.messageRu,
                            style = MaterialTheme.typography.bodySmall,
                            color = ParchmentCream,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onAutoHint,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ReadyEmerald,
                            contentColor = TavernObsidian
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("tutorial_banner_hint_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = "Показать ход",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Ход",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
