package dev.keel.foundation.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.motion.MotionDurations
import dev.keel.foundation.designsystem.motion.appearIn
import dev.keel.foundation.designsystem.motion.pressScale
import dev.keel.foundation.designsystem.motion.rememberCountUp
import dev.keel.foundation.designsystem.motion.rememberKeelHaptics
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.LocalKeelColors
import dev.keel.foundation.designsystem.theme.darkColors
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * The end of a piece of content with "Love it": an "End of…" line (null if
 * the content already closes with something of its own) and a 64 dp card with the stamp that is pressed on tap.
 *
 * [count] is how many people, counting you; it is shown from [minVisible] (before that, a text that invites). [trailing] are
 * the content's actions (Save, Share), on the right. The same for any content.
 */
@Composable
fun KeelContentEnd(
    endLabel: String?,
    liked: Boolean,
    count: Int?,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    minVisible: Int = 5,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = KeelTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (endLabel != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                HorizontalDivider(Modifier.weight(1f), color = colors.border.color)
                Text(endLabel, style = KeelTheme.typography.labelMedium, color = colors.textSecondary.color)
                HorizontalDivider(Modifier.weight(1f), color = colors.border.color)
            }
        }
        val interaction = remember { MutableInteractionSource() }
        val haptics = rememberKeelHaptics()
        val moves = KeelTheme.motion.moves
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(18.dp)).background(colors.surface.color)
                .padding(start = 10.dp, end = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Row(
                Modifier.weight(1f).heightIn(min = 64.dp).clip(RoundedCornerShape(14.dp))
                    .toggleable(liked, interactionSource = interaction, indication = null, role = Role.Switch) {
                        if (it && moves) haptics.success()
                        onToggle()
                    }
                    .semantics { contentDescription = Texts.Design.Reaction.love }
                    .testTag("reaction.love"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                KeelSeal(liked, Modifier.pressScale(interaction))
                Column(Modifier.weight(1f)) {
                    Text(if (liked) Texts.Design.Reaction.loved else Texts.Design.Reaction.love, style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color)
                    val shown = count?.takeIf { it >= minVisible }
                    val n = if (shown != null) rememberCountUp(shown, from = shown) else null
                    val sub = when {
                        n == null && liked -> Texts.Design.Reaction.keptInAccount
                        n == null -> Texts.Design.Reaction.tapIfLiked
                        liked -> Texts.Design.Reaction.youAndOthers(n - 1)
                        else -> Texts.Design.Reaction.lovedBy(n)
                    }
                    Text(sub, style = KeelTheme.typography.bodySmall, color = if (liked) colors.textAccent.color else colors.textSecondary.color)
                }
            }
            trailing()
        }
    }
}

/**
 * The stamp: dotted ring and, once marked, the brand fill with the accent heart. When it changes to marked it is stamped
 * (drops from larger with a bounce and releases five sparkles); when removed it shrinks and fades. Reduced: fade;
 * off: direct. It does not animate on appearing: only when it changes.
 */
@Composable
fun KeelSeal(stamped: Boolean, modifier: Modifier = Modifier, size: Dp = 44.dp, icon: SealIcon = SealIcon.Heart) {
    val colors = KeelTheme.colors
    val motion = KeelTheme.motion
    val fill = remember { Animatable(if (stamped) 1f else 0f) }
    val scale = remember { Animatable(1f) }
    val burst = remember { Animatable(1f) }
    var previous by remember { mutableStateOf(stamped) }
    LaunchedEffect(stamped) {
        if (stamped == previous) return@LaunchedEffect
        previous = stamped
        when {
            !motion.animates -> fill.snapTo(if (stamped) 1f else 0f)
            !motion.moves -> fill.animateTo(if (stamped) 1f else 0f, tween(MotionDurations.SHORT))
            stamped -> {
                fill.snapTo(1f)
                launch {
                    scale.snapTo(1.7f)
                    scale.animateTo(1f, keyframes { durationMillis = 460; 0.86f at 240; 1.04f at 360; 1f at 460 })
                }
                launch { burst.snapTo(0f); burst.animateTo(1f, tween(MotionDurations.CELEBRATE, delayMillis = 120)) }
            }
            else -> fill.animateTo(0f, tween(200))
        }
    }
    val ring = if (stamped) colors.textAccent.color else colors.border.color
    val base = colors.background.color
    val brand = colors.brand.color
    val heartOn = colors.reaction.color
    val heartOff = colors.textSecondary.color
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2
        drawCircle(ring, radius = r - 1.dp.toPx(), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))))
        drawCircle(base, radius = r - 6.dp.toPx())
        val f = fill.value
        if (f > 0f) scale(scale.value * (0.6f + 0.4f * f)) { drawCircle(brand.copy(alpha = f), radius = r - 6.dp.toPx()) }
        val iconSize = r * 0.86f
        val iconColor = if (f > 0.5f) heartOn else heartOff
        translate(center.x - iconSize / 2, center.y - iconSize / 2 + 1.dp.toPx()) {
            when (icon) {
                SealIcon.Heart -> drawHeart(iconSize, iconColor, filled = f > 0.5f)
                SealIcon.Check -> drawCheck(iconSize, if (f > 0.5f) heartOn else heartOff)
                SealIcon.Flame -> drawFlame(iconSize, iconColor)
                SealIcon.None -> Unit
            }
        }
        drawBurst(burst.value, r, heartOn)
    }
}

/** What a stamp holds inside. */
enum class SealIcon { Heart, Check, Flame, None }

/** A day of the streak on the week's path. */
enum class StreakDay { Done, Missed, Today, TodayPending, Future }

/** How many days of [this] week already have something done (today included, if already met): the lit stops. */
fun List<StreakDay>.doneCount(): Int = count { it == StreakDay.Done || it == StreakDay.Today }

/**
 * "Your consistency": the days in a row and the best streak on top, and the week (Monday to Sunday) as a path of stamps:
 * the days done stamped with a check mark, today the biggest with the flame, and what is missing dotted. The line is solid
 * up to today and dotted afterwards.
 *
 * With [celebrate] (today just added up; once a day) the card comes in, the line advances to today, today's stamp is
 * pressed (bigger, with sparkles and a ripple) and the number counts up. If it is also a [record] (the streak decides it,
 * `StreakInfo.isRecord`), "Your best" says "New record!". With [lit] (today was already met) the card is lit:
 * night and accent.
 */
@Composable
fun KeelStreakPath(
    streak: Int,
    best: Int,
    week: List<StreakDay>,
    celebrate: Boolean,
    modifier: Modifier = Modifier,
    lit: Boolean = false,
    record: Boolean = false,
) {
    // Met ([lit]): the card lights up with the dark colors (night and accent), in both themes.
    val palette = if (lit) KeelTheme.darkColors else KeelTheme.colors
    CompositionLocalProvider(LocalKeelColors provides palette) {
        StreakPathBody(streak, best, week, celebrate, lit, celebrate && record, modifier)
    }
}

@Composable
private fun StreakPathBody(streak: Int, best: Int, week: List<StreakDay>, celebrate: Boolean, lit: Boolean, record: Boolean, modifier: Modifier = Modifier) {
    require(week.size == 7) { "A week has 7 days" }
    val colors = KeelTheme.colors
    val motion = KeelTheme.motion
    val todayIndex = week.indexOfFirst { it == StreakDay.Today || it == StreakDay.TodayPending }.takeIf { it >= 0 } ?: 6
    val progress = remember { Animatable(if (celebrate && motion.moves) (todayIndex - 1).coerceAtLeast(0).toFloat() else todayIndex.toFloat()) }
    var todayStamped by remember { mutableStateOf(!celebrate || !motion.moves) }
    LaunchedEffect(celebrate) {
        if (!celebrate || !motion.moves) return@LaunchedEffect
        kotlinx.coroutines.delay(300)
        progress.animateTo(todayIndex.toFloat(), tween(380))
        todayStamped = true
    }
    val shown = rememberCountUp(streak, from = if (celebrate) (streak - 1).coerceAtLeast(0) else streak)
    Column(
        modifier.fillMaxWidth().then(if (celebrate) Modifier.appearIn(0) else Modifier).clip(RoundedCornerShape(18.dp))
            .background(colors.surface.color).padding(horizontal = Spacing.m, vertical = 14.dp)
            .then(if (lit) Modifier.testTag("streak.path-on") else Modifier.testTag("streak.path")),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Texts.Design.Streak.days(shown), style = KeelTheme.typography.titleSmall, color = colors.textPrimary.color, modifier = Modifier.weight(1f))
            Text(
                if (record) Texts.Design.Streak.newRecord else Texts.Design.Streak.best(maxOf(best, streak)),
                style = KeelTheme.typography.bodySmall,
                color = if (record) colors.onReaction.color else colors.textAccent.color,
                modifier = Modifier.clip(RoundedCornerShape(50)).then(if (record) Modifier.background(colors.reaction.color) else Modifier).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        BoxWithConstraints(Modifier.fillMaxWidth().height(70.dp)) {
            val inset = 16.dp
            val step = (maxWidth - inset * 2) / 6
            val solid = colors.textAccent.color
            val dashed = colors.border.color
            Canvas(Modifier.fillMaxWidth().height(48.dp)) {
                val y = 24.dp.toPx()
                val x0 = inset.toPx()
                val stepPx = step.toPx()
                drawLine(dashed, Offset(x0, y), Offset(x0 + stepPx * 6, y), strokeWidth = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
                drawLine(solid, Offset(x0, y), Offset(x0 + stepPx * progress.value, y), strokeWidth = 3.dp.toPx())
            }
            val letters = Texts.Design.Calendar.run { listOf(mondayLetter, tuesdayLetter, wednesdayLetter, thursdayLetter, fridayLetter, saturdayLetter, sundayLetter) }
            week.forEachIndexed { i, day ->
                val today = i == todayIndex
                val d = if (today) 48.dp else 32.dp
                Column(
                    Modifier.offset(x = inset + step * i - 24.dp).width(48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        when (day) {
                            StreakDay.Done -> KeelSeal(true, size = d, icon = SealIcon.Check)
                            StreakDay.Today -> TodaySeal(todayStamped, d)
                            StreakDay.TodayPending -> KeelSeal(false, size = d, icon = SealIcon.Flame)
                            StreakDay.Missed, StreakDay.Future -> KeelSeal(false, size = d, icon = SealIcon.None)
                        }
                    }
                    Text(
                        letters[i],
                        style = KeelTheme.typography.labelSmall,
                        color = if (day == StreakDay.Future || day == StreakDay.Missed) colors.textSecondary.color.copy(alpha = 0.6f) else colors.textPrimary.color,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Today's stamp: accent color with the flame; it is pressed when [stamped] becomes true. */
@Composable
private fun TodaySeal(stamped: Boolean, size: Dp) {
    val colors = KeelTheme.colors
    val motion = KeelTheme.motion
    val scale = remember { Animatable(if (stamped) 1f else 0f) }
    val burst = remember { Animatable(1f) }
    LaunchedEffect(stamped) {
        if (!stamped || scale.value >= 1f) return@LaunchedEffect
        if (!motion.moves) { scale.snapTo(1f); return@LaunchedEffect }
        launch { burst.snapTo(0f); burst.animateTo(1f, tween(MotionDurations.CELEBRATE, delayMillis = 140)) }
        scale.snapTo(1.9f)
        scale.animateTo(1f, keyframes { durationMillis = 520; 0.84f at 260; 1.06f at 400; 1f at 520 })
    }
    val ring = colors.textAccent.color
    val gold = colors.reaction.color
    val ink = colors.onReaction.color
    val base = colors.background.color
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        drawCircle(ring, radius = r - 1.dp.toPx(), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))))
        drawCircle(base, radius = r - 6.dp.toPx())
        val s = scale.value
        if (s > 0f) {
            scale(s) { drawCircle(gold, radius = r - 6.dp.toPx()) }
            val iconSize = r * 0.9f
            translate(center.x - iconSize / 2, center.y - iconSize / 2) { scale(s.coerceAtMost(1.2f), Offset(iconSize / 2, iconSize / 2)) { drawFlame(iconSize, ink) } }
        }
        drawBurst(burst.value, r, gold)
    }
}

// ---------- Drawings (in a box of side [s]) ----------

/**
 * When pressed: a ripple that opens from the stamp and eight sparkles that come out and fade ([b] from 0 to 1; outside
 * that range it draws nothing). It is drawn outside the stamp: whoever uses it does not clip it.
 */
private fun DrawScope.drawBurst(b: Float, r: Float, color: Color) {
    if (b !in 0.001f..0.999f) return
    drawCircle(color.copy(alpha = 0.55f * (1f - b)), radius = r * (0.9f + 0.9f * b), style = Stroke(3.dp.toPx() * (1f - b)))
    for (i in 0 until 8) {
        val a = i / 8f * 2 * PI - PI / 2
        val d = r * 0.5f + r * 1.15f * b
        val dot = (if (i % 2 == 0) 3.dp else 2.dp).toPx() * (1f - 0.6f * b)
        drawCircle(color.copy(alpha = 1f - b), radius = dot, center = Offset(center.x + (cos(a) * d).toFloat(), center.y + (sin(a) * d).toFloat()))
    }
}

private fun DrawScope.drawHeart(s: Float, color: Color, filled: Boolean) {
    val p = Path().apply {
        moveTo(s * 0.5f, s * 0.88f)
        cubicTo(s * 0.18f, s * 0.66f, s * 0.04f, s * 0.48f, s * 0.04f, s * 0.32f)
        cubicTo(s * 0.04f, s * 0.15f, s * 0.17f, s * 0.06f, s * 0.3f, s * 0.06f)
        cubicTo(s * 0.4f, s * 0.06f, s * 0.47f, s * 0.12f, s * 0.5f, s * 0.2f)
        cubicTo(s * 0.53f, s * 0.12f, s * 0.6f, s * 0.06f, s * 0.7f, s * 0.06f)
        cubicTo(s * 0.83f, s * 0.06f, s * 0.96f, s * 0.15f, s * 0.96f, s * 0.32f)
        cubicTo(s * 0.96f, s * 0.48f, s * 0.82f, s * 0.66f, s * 0.5f, s * 0.88f)
        close()
    }
    if (filled) drawPath(p, color) else drawPath(p, color, style = Stroke(s * 0.09f))
}

private fun DrawScope.drawCheck(s: Float, color: Color) {
    val p = Path().apply { moveTo(s * 0.2f, s * 0.52f); lineTo(s * 0.42f, s * 0.72f); lineTo(s * 0.8f, s * 0.3f) }
    drawPath(p, color, style = Stroke(s * 0.12f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
}

private fun DrawScope.drawFlame(s: Float, color: Color) {
    val p = Path().apply {
        moveTo(s * 0.5f, s * 0.04f)
        cubicTo(s * 0.56f, s * 0.24f, s * 0.82f, s * 0.36f, s * 0.82f, s * 0.6f)
        cubicTo(s * 0.82f, s * 0.8f, s * 0.68f, s * 0.95f, s * 0.5f, s * 0.95f)
        cubicTo(s * 0.32f, s * 0.95f, s * 0.18f, s * 0.8f, s * 0.18f, s * 0.62f)
        cubicTo(s * 0.18f, s * 0.48f, s * 0.26f, s * 0.38f, s * 0.34f, s * 0.32f)
        cubicTo(s * 0.35f, s * 0.42f, s * 0.4f, s * 0.5f, s * 0.47f, s * 0.53f)
        cubicTo(s * 0.44f, s * 0.36f, s * 0.44f, s * 0.2f, s * 0.5f, s * 0.04f)
        close()
    }
    drawPath(p, color)
}
