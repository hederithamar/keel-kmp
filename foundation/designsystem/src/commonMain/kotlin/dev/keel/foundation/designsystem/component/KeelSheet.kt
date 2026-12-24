package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.layout.windowSize

import androidx.compose.ui.semantics.Role

import androidx.compose.foundation.clickable

import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SheetValue
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.model.ButtonModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import kotlinx.coroutines.launch

/**
 * Sheet that rises from the bottom (on top of `ModalBottomSheet`), always fully open: the handle, the [title] in the theme's
 * serif and an "×" to close (without [title], only the handle), which lowers it animated before calling [onDismiss] (it also closes by swiping or
 * tapping outside). With [fullHeight] the content takes the whole height (a list to search: it can use `weight`); otherwise,
 * only what it needs (a few options). `surface` background; a list of `surface` cards asks for [containerColor] `background` so they stand out.
 *
 * It is the app's only sheet: all rise the same, open fully and lower the same.
 * The exception is [peek] (a reference tapped in a text): it opens at half screen with the essentials and, when swiped up, takes
 * the whole height (the reader); its content must take the whole height ([fullHeight] is taken for granted). [onExpand] reports
 * when it goes from half screen to full height and back, so the content changes from glance to reader.
 * On large screens (600 or more) it opens as a window in the center, up to 480 wide (the peek one, already full).
 * [titleAction] goes next to the title, before the "×" (the reader's "Aa"). With [onTitleClick] the title is tappable and carries "▾"
 * ("Center ▾" opens the sheet to switch branch).
 *
 * Without a [title], [eyebrow] puts a short line in its place, next to the "×", for a sheet whose content has its own title.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeelSheet(
    onDismiss: () -> Unit,
    title: String?,
    modifier: Modifier = Modifier,
    fullHeight: Boolean = false,
    containerColor: Color = KeelTheme.colors.surface.color,
    peek: Boolean = false,
    onExpand: (expanded: Boolean) -> Unit = {},
    titleAction: (@Composable () -> Unit)? = null,
    onTitleClick: (() -> Unit)? = null,
    eyebrow: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Large screens: the sheet opens as a window in the center.
    if (windowSize().wide) {
        KeelSheetWindow(onDismiss, title, fullHeight || peek, containerColor, titleAction, onTitleClick, modifier, eyebrow, content)
        if (peek) {
            val expand by rememberUpdatedState(onExpand)
            LaunchedEffect(Unit) { expand(true) }
        }
        return
    }
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = !peek)
    if (peek) {
        val expand by rememberUpdatedState(onExpand)
        // The target, not the current value: the content changes as soon as the finger passes halfway, not at the end.
        LaunchedEffect(state) { snapshotFlow { state.targetValue == SheetValue.Expanded }.distinctUntilChanged().collect { expand(it) } }
    }
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = state,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = containerColor,
    ) {
        Column(
            Modifier
                // The sheet is another window: without this, on Android its testTags do not arrive as ids for the automated tests.
                .testTagsAsIds()
                .fillMaxWidth()
                .then(if (fullHeight || peek) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = Spacing.m)
                .navigationBarsPadding()
                // The peek one ends in its own footer (previous and next): no extra space below.
                .padding(bottom = if (peek) 0.dp else Spacing.l),
        ) {
            if (title != null || eyebrow != null) SheetTitle(title, eyebrow, titleAction, onTitleClick, onClose = { scope.launch { state.hide() }.invokeOnCompletion { onDismiss() } })
            content()
        }
    }
}

/**
 * [KeelSheet] on a large screen: a window in the center up to 480 wide over the dimmed screen; it closes with
 * the "×", by tapping outside or with "back". With [fullHeight], it takes almost the whole height (a list to search).
 */
@Composable
private fun KeelSheetWindow(
    onDismiss: () -> Unit,
    title: String?,
    fullHeight: Boolean,
    containerColor: Color,
    titleAction: (@Composable () -> Unit)?,
    onTitleClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(modifier.fillMaxSize().padding(Spacing.l), contentAlignment = Alignment.Center) {
            val maxHeight = maxHeight
            Column(
                Modifier
                    .testTagsAsIds()
                    .widthIn(max = SheetWindowWidth)
                    .fillMaxWidth()
                    .then(if (fullHeight) Modifier.height(minOf(maxHeight, SheetWindowMaxHeight)) else Modifier.heightIn(max = maxHeight))
                    .clip(RoundedCornerShape(24.dp))
                    .background(containerColor)
                    .padding(horizontal = Spacing.m)
                    .padding(top = Spacing.m, bottom = Spacing.l),
            ) {
                if (title != null || eyebrow != null) SheetTitle(title, eyebrow, titleAction, onTitleClick, onClose = onDismiss)
                content()
            }
        }
    }
}

private val SheetWindowWidth = 480.dp
private val SheetWindowMaxHeight = 760.dp

/** The sheet's title in the theme's serif, its action and the "×". */
@Composable
private fun SheetTitle(title: String?, eyebrow: String?, titleAction: (@Composable () -> Unit)?, onTitleClick: (() -> Unit)?, onClose: () -> Unit) {
    val colors = KeelTheme.colors
    Row(Modifier.fillMaxWidth().padding(bottom = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        // With [onTitleClick] the whole row up to the actions is tappable, not just the name (with "Ruth 1" it would be a small target).
        Row(
            Modifier.weight(1f)
                .then(
                    if (onTitleClick != null) {
                        Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onTitleClick).testTag("sheet.title")
                    } else {
                        Modifier
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (title != null) {
                Text(
                    title,
                    style = KeelTheme.typography.titleLarge,
                    color = colors.textPrimary.color,
                    modifier = Modifier.semantics { heading() },
                )
            } else if (eyebrow != null) {
                KeelEyebrow(eyebrow, Modifier.semantics { heading() })
            }
            if (onTitleClick != null) Icon(KeelIcons.ChevronDown, contentDescription = null, tint = colors.textPrimary.color, modifier = Modifier.padding(start = Spacing.xs).size(20.dp))
        }
        titleAction?.invoke()
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = Texts.Common.close, tint = colors.textSecondary.color)
        }
    }
}

/**
 * Fixed bar at the foot of a screen with its main action ([primary], e.g. "Save") and, if there is one, a secondary on
 * the left ([secondary], e.g. "Back") that takes a third of the width (at most 120). `surface` background and it respects
 * the system navigation bar.
 */
@Composable
fun KeelBottomActions(
    primary: ButtonModel,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    secondary: ButtonModel? = null,
    onSecondary: () -> Unit = {},
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .background(KeelTheme.colors.surface.color)
            .padding(horizontal = Spacing.m)
            .padding(top = 12.dp)
            .navigationBarsPadding()
            .padding(bottom = Spacing.l),
    ) {
        // Weight 1 to 2, but the secondary does not grow past 120: on wide screens the rest goes to the primary.
        val secondaryWidth = minOf((maxWidth - Spacing.s) / 3, 120.dp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            secondary?.let {
                KeelButton(it, onSecondary, Modifier.width(secondaryWidth).testTag(TAG_SECONDARY))
                Spacer(Modifier.width(Spacing.s))
            }
            KeelButton(primary, onPrimary, Modifier.weight(1f).testTag(TAG_PRIMARY))
        }
    }
}

/** The ids of [KeelBottomActions]'s buttons for the tests (`id: "actions.primary"`). */
const val TAG_PRIMARY = "actions.primary"
const val TAG_SECONDARY = "actions.secondary"

/**
 * Blurs from more to less going down: what peeks in and follows while scrolling (the start of the chapter in the reference
 * peek). [amount] 1 blurs fully; 0 leaves it as is.
 */
fun Modifier.fadeDown(amount: Float = 1f): Modifier =
    if (amount <= 0f) this else graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Black.copy(alpha = 1f - amount))), blendMode = BlendMode.DstIn)
    }
