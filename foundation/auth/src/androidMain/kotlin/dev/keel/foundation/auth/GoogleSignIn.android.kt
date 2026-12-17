package dev.keel.foundation.auth

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/**
 * Android: Credential Manager with "Sign in with Google" (the system sheet with the phone's accounts).
 * It needs the Activity context, which is why it is taken from the composition.
 */
@Composable
actual fun rememberGoogleSignInLauncher(webClientId: String?): GoogleSignInLauncher? {
    val context = LocalContext.current
    if (webClientId == null) return null
    return remember(context, webClientId) { AndroidGoogleSignInLauncher(context, webClientId) }
}

private class AndroidGoogleSignInLauncher(
    private val context: Context,
    private val webClientId: String,
) : GoogleSignInLauncher {

    override suspend fun signIn(): GoogleSignInResult = try {
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build())
            .build()
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleSignInResult.Success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            GoogleSignInResult.Failure("Unexpected response from Credential Manager: ${credential.type}") // fixed-text: never reaches the screen; sign-in and sign-up show their own message
        }
    } catch (e: GetCredentialCancellationException) {
        GoogleSignInResult.Cancelled
    } catch (e: NoCredentialException) {
        GoogleSignInResult.NoAccount
    } catch (e: GetCredentialException) {
        GoogleSignInResult.Failure(e.message)
    }
}
