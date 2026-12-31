package com.neckplace.app.security

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricAvailability {
    READY,
    NONE_ENROLLED,
    UNAVAILABLE,
}

/**
 * API-safe wrapper around AndroidX `BiometricPrompt` (1.1.0).
 * - API 30+: supports weak/strong biometrics + device PIN/pattern/password fallback.
 * - API 26–29: uses biometrics with explicit cancel button to avoid IllegalArgumentException.
 */
object BiometricLockHelper {

    private fun allowedAuthenticators(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        }
    }

    fun checkAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(allowedAuthenticators())) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            else -> BiometricAvailability.UNAVAILABLE
        }
    }

    fun unavailableMessageTr(availability: BiometricAvailability): String = when (availability) {
        BiometricAvailability.READY -> "Biyometrik kilit hazır."
        BiometricAvailability.NONE_ENROLLED ->
            "Telefonunda kayıtlı parmak izi, yüz tanıma veya ekran kilidi bulunamadı. Önce Cihaz Ayarları'ndan ekle."
        BiometricAvailability.UNAVAILABLE ->
            "Bu cihazda biyometrik doğrulama kullanılamıyor."
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Neckplace Kilidi",
        subtitle: String = "Anılarını korumak için kimliğini doğrula",
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val availability = checkAvailability(activity)
        if (availability != BiometricAvailability.READY) {
            onError(unavailableMessageTr(availability))
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val message = when (errorCode) {
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                        BiometricPrompt.ERROR_CANCELED,
                        -> "Doğrulama iptal edildi."
                        BiometricPrompt.ERROR_LOCKOUT,
                        BiometricPrompt.ERROR_LOCKOUT_PERMANENT,
                        -> "Çok fazla hatalı deneme yapıldı. Biraz sonra tekrar dene."
                        else -> errString.toString().ifBlank { "Doğrulama tamamlanamadı." }
                    }
                    onError(message)
                }
            },
        )

        val infoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            infoBuilder.setAllowedAuthenticators(allowedAuthenticators())
        } else {
            infoBuilder
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .setNegativeButtonText("İptal")
        }

        runCatching {
            prompt.authenticate(infoBuilder.build())
        }.onFailure { err ->
            onError(err.message ?: "Biyometrik ekran açılamadı.")
        }
    }
}
