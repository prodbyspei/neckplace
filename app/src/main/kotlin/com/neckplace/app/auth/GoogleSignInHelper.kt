package com.neckplace.app.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult

/**
 * Wraps AndroidX Credential Manager for explicit "Sign in with Google" button flows.
 * Uses [GetSignInWithGoogleOption] first (official Google API for explicit buttons; avoids
 * One Tap cooldown / silent NoCredentialException) and falls back to [GetGoogleIdOption].
 * Resolves `default_web_client_id` dynamically so public CI builds without
 * `google-services.json` still compile cleanly.
 */
object GoogleSignInHelper {
    suspend fun requestGoogleIdToken(activityContext: Context): NecklaceResult<String> {
        val webClientIdRes = activityContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            activityContext.packageName,
        )
        if (webClientIdRes == 0) {
            return NecklaceResult.Failure(
                NecklaceError.InternalError(
                    "Bu derlemede Google giriş yapılandırması (google-services.json) bulunmuyor. " +
                        "Test için Debug Önizleme modunu kullanabilirsin.",
                ),
            )
        }
        val webClientId = activityContext.getString(webClientIdRes).trim()
        if (webClientId.isEmpty()) {
            return NecklaceResult.Failure(
                NecklaceError.InternalError("Google Web Client ID boş yapılandırılmış."),
            )
        }

        val credentialManager = CredentialManager.create(activityContext)

        // 1) Explicit Google Sign-In button flow (recommended over One Tap for buttons)
        val signInButtonOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val primaryAttempt = executeCredentialRequest(
            credentialManager = credentialManager,
            activityContext = activityContext,
            request = GetCredentialRequest.Builder()
                .addCredentialOption(signInButtonOption)
                .build(),
        )
        if (primaryAttempt is NecklaceResult.Success) return primaryAttempt
        if (primaryAttempt is NecklaceResult.Failure && primaryAttempt.error !is NecklaceError.NotFound) {
            return primaryAttempt
        }

        // 2) Secondary fallback using GetGoogleIdOption (some older Play Services versions)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()
        return executeCredentialRequest(
            credentialManager = credentialManager,
            activityContext = activityContext,
            request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build(),
        )
    }

    private suspend fun executeCredentialRequest(
        credentialManager: CredentialManager,
        activityContext: Context,
        request: GetCredentialRequest,
    ): NecklaceResult<String> {
        return try {
            val response = credentialManager.getCredential(
                request = request,
                context = activityContext,
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
                NecklaceResult.Success(googleToken.idToken)
            } else {
                NecklaceResult.Failure(
                    NecklaceError.InvalidRequest("Desteklenmeyen Google oturum yanıtı alındı."),
                )
            }
        } catch (e: GetCredentialCancellationException) {
            val detail = e.message?.trim()?.takeIf { it.isNotEmpty() }
            val message = if (detail != null && !detail.equals("activity is cancelled by the user.", ignoreCase = true)) {
                "Google girişi tamamlanamadı: $detail"
            } else {
                "Google girişi iptal edildi." + if (detail != null) " ($detail)" else ""
            }
            NecklaceResult.Failure(NecklaceError.InvalidRequest(message))
        } catch (e: NoCredentialException) {
            val detail = e.message?.trim()?.takeIf { it.isNotEmpty() }
            val message = buildString {
                append("Google hesabı penceresi açılamadı (NoCredential). ")
                append("SHA-1 yeni eklendiyse birkaç dakika bekleyip tekrar dene")
                if (detail != null) {
                    append(" — detay: ")
                    append(detail)
                } else {
                    append(".")
                }
            }
            NecklaceResult.Failure(NecklaceError.NotFound(message))
        } catch (_: GoogleIdTokenParsingException) {
            NecklaceResult.Failure(
                NecklaceError.InvalidRequest("Google oturum belirteci okunamadı."),
            )
        } catch (e: GetCredentialException) {
            val raw = e.message.orEmpty()
            val friendly = when {
                raw.contains("28444") || raw.contains("DEVELOPER_ERROR", ignoreCase = true) ->
                    "Google OAuth eşleşmesi reddedildi (DEVELOPER_ERROR / SHA-1). Birkaç dakika sonra tekrar dene."
                raw.isNotBlank() -> "${e.type}: $raw"
                else -> "Google girişi tamamlanamadı (${e.type})."
            }
            NecklaceResult.Failure(NecklaceError.InternalError(friendly))
        }
    }

    suspend fun clearCredentialState(context: Context) {
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
