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
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult

/**
 * Wraps AndroidX Credential Manager for Google Sign-In ID token retrieval.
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
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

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
        } catch (_: GetCredentialCancellationException) {
            NecklaceResult.Failure(
                NecklaceError.InvalidRequest("Google girişi iptal edildi."),
            )
        } catch (_: NoCredentialException) {
            NecklaceResult.Failure(
                NecklaceError.NotFound("Bu cihazda kullanılabilir Google hesabı bulunamadı."),
            )
        } catch (_: GoogleIdTokenParsingException) {
            NecklaceResult.Failure(
                NecklaceError.InvalidRequest("Google oturum belirteci okunamadı."),
            )
        } catch (e: GetCredentialException) {
            val raw = e.message.orEmpty()
            val friendly = when {
                raw.contains("28444") || raw.contains("DEVELOPER_ERROR", ignoreCase = true) ->
                    "Google girişi için Firebase Console'da SHA-1 parmak izi tanımlanmalı. Şimdilik Debug Önizleme modunu kullanabilirsin."
                raw.isNotBlank() -> raw
                else -> "Google girişi tamamlanamadı."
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
