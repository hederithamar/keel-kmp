package dev.keel.extras.drawing

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The drawing tools: the compact bar of the vertical view and
 * the pieces of the landscape panel. They sit on a dark background (the color of whoever uses them): white text and glass.
 */

/** What is done with the canvas and its tools. Each one calls the [Pad] method of the same name. */
class PadActions(
    val onDraw: (List<Int>) -> Unit,
    val onTool: (Tool) -> Unit,
    val onColor: (Int) -> Unit,
    val onWidth: (Int) -> Unit,
    val onFill: (Boolean) -> Unit,
    val onUndo: () -> Unit,
    val onRedo: () -> Unit,
    val onClear: () -> Unit,
)

/**
 * undo, eraser and "Clear all" with "Fine · Thick" in one row; below, the 12 colors in two rows (the chosen one,
 * with a ring). The extra tools (shapes, all colors, zoom) are in landscape.
 */
@Composable
fun CompactTools(pad: Pad, actions: PadActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassKey(Texts.Drawing.undo, "drawing.undo", enabled = pad.canUndo, onClick = actions.onUndo) { UndoIcon(it, redo = false) }
            GlassKey(Texts.Drawing.Tools.eraser, "drawing.eraser", on = pad.tool == Tool.Eraser, onClick = { actions.onTool(if (pad.tool == Tool.Eraser) Tool.Pen else Tool.Eraser) }) {
                ToolIcon(Tool.Eraser, it)
            }
            ClearAll(actions.onClear)
            Spacer(Modifier.weight(1f))
            Segmented(listOf(Texts.Drawing.Widths.fine, Texts.Drawing.Widths.thick), if (pad.thick) 1 else 0, listOf("drawing.thin", "drawing.thick"), 66.dp) { actions.onWidth(if (it == 1) Sketch.THICK else Sketch.FINE) }
        }
        Palette.ROWS.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { i -> Swatch(i, pad, 36.dp, actions.onColor) }
            }
        }
    }
}

/** the tool rail (with the bucket under the pen), as tall as the canvas. With the screen locked in landscape, "Back to portrait" goes at the bottom. */
@Composable
internal fun ToolRail(pad: Pad, actions: PadActions, modifier: Modifier = Modifier, onUpright: (() -> Unit)? = null) {
    Column(
        modifier.width(52.dp).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Glass).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tool.entries.forEach { t ->
            val on = pad.tool == t
            Box(
                Modifier.size(42.dp, 32.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Color.White else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton) { actions.onTool(t) }.testTag("drawing.tool.${t.name.lowercase()}")
                    .semantics { contentDescription = t.label },
                contentAlignment = Alignment.Center,
            ) { ToolIcon(t, if (on) Deep else Color.White) }
        }
        if (onUpright != null) {
            Box(
                Modifier.size(42.dp, 32.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onUpright)
                    .testTag("drawing.vertical").semantics { contentDescription = Texts.Drawing.backToPortrait },
                contentAlignment = Alignment.Center,
            ) { Text("⟲", style = KeelLabel, color = Soft) }
        }
    }
}

/**
 * the settings rail, next to the tools one: the four thicknesses, undo and redo, "Outline" or "Fill"
 * (for shapes) and, at the bottom, "Clear all".
 */
@Composable
internal fun SettingsRail(pad: Pad, actions: PadActions, modifier: Modifier = Modifier) {
    Column(
        modifier.width(52.dp).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(Glass.copy(alpha = 0.08f)).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Sketch.WIDTHS.indices.forEach { i ->
            RailKey(widthNames()[i], "drawing.width.$i", on = pad.width == i, onClick = { actions.onWidth(i) }) { tint ->
                Box(Modifier.size(DOTS[i]).clip(CircleShape).background(tint))
            }
        }
        RailKey(Texts.Drawing.undo, "drawing.undo", enabled = pad.canUndo, onClick = actions.onUndo) { UndoIcon(it, redo = false) }
        RailKey(Texts.Drawing.redo, "drawing.redo", enabled = pad.canRedo, onClick = actions.onRedo) { UndoIcon(it, redo = true) }
        RailKey(Texts.Drawing.outlined, "drawing.outlined", on = !pad.filled, onClick = { actions.onFill(false) }) { tint ->
            Box(Modifier.size(18.dp).clip(CircleShape).border(2.dp, tint, CircleShape))
        }
        RailKey(Texts.Drawing.filled, "drawing.filled", on = pad.filled, onClick = { actions.onFill(true) }) { tint ->
            Box(Modifier.size(18.dp).clip(CircleShape).background(tint))
        }
        RailKey(Texts.Drawing.clearAll, "drawing.erase", onClick = actions.onClear) { tint -> Text("🗑", style = KeelLabel, color = tint) }
    }
}

/** A rail button (40 × 32): [on] paints it white; without [enabled], dimmed. */
@Composable
private fun RailKey(label: String, tag: String, onClick: () -> Unit, on: Boolean = false, enabled: Boolean = true, icon: @Composable (Color) -> Unit) {
    Box(
        Modifier.size(40.dp, 32.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Color.White else Color.Transparent)
            .selectable(selected = on, enabled = enabled, role = Role.Button, onClick = onClick).testTag(tag).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { icon(if (on) Deep else if (enabled) Color.White else Soft.copy(alpha = 0.5f)) }
}

/** the 12 colors three at a time (the current one, with a ring) and "More", which opens all the colors. */
@Composable
internal fun ColumnScope.ColorColumn(pad: Pad, actions: PadActions, onMore: () -> Unit) {
    Palette.ROWS.flatten().chunked(COLUMNS).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            row.forEach { i -> Swatch(i, pad, 30.dp, actions.onColor) }
        }
    }
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).clickable(role = Role.Button, onClick = onMore).testTag("drawing.more").padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.padding(start = 6.dp).size(26.dp).clip(CircleShape).background(Brush.sweepGradient(RAINBOW)))
        Text(Texts.Drawing.moreColors, style = KeelLabel, color = Soft, maxLines = 1)
    }
}

@Composable
private fun ClearAll(onClear: () -> Unit) {
    Text(
        Texts.Drawing.clearAll,
        style = KeelLabel,
        color = Soft,
        modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClear).padding(8.dp).testTag("drawing.erase"),
    )
}

@Composable
private fun ColumnScope.Caption(text: String) {
    Text(text, style = dev.keel.foundation.designsystem.theme.KeelTheme.typography.labelMedium, color = Soft)
}

/** A square glass button with its icon (undo, redo, eraser); [on] paints it white. */
@Composable
private fun GlassKey(label: String, tag: String, onClick: () -> Unit, enabled: Boolean = true, on: Boolean = false, icon: @Composable (Color) -> Unit) {
    Box(
        Modifier.size(40.dp, 34.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Color.White else Glass)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).testTag(tag).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { icon(if (on) Deep else if (enabled) Color.White else Soft.copy(alpha = 0.5f)) }
}

/** A selector of two or more options in a glass pill (the chosen one, in white). */
@Composable
private fun Segmented(labels: List<String>, selected: Int, tags: List<String>, width: Dp, onPick: (Int) -> Unit) {
    Row(Modifier.clip(CircleShape).background(Glass).padding(3.dp)) {
        labels.forEachIndexed { i, label ->
            val on = i == selected
            Text(
                label,
                style = KeelLabel,
                color = if (on) Deep else Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(width).clip(CircleShape).background(if (on) Color.White else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton) { onPick(i) }.padding(vertical = 5.dp).testTag(tags[i]),
            )
        }
    }
}

/** One of the 12 colors (index into [Palette.LEGACY]); with a ring if it is the current one. */
@Composable
private fun Swatch(i: Int, pad: Pad, size: Dp, onColor: (Int) -> Unit) {
    val c = Palette.LEGACY[i]
    val on = pad.color == c && pad.tool != Tool.Eraser
    Box(
        Modifier.size(size).clip(CircleShape).border(if (on) 3.dp else 0.dp, if (on) Color.White else Color.Transparent, CircleShape)
            .padding(if (on) size / 7 else 2.dp).clip(CircleShape).background(rgb(c))
            .selectable(selected = on, role = Role.RadioButton) { onColor(c) }.testTag("drawing.color.$i")
            .semantics { contentDescription = Palette.NAMES[i] },
    )
}

/** The rail icons (24 × 24, centered). */
@Composable
internal fun ToolIcon(tool: Tool, tint: Color) {
    Canvas(Modifier.size(24.dp)) {
        val u = size.width / 24f
        fun o(x: Float, y: Float) = Offset((12 + x) * u, (12 + y) * u)
        val line = androidx.compose.ui.graphics.drawscope.Stroke(2.2f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        fun poly(p: List<Offset>, fill: Boolean = false) = drawPath(
            androidx.compose.ui.graphics.Path().apply { moveTo(p[0].x, p[0].y); p.drop(1).forEach { lineTo(it.x, it.y) }; close() },
            tint,
            style = if (fill) androidx.compose.ui.graphics.drawscope.Fill else line,
        )
        when (tool) {
            Tool.Pen -> poly(listOf(o(-10f, 8f), o(6f, -8f), o(10f, -4f), o(-6f, 12f)))
            Tool.Fill -> {
                poly(listOf(o(-9f, -1f), o(-1f, -9f), o(8f, 0f), o(0f, 8f)))
                poly(listOf(o(-9f, -1f), o(8f, 0f), o(0f, 8f)), fill = true)
                drawCircle(tint, 2.6f * u, o(9f, 7f))
            }
            Tool.Eraser -> {
                poly(listOf(o(-11f, 1f), o(1f, -11f), o(11f, -1f), o(-1f, 11f)))
                poly(listOf(o(-5f, 7f), o(1f, 1f), o(7f, 7f), o(3f, 11f), o(-1f, 11f)), fill = true)
            }
            Tool.Line -> drawLine(tint, o(-9f, 9f), o(9f, -9f), 2.5f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            Tool.Rect -> poly(listOf(o(-10f, -8f), o(10f, -8f), o(10f, 8f), o(-10f, 8f)))
            Tool.Oval -> drawCircle(tint, 10f * u, o(0f, 0f), style = line)
            Tool.Triangle -> poly(listOf(o(0f, -10f), o(11f, 9f), o(-11f, 9f)))
            Tool.Move -> {
                drawLine(tint, o(0f, -11f), o(0f, 11f), 2f * u)
                drawLine(tint, o(-11f, 0f), o(11f, 0f), 2f * u)
                listOf(o(-4f, -7f) to o(0f, -11f), o(4f, -7f) to o(0f, -11f), o(-4f, 7f) to o(0f, 11f), o(4f, 7f) to o(0f, 11f))
                    .forEach { (a, b) -> drawLine(tint, a, b, 2f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round) }
            }
        }
    }
}

/** The undo arrow (or the redo one, reversed). */
@Composable
private fun UndoIcon(tint: Color, redo: Boolean) {
    Text(if (redo) "↷" else "↶", style = dev.keel.foundation.designsystem.theme.KeelTheme.typography.titleMedium, color = tint)
}

internal fun rgb(c: Int): Color = Color(-0x1000000 or c)

internal val Deep = Color(0xFF1E1446)
internal val Soft = Color.White.copy(alpha = 0.72f)
internal val Glass = Color.White.copy(alpha = 0.12f)
internal val KeelLabel @Composable get() = dev.keel.foundation.designsystem.theme.KeelTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)

private val DOTS = listOf(4.dp, 8.dp, 13.dp, 20.dp)
private const val COLUMNS = 3
/** The names of the four thicknesses, in the current language. */
private fun widthNames() = listOf(Texts.Drawing.Widths.veryFine, Texts.Drawing.Widths.fine, Texts.Drawing.Widths.thick, Texts.Drawing.Widths.veryThick)
private val RAINBOW = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
