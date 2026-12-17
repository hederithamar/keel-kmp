package dev.keel.extras.drawing

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Drawing on a large screen (tablet in landscape and desktop): at the top
 * what belongs to whoever uses it ([top]); in the center the canvas, as large as fits; on the left, floating, the tool
 * bar with undo and redo ([WideToolBar]); on the right, the color bar, three thicknesses and clear all
 * ([WideColorBar]); at the bottom, what belongs to whoever uses it ([bottom]). [accent] marks what is chosen (the color of whoever uses it). Only
 * the tools the canvas knows how to use are included; "More colors" opens all the colors in place of the canvas, as in landscape
 * on the phone ([ProDrawing]).
 */
@Composable
fun WideDrawing(
    pad: Pad,
    actions: PadActions,
    accent: Color,
    top: @Composable () -> Unit,
    bottom: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    view: CanvasView = rememberCanvasView(),
    canvasTag: String = "drawing.canvas",
    guides: Guides? = null,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        top()
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            WideToolBar(pad, actions, accent)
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
            WideColorBar(pad, actions, accent, onMore = { picking = true })
        }
        bottom()
    }
}

/**
 * The floating tool bar: pen, eraser, bucket, line and shapes (a single button: with a shape chosen, tapping it
 * moves to the next: rectangle, circle and triangle); below the divider, undo and redo.
 */
@Composable
private fun WideToolBar(pad: Pad, actions: PadActions, accent: Color) {
    var lastShape by rememberSaveable { mutableStateOf(Tool.Rect) }
    val shape = pad.tool.takeIf { it in SHAPES }
    FloatingBar {
        listOf(Tool.Pen, Tool.Eraser, Tool.Fill, Tool.Line).forEach { t ->
            BarKey(t.label, "drawing.tool.${t.name.lowercase()}", accent, on = pad.tool == t, onClick = { actions.onTool(t) }) { ToolIcon(t, it) }
        }
        val shown = shape ?: lastShape
        BarKey(
            Texts.Drawing.Tools.shapes(shown.label),
            "drawing.tool.shapes",
            accent,
            on = shape != null,
            onClick = {
                val next = if (shape == null) lastShape else SHAPES[(SHAPES.indexOf(shape) + 1) % SHAPES.size]
                lastShape = next
                actions.onTool(next)
            },
        ) { ToolIcon(shown, it) }
        BarRule()
        BarKey(Texts.Drawing.undo, "drawing.undo", accent, enabled = pad.canUndo, onClick = actions.onUndo) { VectorIcon(Icons.AutoMirrored.Filled.Undo, it) }
        BarKey(Texts.Drawing.redo, "drawing.redo", accent, enabled = pad.canRedo, onClick = actions.onRedo) { VectorIcon(Icons.AutoMirrored.Filled.Redo, it) }
    }
}

/** The floating color bar: eight colors (the chosen one, with a ring), "More colors", three thicknesses and clear all. */
@Composable
private fun WideColorBar(pad: Pad, actions: PadActions, accent: Color, onMore: () -> Unit) {
    FloatingBar {
        WIDE_COLORS.forEach { i -> BarSwatch(i, pad, accent, actions.onColor) }
        Box(
            Modifier.size(SWATCH).clip(CircleShape).background(Brush.sweepGradient(RAINBOW)).clickable(role = Role.Button, onClick = onMore)
                .testTag("drawing.more").semantics { contentDescription = Texts.Drawing.moreColors },
        )
        BarRule()
        WIDE_WIDTHS.forEachIndexed { n, i ->
            val on = pad.width == i
            Box(
                Modifier.size(KEY).clip(CircleShape).background(if (on) Glass else Color.Transparent)
                    .selectable(selected = on, role = Role.RadioButton) { actions.onWidth(i) }.testTag("drawing.width.$i")
                    .semantics { contentDescription = wideWidthNames()[n] },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(WIDE_DOTS[n]).clip(CircleShape).background(Color.White)) }
        }
        BarKey(Texts.Drawing.clearAll, "drawing.erase", accent, onClick = actions.onClear) { VectorIcon(Icons.Outlined.Delete, it) }
    }
}

/** The background of the two bars: glass with a light edge and 20 corners; if it does not fit in height, it scrolls. */
@Composable
private fun FloatingBar(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.width(BAR).clip(shape).background(Glass).border(1.dp, Color.White.copy(alpha = 0.25f), shape)
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** A bar button: [on] paints it with [accent]; without [enabled], dimmed. */
@Composable
private fun BarKey(
    label: String,
    tag: String,
    accent: Color,
    onClick: () -> Unit,
    on: Boolean = false,
    enabled: Boolean = true,
    icon: @Composable (Color) -> Unit,
) {
    Box(
        Modifier.size(KEY).clip(RoundedCornerShape(14.dp)).background(if (on) accent else Color.Transparent)
            .selectable(selected = on, enabled = enabled, role = Role.Button, onClick = onClick).testTag(tag).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { icon(if (on) Deep else if (enabled) Color.White else Soft.copy(alpha = 0.5f)) }
}

/** One of the colors (index into [Palette.LEGACY]); the current one, with a ring of [accent]. */
@Composable
private fun BarSwatch(i: Int, pad: Pad, accent: Color, onColor: (Int) -> Unit) {
    val c = Palette.LEGACY[i]
    val on = pad.color == c && pad.tool != Tool.Eraser
    Box(
        Modifier.size(SWATCH).clip(CircleShape).border(if (on) 3.dp else 0.dp, if (on) accent else Color.Transparent, CircleShape)
            .padding(if (on) 5.dp else 0.dp).clip(CircleShape).background(rgb(c))
            .selectable(selected = on, role = Role.RadioButton) { onColor(c) }.testTag("drawing.color.$i")
            .semantics { contentDescription = Palette.NAMES[i] },
    )
}

@Composable
private fun BarRule() {
    Box(Modifier.width(36.dp).height(1.dp).background(Color.White.copy(alpha = 0.25f)))
}

@Composable
private fun VectorIcon(icon: ImageVector, tint: Color) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
}

private val SHAPES = listOf(Tool.Rect, Tool.Oval, Tool.Triangle)

/** The eight colors of the bar (indices into [Palette.LEGACY]): black, red, orange, yellow, green, blue, purple and brown. */
private val WIDE_COLORS = listOf(0, 1, 6, 3, 2, 4, 9, 7)

/** The three thicknesses (indices into [Sketch.WIDTHS]) and their dot. */
private val WIDE_WIDTHS = listOf(0, Sketch.FINE, Sketch.THICK)
private val WIDE_DOTS: List<Dp> = listOf(6.dp, 11.dp, 17.dp)
private fun wideWidthNames() = listOf(Texts.Drawing.Widths.fine, Texts.Drawing.Widths.medium, Texts.Drawing.Widths.thick)

private val BAR = 68.dp
private val KEY = 48.dp
private val SWATCH = 38.dp
private val RAINBOW = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
