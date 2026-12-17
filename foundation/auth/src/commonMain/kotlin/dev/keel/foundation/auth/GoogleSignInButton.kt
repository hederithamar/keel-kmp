// Material directly on purpose: the Google button follows Google's brand rules, not the app's.
@file:Suppress("MaterialOutsideDesignSystem")

package dev.keel.foundation.auth

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.keel.foundation.designsystem.component.KeelSpinner
import dev.keel.foundation.designsystem.component.rememberSpinner
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import kotlinx.coroutines.launch

/**
 * "Continue with Google" in Google's standard style (neutral light theme): white background, gray border,
 * the colored "G" logo and dark gray text. Colors and logo are not changed (Google brand guidelines).
 */
@Composable
fun GoogleSignInButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = Texts.Auth.continueWithGoogle,
    loading: Boolean = false,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(percent = 50),
        border = BorderStroke(1.dp, GoogleStroke),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White,
            contentColor = GoogleText,
            disabledContainerColor = Color.White,
            disabledContentColor = GoogleText.copy(alpha = 0.38f),
        ),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        val spinner = rememberSpinner(loading)
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (spinner.visible) {
                KeelSpinner(spinner, color = GoogleText, size = 18.dp)
            } else {
                Image(GoogleLogo, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.25.sp)
    }
}

/** "— or sign in with —" separator between the form and the external providers. */
@Composable
fun AuthDivider(text: String, modifier: Modifier = Modifier) {
    val line = KeelTheme.colors.border.color
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        HorizontalDivider(Modifier.weight(1f), color = line)
        Text(text, style = KeelTheme.typography.bodySmall, color = KeelTheme.colors.textSecondary.color)
        HorizontalDivider(Modifier.weight(1f), color = line)
    }
}

/**
 * A Google button ready for a screen: it opens the platform's account picker and delivers
 * the result. It is not shown (null) if the platform does not support it or [webClientId] is missing.
 */
@Composable
fun GoogleSignInSection(
    webClientId: String?,
    dividerText: String,
    loading: Boolean,
    enabled: Boolean,
    onStart: () -> Unit,
    onResult: (GoogleSignInResult) -> Unit,
    /** false = button first and the divider below (Google above the form, as in today's sign-in). */
    dividerFirst: Boolean = true,
) {
    val launcher = rememberGoogleSignInLauncher(webClientId) ?: return
    val scope = rememberCoroutineScope()
    if (dividerFirst) AuthDivider(dividerText)
    GoogleSignInButton(
        loading = loading,
        enabled = enabled,
        onClick = {
            onStart()
            scope.launch { onResult(launcher.signIn()) }
        },
    )
    if (!dividerFirst) AuthDivider(dividerText)
}

private val GoogleStroke = Color(0xFF747775)
private val GoogleText = Color(0xFF1F1F1F)

/** Google's "G" logo in its four colors (official paths, 48x48 box). */
private val GoogleLogo: ImageVector = ImageVector.Builder(
    name = "GoogleG",
    defaultWidth = 20.dp,
    defaultHeight = 20.dp,
    viewportWidth = 48f,
    viewportHeight = 48f,
).apply {
    path(fill = SolidColor(Color(0xFFEA4335))) {
        moveTo(24f, 9.5f); curveTo(27.54f, 9.5f, 30.71f, 10.72f, 33.21f, 13.1f)
        lineTo(40.06f, 6.25f); curveTo(35.9f, 2.38f, 30.47f, 0f, 24f, 0f)
        curveTo(14.62f, 0f, 6.51f, 5.38f, 2.56f, 13.22f); lineTo(10.54f, 19.41f)
        curveTo(12.43f, 13.72f, 17.74f, 9.5f, 24f, 9.5f); close()
    }
    path(fill = SolidColor(Color(0xFF4285F4))) {
        moveTo(46.98f, 24.55f); curveTo(46.98f, 22.98f, 46.83f, 21.46f, 46.6f, 20f)
        lineTo(24f, 20f); lineTo(24f, 29.02f); lineTo(36.94f, 29.02f)
        curveTo(36.36f, 31.98f, 34.68f, 34.5f, 32.16f, 36.2f); lineTo(39.89f, 42.2f)
        curveTo(44.4f, 38.02f, 46.98f, 31.84f, 46.98f, 24.55f); close()
    }
    path(fill = SolidColor(Color(0xFFFBBC05))) {
        moveTo(10.53f, 28.59f); curveTo(10.05f, 27.14f, 9.77f, 25.6f, 9.77f, 24f)
        curveTo(9.77f, 22.4f, 10.04f, 20.86f, 10.53f, 19.41f); lineTo(2.55f, 13.22f)
        curveTo(0.92f, 16.46f, 0f, 20.12f, 0f, 24f); curveTo(0f, 27.88f, 0.92f, 31.54f, 2.56f, 34.78f)
        lineTo(10.53f, 28.59f); close()
    }
    path(fill = SolidColor(Color(0xFF34A853))) {
        moveTo(24f, 48f); curveTo(30.48f, 48f, 35.93f, 45.87f, 39.89f, 42.19f)
        lineTo(32.16f, 36.19f); curveTo(30.01f, 37.64f, 27.24f, 38.49f, 24f, 38.49f)
        curveTo(17.74f, 38.49f, 12.43f, 34.27f, 10.53f, 28.58f); lineTo(2.55f, 34.77f)
        curveTo(6.51f, 42.62f, 14.62f, 48f, 24f, 48f); close()
    }
}.build()
