package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.BattleState
import com.example.game.engine.HandCard
import com.example.game.engine.ImpactFlash
import com.example.game.model.HeroClass
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.MageSapphire
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ReadyEmerald
import com.example.ui.theme.TavernObsidian
import com.example.ui.theme.WarlockViolet
import com.example.ui.theme.WarriorCrimson
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * Tracks root-relative geometry of interactive battle targets so drag gestures
 * and floating combat popups align precisely on any device or inset layout.
 */
class BattleBoardCoordinates {
    var rootOrigin by mutableStateOf(Offset.Zero)
    var playerBoardRect by mutableStateOf<Rect?>(null)
    var enemyBoardRect by mutableStateOf<Rect?>(null)
    var playerHeroRect by mutableStateOf<Rect?>(null)
    var enemyHeroRect by mutableStateOf<Rect?>(null)
    var heroPowerRect by mutableStateOf<Rect?>(null)
    var endTurnRect by mutableStateOf<Rect?>(null)
    var hintButtonRect by mutableStateOf<Rect?>(null)
    var manaRect by mutableStateOf<Rect?>(null)
    var playerHudTopY by mutableStateOf<Float?>(null)
    val minionRects = mutableStateMapOf<String, Rect>()
    val handCardRects = mutableStateMapOf<String, Rect>()

    fun toLocal(rootPos: Offset): Offset = rootPos - rootOrigin

    fun rectForTarget(targetId: String): Rect? = when (targetId) {
        BattleState.HERO_TARGET_ENEMY -> enemyHeroRect
        BattleState.HERO_TARGET_PLAYER -> playerHeroRect
        else -> minionRects[targetId]
    }

    fun centerOfTarget(targetId: String): Offset? = rectForTarget(targetId)?.center

    fun findValidTargetAt(
        localPos: Offset,
        validTargets: Set<String>,
        hitPaddingPx: Float
    ): String? {
        var bestId: String? = null
        var bestDistanceSq = Float.MAX_VALUE
        for (targetId in validTargets) {
            val rect = rectForTarget(targetId) ?: continue
            val expanded = rect.inflate(hitPaddingPx)
            if (expanded.contains(localPos)) {
                val dx = localPos.x - rect.center.x
                val dy = localPos.y - rect.center.y
                val distSq = dx * dx + dy * dy
                if (distSq < bestDistanceSq) {
                    bestDistanceSq = distSq
                    bestId = targetId
                }
            }
        }
        return bestId
    }

    fun isInDropZone(localPos: Offset, marginPx: Float): Boolean {
        val boardTop = playerBoardRect?.bottom
        val hudThreshold = playerHudTopY
        val cutoffY = when {
            hudThreshold != null -> hudThreshold + marginPx * 0.2f
            boardTop != null -> boardTop + marginPx
            else -> return false
        }
        return localPos.y <= cutoffY
    }
}

sealed interface DragKind {
    val startLocal: Offset
    val currentLocal: Offset

    data class PlayCard(
        val handCard: HandCard,
        val effectiveManaCost: Int,
        val isTargeted: Boolean,
        val isFriendlyTargetOnly: Boolean,
        override val startLocal: Offset,
        override val currentLocal: Offset,
        val lastDeltaX: Float = 0f
    ) : DragKind

    data class MinionAttack(
        val attackerId: String,
        override val startLocal: Offset,
        override val currentLocal: Offset
    ) : DragKind

    data class HeroAttack(
        override val startLocal: Offset,
        override val currentLocal: Offset
    ) : DragKind

    data class HeroPowerTarget(
        override val startLocal: Offset,
        override val currentLocal: Offset
    ) : DragKind
}

data class ArrowPalette(
    val core: Color,
    val glow: Color,
    val reticleLocked: Color
)

fun arrowPaletteFor(heroClass: HeroClass, isFriendlyBuff: Boolean): ArrowPalette {
    if (isFriendlyBuff) {
        return ArrowPalette(
            core = ReadyEmerald,
            glow = ReadyEmerald.copy(alpha = 0.42f),
            reticleLocked = BurnishedGold
        )
    }
    return when (heroClass) {
        HeroClass.WARRIOR -> ArrowPalette(
            core = BurnishedGold,
            glow = WarriorCrimson.copy(alpha = 0.48f),
            reticleLocked = HealthCrimson
        )
        HeroClass.MAGE -> ArrowPalette(
            core = FrostCyan,
            glow = MageSapphire.copy(alpha = 0.50f),
            reticleLocked = BurnishedGold
        )
        HeroClass.WARLOCK -> ArrowPalette(
            core = ReadyEmerald,
            glow = WarlockViolet.copy(alpha = 0.52f),
            reticleLocked = WarlockViolet
        )
    }
}

@Composable
fun BoardDropZoneGlow(
    visible: Boolean,
    boardRect: Rect?,
    heroClass: HeroClass,
    modifier: Modifier = Modifier
) {
    if (boardRect == null) return
    val density = LocalDensity.current
    val pulseTransition = rememberInfiniteTransition(label = "drop_zone_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drop_zone_alpha"
    )
    val accent = when (heroClass) {
        HeroClass.WARRIOR -> BurnishedGold
        HeroClass.MAGE -> FrostCyan
        HeroClass.WARLOCK -> ReadyEmerald
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(120)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val widthDp = with(density) { boardRect.width.toDp() }
            val heightDp = with(density) { boardRect.height.toDp() }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = accent.copy(alpha = 0.14f * pulseAlpha),
                border = BorderStroke(2.5.dp, accent.copy(alpha = pulseAlpha)),
                modifier = Modifier
                    .offset { IntOffset(boardRect.left.roundToInt(), boardRect.top.roundToInt()) }
                    .size(width = widthDp, height = heightDp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TavernObsidian.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, accent)
                    ) {
                        Text(
                            text = "Отпустите, чтобы разыграть",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingDraggedCardOverlay(
    drag: DragKind.PlayCard,
    isReadyToDrop: Boolean,
    modifier: Modifier = Modifier
) {
    val tiltZ = (drag.lastDeltaX * 0.45f).coerceIn(-16f, 16f)
    val cardWidthPx = with(LocalDensity.current) { 98.dp.toPx() }
    val cardHeightPx = with(LocalDensity.current) { 140.dp.toPx() }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (drag.currentLocal.x - cardWidthPx * 0.5f).roundToInt(),
                        (drag.currentLocal.y - cardHeightPx * 0.78f).roundToInt()
                    )
                }
                .graphicsLayer {
                    scaleX = if (isReadyToDrop) 1.14f else 1.06f
                    scaleY = if (isReadyToDrop) 1.14f else 1.06f
                    rotationZ = tiltZ
                    shadowElevation = 28f
                }
        ) {
            HandCardView(
                card = drag.handCard.definition,
                playable = isReadyToDrop,
                selected = true,
                effectiveManaCost = drag.effectiveManaCost,
                onClick = {}
            )
        }
    }
}

@Composable
fun TargetingArrowCanvas(
    start: Offset,
    end: Offset,
    hoveredTargetRect: Rect?,
    heroClass: HeroClass,
    isFriendlyBuff: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = arrowPaletteFor(heroClass, isFriendlyBuff)
    val transition = rememberInfiniteTransition(label = "arrow_flow")
    val flowProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arrow_beads"
    )
    val reticlePulse by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reticle_pulse"
    )

    val locked = hoveredTargetRect != null
    val effectiveEnd = hoveredTargetRect?.center ?: end

    Canvas(modifier = modifier.fillMaxSize()) {
        val dx = effectiveEnd.x - start.x
        val dy = effectiveEnd.y - start.y
        val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (dist < 18f) return@Canvas

        // Gentle parabolic arch bending slightly opposite to drag direction for readability
        val mid = Offset((start.x + effectiveEnd.x) * 0.5f, (start.y + effectiveEnd.y) * 0.5f)
        val perpX = -dy / dist
        val perpY = dx / dist
        val curveSign = if (dx >= 0f) -1f else 1f
        val curveOffset = (dist * 0.16f).coerceIn(18f, 64f) * curveSign
        val control = Offset(mid.x + perpX * curveOffset, mid.y + perpY * curveOffset)

        val activeColor = if (locked) palette.reticleLocked else palette.core

        val path = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(control.x, control.y, effectiveEnd.x, effectiveEnd.y)
        }

        // Outer soft glow beam
        drawPath(
            path = path,
            color = (if (locked) activeColor else palette.glow).copy(alpha = if (locked) 0.42f else 0.36f),
            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Core line
        drawPath(
            path = path,
            color = activeColor.copy(alpha = 0.92f),
            style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Animated energy beads travelling along the Bezier curve toward the target
        val beadCount = (dist / 36.dp.toPx()).roundToInt().coerceIn(3, 10)
        for (i in 0 until beadCount) {
            val t = ((i.toFloat() / beadCount) + flowProgress) % 1f
            if (t < 0.06f || t > 0.92f) continue
            val pt = quadraticPoint(start, control, effectiveEnd, t)
            drawCircle(
                color = ParchmentCream.copy(alpha = 0.92f),
                radius = 3.2.dp.toPx(),
                center = pt
            )
            drawCircle(
                color = activeColor.copy(alpha = 0.55f),
                radius = 6.dp.toPx(),
                center = pt
            )
        }

        // Origin anchor ring
        drawCircle(
            color = activeColor.copy(alpha = 0.32f),
            radius = 12.dp.toPx(),
            center = start
        )
        drawCircle(
            color = activeColor,
            radius = 6.dp.toPx(),
            center = start
        )

        // Arrowhead tangent at end of curve (t -> 1)
        val tangentX = effectiveEnd.x - control.x
        val tangentY = effectiveEnd.y - control.y
        val angle = atan2(tangentY.toDouble(), tangentX.toDouble()).toFloat()
        drawArrowhead(
            tip = effectiveEnd,
            angleRad = angle,
            lengthPx = (if (locked) 24.dp else 20.dp).toPx(),
            wingAngleRad = (PI / 6.2).toFloat(),
            fillColor = activeColor,
            borderColor = TavernObsidian
        )

        // Pulsing crosshair reticle locked onto hovered valid target
        if (hoveredTargetRect != null) {
            val center = hoveredTargetRect.center
            val baseRadius = (maxOf(hoveredTargetRect.width, hoveredTargetRect.height) * 0.54f) * reticlePulse
            drawCircle(
                color = activeColor.copy(alpha = 0.22f),
                radius = baseRadius + 6.dp.toPx(),
                center = center
            )
            drawCircle(
                color = activeColor,
                radius = baseRadius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            val tickLen = 10.dp.toPx()
            val dirs = listOf(0f, (PI / 2).toFloat(), PI.toFloat(), (3 * PI / 2).toFloat())
            for (d in dirs) {
                val inner = Offset(center.x + cos(d) * (baseRadius - tickLen * 0.55f), center.y + sin(d) * (baseRadius - tickLen * 0.55f))
                val outer = Offset(center.x + cos(d) * (baseRadius + tickLen * 0.65f), center.y + sin(d) * (baseRadius + tickLen * 0.65f))
                drawLine(
                    color = ParchmentCream,
                    start = inner,
                    end = outer,
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun quadraticPoint(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        x = u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x,
        y = u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y
    )
}

private fun DrawScope.drawArrowhead(
    tip: Offset,
    angleRad: Float,
    lengthPx: Float,
    wingAngleRad: Float,
    fillColor: Color,
    borderColor: Color
) {
    val left = Offset(
        tip.x - lengthPx * cos(angleRad - wingAngleRad),
        tip.y - lengthPx * sin(angleRad - wingAngleRad)
    )
    val right = Offset(
        tip.x - lengthPx * cos(angleRad + wingAngleRad),
        tip.y - lengthPx * sin(angleRad + wingAngleRad)
    )
    val notch = Offset(
        tip.x - lengthPx * 0.68f * cos(angleRad),
        tip.y - lengthPx * 0.68f * sin(angleRad)
    )
    val headPath = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(left.x, left.y)
        lineTo(notch.x, notch.y)
        lineTo(right.x, right.y)
        close()
    }
    drawPath(headPath, color = fillColor)
    drawPath(headPath, color = borderColor.copy(alpha = 0.7f), style = Stroke(width = 1.6.dp.toPx()))
}

@Composable
fun FloatingCombatPopupsOverlay(
    impacts: List<ImpactFlash>,
    coordinates: BattleBoardCoordinates,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        impacts.forEachIndexed { idx, flash ->
            val anchor = coordinates.centerOfTarget(flash.targetId) ?: return@forEachIndexed
            FloatingImpactChip(
                key = flash.id,
                text = flash.text,
                isHeal = flash.isHeal,
                baseAnchor = anchor + Offset(((idx % 3) - 1) * 18f, 0f)
            )
        }
    }
}

@Composable
private fun FloatingImpactChip(
    key: String,
    text: String,
    isHeal: Boolean,
    baseAnchor: Offset
) {
    val risePx = remember(key) { Animatable(0f) }
    val alphaAnim = remember(key) { Animatable(1f) }
    val scaleAnim = remember(key) { Animatable(0.5f) }
    val maxRise = with(LocalDensity.current) { 42.dp.toPx() }

    LaunchedEffect(key) {
        launch {
            scaleAnim.animateTo(1.18f, tween(130, easing = FastOutSlowInEasing))
            scaleAnim.animateTo(1.0f, tween(160))
        }
        launch {
            risePx.animateTo(maxRise, tween(900, easing = FastOutSlowInEasing))
        }
        launch {
            alphaAnim.animateTo(1f, tween(450))
            alphaAnim.animateTo(0f, tween(450))
        }
    }

    if (alphaAnim.value <= 0.02f) return

    val badgeColor = when {
        isHeal -> ReadyEmerald
        text.contains("Щит") -> BurnishedGold
        else -> HealthCrimson
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (baseAnchor.x - 28f).roundToInt(),
                    (baseAnchor.y - 24f - risePx.value).roundToInt()
                )
            }
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
                alpha = alphaAnim.value
            }
            .background(TavernObsidian.copy(alpha = 0.86f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = badgeColor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp
        )
    }
}
