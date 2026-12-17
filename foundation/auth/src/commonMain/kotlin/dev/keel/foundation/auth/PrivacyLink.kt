package dev.keel.foundation.auth

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import dev.keel.foundation.common.PrivacyPolicy
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color

/**
 * "[before] privacy notice." with the notice as a link to the public policy ([PrivacyPolicy.URL]): on sign-in and
 * sign-up, so it can be read before giving a name and email.
 */
@Composable
fun PrivacyLink(before: String, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    val text = buildAnnotatedString {
        append(before)
        withLink(
            LinkAnnotation.Url(
                PrivacyPolicy.URL,
                TextLinkStyles(SpanStyle(color = colors.actionPrimary.color, textDecoration = TextDecoration.Underline)),
            ),
        ) { append(Texts.Auth.privacyNotice) }
        append(".")
    }
    Text(
        text,
        style = KeelTheme.typography.bodySmall,
        color = colors.textSecondary.color,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}
