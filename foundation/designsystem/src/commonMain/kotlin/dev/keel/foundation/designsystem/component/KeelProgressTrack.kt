package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.motion.rememberFill

/**
 * Rounded progress bar: it fills on appearing (from [from]) and follows [fraction] when it changes. It is drawn, not
 * re-measured. It takes whatever width it is given.
 */
@Composable
fun KeelProgressTrack(
    fraction: Float,
    color: Color,
    track: Color,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
    from: Float = 0f,
) {
    val fill = rememberFill(fraction.coerceIn(0f, 1f), from)
    Box(
        modifier.height(height).clip(RoundedCornerShape(percent = 50)).background(track).drawBehind {
            drawRoundRect(color, size = size.copy(width = size.width * fill), cornerRadius = CornerRadius(size.height / 2))
        },
    )
}
