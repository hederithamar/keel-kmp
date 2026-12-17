package dev.keel.extras.drawing

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import kotlin.math.roundToInt

/**
 * Drawing in landscape: on the left the tool rail and the settings rail (thickness, undo, outline or
 * fill, clear); in the center the wide canvas, as large as fits; on the right, narrow, what belongs to whoever uses it ([header]:
 * clock and the word), the colors and what ends the turn ([footer]). "More colors" opens all the colors in place
 * of the canvas. [view] is the same as in the vertical view: the zoom is not lost when rotating.
 */
@Composable
fun ProDrawing(
    pad: Pad,
    actions: PadActions,
    modifier: Modifier = Modifier,
    view: CanvasView = rememberCanvasView(),
    lock: LandscapeLock? = null,
    canvasTag: String = "drawing.canvas",
    header: @Composable ColumnScope.() -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit = {},
    guides: Guides? = null,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Row(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToolRail(pad, actions, onUpright = lock?.takeIf { it.locked }?.let { l -> { l.lock(false) } })
        SettingsRail(pad, actions)
        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
            if (picking) {
                ColorPicker(pad, onPick = actions.onColor, onDone = { picking = false })
            } else {
                SketchCanvas(
                    pad.sketch,
                    Modifier.aspectRatio(Sketch.RATIO, matchHeightConstraintsFirst = true).testTag(canvasTag),
                    pad = pad,
                    onDraw = actions.onDraw,
                    view = view,
                    zoomBadge = true,
                    guides = guides,
                )
            }
        }
        Column(Modifier.width(PANEL).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            header()
            ColorColumn(pad, actions, onMore = { picking = true })
            footer()
        }
    }
}

/**
 * all the colors. The rainbow picks the hue and the square makes it lighter or darker; "This is how it looks" shows the current one
 * and "The ones you used" keeps the custom ones. It is applied by tapping "Done".
 */
@Composable
internal fun ColorPicker(pad: Pad, onPick: (Int) -> Unit, onDone: () -> Unit) {
    val start = remember { Hsv.of(pad.color) }
    var hue by remember { mutableFloatStateOf(start.h) }
    var sat by remember { mutableFloatStateOf(start.s) }
    var value by remember { mutableFloatStateOf(start.v) }
    val chosen = Hsv(hue, sat, value).rgb
    Column(
        Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Color(0xFF2A1F63)).border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Texts.Drawing.Picker.title, style = KeelTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, modifier = Modifier.weight(1f))
            Text(
                Texts.Common.done,
                style = KeelLabel.copy(fontWeight = FontWeight.Bold),
                color = Deep,
                modifier = Modifier.clip(CircleShape).background(Color.White).clickable(role = Role.Button) { onPick(chosen); onDone() }
                    .padding(horizontal = 16.dp, vertical = 6.dp).testTag("drawing.done"),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SaturationValue(hue, sat, value) { s, v -> sat = s; value = v }
                HueBar(hue) { hue = it }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(64.dp).clip(CircleShape).border(3.dp, Color.White, CircleShape).padding(2.dp).clip(CircleShape).background(rgb(chosen)))
                Text(Texts.Drawing.Picker.preview, style = KeelTheme.typography.labelMedium, color = Soft)
            }
        }
        if (pad.recent.isNotEmpty()) {
            Text(Texts.Drawing.Picker.recent, style = KeelTheme.typography.labelMedium, color = Soft)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pad.recent.forEachIndexed { i, c ->
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(rgb(c)).clickable(role = Role.Button) {
                            Hsv.of(c).let { hue = it.h; sat = it.s; value = it.v }
                        }.testTag("drawing.used.$i"),
                    )
                }
            }
        }
        Text(
            Texts.Drawing.Picker.hint,
            style = KeelTheme.typography.bodySmall,
            color = Soft,
            textAlign = TextAlign.Start,
        )
    }
}

/** The square: more intense to the right, darker toward the bottom. */
@Composable
private fun SaturationValue(hue: Float, sat: Float, value: Float, onChange: (Float, Float) -> Unit) {
    Canvas(
        Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp)).testTag("drawing.frame")
            .pointerInput(Unit) { track { p -> onChange((p.x / size.width).coerceIn(0f, 1f), 1f - (p.y / size.height).coerceIn(0f, 1f)) } },
    ) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val at = Offset(sat * size.width, (1 - value) * size.height)
        drawCircle(Color.hsv(hue, sat, value), 10.dp.toPx(), at)
        drawCircle(Color.White, 11.dp.toPx(), at, style = Stroke(3.dp.toPx()))
    }
}

/** The hue rainbow. */
@Composable
private fun HueBar(hue: Float, onChange: (Float) -> Unit) {
    Canvas(
        Modifier.fillMaxWidth().height(24.dp).clip(CircleShape).testTag("drawing.tone")
            .pointerInput(Unit) { track { p -> onChange((p.x / size.width).coerceIn(0f, 1f) * 360f) } },
    ) {
        drawRect(Brush.horizontalGradient(HUES))
        val at = Offset(hue / 360f * size.width, size.height / 2)
        drawCircle(Color.White, size.height / 2 - 1.dp.toPx(), at, style = Stroke(3.dp.toPx()))
    }
}

/** Follows the finger from touch to release. */
private suspend fun PointerInputScope.track(onAt: (Offset) -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        onAt(down.position)
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            change.consume()
            onAt(change.position)
        }
    }
}

/** A color as hue (0 to 360), intensity and brightness (0 to 1). */
internal data class Hsv(val h: Float, val s: Float, val v: Float) {
    val rgb: Int
        get() {
            val c = Color.hsv(h.coerceIn(0f, 359.99f), s, v)
            return ((c.red * 255).roundToInt() shl 16) or ((c.green * 255).roundToInt() shl 8) or (c.blue * 255).roundToInt()
        }

    companion object {
        fun of(rgb: Int): Hsv {
            val r = (rgb shr 16 and 0xFF) / 255f
            val g = (rgb shr 8 and 0xFF) / 255f
            val b = (rgb and 0xFF) / 255f
            val max = maxOf(r, g, b)
            val d = max - minOf(r, g, b)
            val h = when {
                d == 0f -> 0f
                max == r -> 60f * (((g - b) / d) % 6f)
                max == g -> 60f * ((b - r) / d + 2f)
                else -> 60f * ((r - g) / d + 4f)
            }
            return Hsv((h + 360f) % 360f, if (max == 0f) 0f else d / max, max)
        }
    }
}

private val HUES = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)

/** The width of the right column. */
private val PANEL = 148.dp
