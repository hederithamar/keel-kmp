package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.common.Texts
import dev.keel.foundation.designsystem.model.LiveCardModel
import dev.keel.foundation.designsystem.motion.pressScale
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color

/**
 * A live broadcast as an entry point: light card with a border; on top the red "LIVE" pill
 * and the time; in the middle the title; below the platforms and the "Watch now" button with ▶. It carries no
 * player: the whole card opens the Live screen. It reacts to touch ([pressScale]).
 */
@Composable
fun KeelLiveCard(model: LiveCardModel, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val shape = RoundedCornerShape(KeelTheme.shapes.large.dp)
    val press = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .pressScale(press)
            .clip(shape)
            .background(colors.surface.color)
            .border(1.dp, colors.border.color, shape)
            .clickable(interactionSource = press, indication = LocalIndication.current, enabled = onClick != null, role = Role.Button) {
                onClick?.invoke()
            }
            .padding(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            KeelLivePill(label = model.liveLabel)
            model.meta?.let { Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color) }
        }
        Text(model.title, style = KeelTheme.typography.titleLarge, color = colors.textPrimary.color, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                model.platforms.forEach { KeelPlatformMark(it) }
                model.platformsLabel?.let {
                    Text(it, style = KeelTheme.typography.bodySmall, color = colors.textSecondary.color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            LiveCta(model)
        }
    }
}

/**
 * The card's button: "▶ Watch now" (or "Manage"). Public so a project's own live banner or screen uses the same
 * button as the card.
 */
@Composable
fun LiveCta(model: LiveCardModel, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Row(
        modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(colors.actionPrimary.color)
            .padding(horizontal = Spacing.m - 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // "play" is filled (▶); the others, line.
        val icon = if (model.ctaIcon == "play") KeelIcons.PlayFilled else KeelIcons.named(model.ctaIcon) ?: KeelIcons.PlayFilled
        Icon(icon, contentDescription = null, tint = colors.onActionPrimary.color, modifier = Modifier.size(16.dp))
        Text(model.ctaLabel, style = KeelTheme.typography.labelLarge, color = colors.onActionPrimary.color)
    }
}

/** The red "LIVE" pill with its dot (the Live screen also uses it). */
@Composable
fun KeelLivePill(modifier: Modifier = Modifier, label: String = Texts.Design.live) {
    Row(
        modifier.clip(RoundedCornerShape(percent = 50)).background(LiveRed).padding(horizontal = Spacing.s, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
        Text(label.uppercase(), style = KeelTheme.text.eyebrow, color = Color.White)
    }
}

/**
 * The "LIVE" red, the same in light and dark: it is the universal signal of a broadcast, like the platforms'
 * marks (not the `error` role, which in dark is pink and looked orange). Public for a project's own live pieces.
 */
val LiveRed = Color(0xFFB3261E)

/**
 * Each platform's mark with its official shape and colors (YouTube's and Facebook's identity, not design
 * system tokens). The shapes are from Simple Icons (CC0).
 */
@Composable
fun KeelPlatformMark(platform: String, modifier: Modifier = Modifier, height: Dp = 13.dp) {
    when (platform) {
        // YouTube's is wider than tall; Facebook's, round and a little taller so they weigh the same.
        "youtube" -> Icon(YouTubeLogo, contentDescription = "YouTube", tint = Color.Unspecified, modifier = modifier.width(height * 24f / 16.91f).height(height)) // fixed-text: brand name, the same in every language
        "facebook" -> Icon(FacebookLogo, contentDescription = "Facebook", tint = Color.Unspecified, modifier = modifier.size(height + 3.dp)) // fixed-text: brand name, the same in every language
        else -> Spacer(modifier.size(0.dp))
    }
}

private val YouTubeRed = Color(0xFFFF0000)
private val FacebookBlue = Color(0xFF0866FF)

/** The red button with the white triangle (cropped to its height: 24 × 16.91). */
private val YouTubeLogo: ImageVector by lazy {
    ImageVector.Builder(name = "youtube", defaultWidth = 24.dp, defaultHeight = 16.91.dp, viewportWidth = 24f, viewportHeight = 16.91f)
        .addGroup(translationY = -3.545f)
        .addPath(
            addPathNodes(
                "M23.498 6.186a3.016 3.016 0 0 0-2.122-2.136C19.505 3.545 12 3.545 12 3.545s-7.505 0-9.377.505A3.017 3.017 0 0 0 " +
                    ".502 6.186C0 8.07 0 12 0 12s0 3.93.502 5.814a3.016 3.016 0 0 0 2.122 2.136c1.871.505 9.376.505 9.376.505s7.505 0 " +
                    "9.377-.505a3.015 3.015 0 0 0 2.122-2.136C24 15.93 24 12 24 12s0-3.93-.502-5.814z",
            ),
            fill = SolidColor(YouTubeRed),
        )
        .addPath(addPathNodes("M9.545 15.568V8.432L15.818 12l-6.273 3.568z"), fill = SolidColor(Color.White))
        .clearGroup()
        .build()
}

/** The blue circle with the "f": a white disc underneath makes the "f" look white on a dark background too. */
private val FacebookLogo: ImageVector by lazy {
    ImageVector.Builder(name = "facebook", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(addPathNodes("M12 0.6a11.4 11.4 0 1 0 0 22.8a11.4 11.4 0 1 0 0-22.8z"), fill = SolidColor(Color.White))
        .addPath(
            addPathNodes(
                "M9.101 23.691v-7.98H6.627v-3.667h2.474v-1.58c0-4.085 1.848-5.978 5.858-5.978.401 0 .955.042 1.468.103a8.68 8.68 0 0 1 " +
                    "1.141.195v3.325a8.623 8.623 0 0 0-.653-.036 26.805 26.805 0 0 0-.733-.009c-.707 0-1.259.096-1.675.309a1.686 1.686 0 0 " +
                    "0-.679.622c-.258.42-.374.995-.374 1.752v1.297h3.919l-.386 2.103-.287 1.564h-3.246v8.245C19.396 23.238 24 18.179 24 " +
                    "12.044c0-6.627-5.373-12-12-12s-12 5.373-12 12c0 5.628 3.874 10.35 9.101 11.647Z",
            ),
            fill = SolidColor(FacebookBlue),
        )
        .build()
}
