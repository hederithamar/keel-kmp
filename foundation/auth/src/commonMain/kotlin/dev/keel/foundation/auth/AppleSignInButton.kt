// Material directly on purpose: the Apple button follows Apple's brand rules, not the app's.
@file:Suppress("MaterialOutsideDesignSystem")

package dev.keel.foundation.auth

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import dev.keel.foundation.designsystem.component.KeelSpinner
import dev.keel.foundation.designsystem.component.rememberSpinner
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * "Continue with Apple" in Apple's black style (Human Interface Guidelines): black background, the logo and text in
 * white, the same height and shape as Google's (Apple asks that it not look lesser than the others). Colors
 * and logo are not changed.
 */
@Composable
fun AppleSignInButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = Texts.Auth.continueWithApple,
    loading: Boolean = false,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Black,
            contentColor = Color.White,
            disabledContainerColor = Color.Black.copy(alpha = 0.6f),
            disabledContentColor = Color.White.copy(alpha = 0.7f),
        ),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        val spinner = rememberSpinner(loading)
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (spinner.visible) {
                KeelSpinner(spinner, color = Color.White, size = 18.dp)
            } else {
                Image(AppleLogo, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.25.sp)
    }
}

/**
 * The provider buttons (Google and Apple) with a single divider. Each one appears only if its platform
 * supports it and it is configured; with none, nothing is drawn.
 */
@Composable
fun ProviderSignInSection(
    googleWebClientId: String?,
    appleEnabled: Boolean,
    siteBaseUrl: String?,
    dividerText: String,
    googleLoading: Boolean,
    appleLoading: Boolean,
    enabled: Boolean,
    onGoogleStart: () -> Unit,
    onGoogleResult: (GoogleSignInResult) -> Unit,
    onAppleStart: () -> Unit,
    onAppleResult: (AppleSignInResult) -> Unit,
    /** false = buttons first and the divider below (above the form, as in today's sign-in). */
    dividerFirst: Boolean = true,
) {
    val google = rememberGoogleSignInLauncher(googleWebClientId)
    val apple = rememberAppleSignInLauncher(appleEnabled, siteBaseUrl)
    if (google == null && apple == null) return
    val scope = rememberCoroutineScope()
    if (dividerFirst) AuthDivider(dividerText)
    if (google != null) {
        GoogleSignInButton(
            loading = googleLoading,
            enabled = enabled,
            onClick = {
                onGoogleStart()
                scope.launch { onGoogleResult(google.signIn()) }
            },
        )
    }
    if (apple != null) {
        AppleSignInButton(
            loading = appleLoading,
            enabled = enabled,
            onClick = {
                onAppleStart()
                scope.launch { onAppleResult(apple.signIn()) }
            },
        )
    }
    if (!dividerFirst) AuthDivider(dividerText)
}

/** The Apple logo (24x24 box). */
private val AppleLogo: ImageVector = ImageVector.Builder(
    name = "AppleLogo",
    defaultWidth = 18.dp,
    defaultHeight = 18.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).addPath(
    pathData = PathParser().parsePathString(
        "M12.152 6.896c-.948 0-2.415-1.078-3.96-1.04-2.04.027-3.91 1.183-4.961 3.014-2.117 3.675-.546 9.103 1.519 " +
            "12.09 1.013 1.454 2.208 3.09 3.792 3.039 1.52-.065 2.09-.987 3.935-.987 1.831 0 2.35.987 3.96.948 " +
            "1.637-.026 2.676-1.48 3.676-2.948 1.156-1.688 1.636-3.325 1.662-3.415-.039-.013-3.182-1.221-3.22-4.857" +
            "-.026-3.04 2.48-4.494 2.597-4.559-1.429-2.09-3.623-2.324-4.39-2.376-2-.156-3.675 1.09-4.61 1.09zM15.53 " +
            "3.83c.843-1.012 1.4-2.427 1.245-3.83-1.207.052-2.662.805-3.532 1.818-.78.896-1.454 2.338-1.273 3.714 " +
            "1.338.104 2.715-.688 3.559-1.701",
    ).toNodes(),
    fill = SolidColor(Color.White),
).build()
