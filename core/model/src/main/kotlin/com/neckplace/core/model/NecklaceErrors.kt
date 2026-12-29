package com.neckplace.core.model

/**
 * Typed domain errors aligned with the Cloud Run error catalog in docs/API_CONTRACT.md.
 */
sealed class NecklaceError(
    val code: String,
    open val message: String,
) {
    data class InvalidRequest(override val message: String) : NecklaceError("INVALID_REQUEST", message)
    data class SelfPairNotAllowed(override val message: String) : NecklaceError("SELF_PAIR_NOT_ALLOWED", message)
    data class Unauthenticated(override val message: String) : NecklaceError("UNAUTHENTICATED", message)
    data class InvalidTag(override val message: String) : NecklaceError("INVALID_TAG", message)
    data class ReplayDetected(override val message: String) : NecklaceError("REPLAY_DETECTED", message)
    data class NecklaceLocked(override val message: String) : NecklaceError("NECKLACE_LOCKED", message)
    data class NotFound(override val message: String) : NecklaceError("NOT_FOUND", message)
    data class AlreadyClaimed(override val message: String) : NecklaceError("ALREADY_CLAIMED", message)
    data class AlreadyPaired(override val message: String) : NecklaceError("ALREADY_PAIRED", message)
    data class InviteExpired(override val message: String) : NecklaceError("INVITE_EXPIRED", message)
    data class RateLimited(override val message: String, val retryAfterSeconds: Long? = null) :
        NecklaceError("RATE_LIMITED", message)

    data class NetworkUnavailable(override val message: String = "İnternet bağlantısı yok.") :
        NecklaceError("NETWORK_UNAVAILABLE", message)

    data class NfcUnavailable(override val message: String = "Bu cihazda NFC desteklenmiyor.") :
        NecklaceError("NFC_UNAVAILABLE", message)

    data class NfcDisabled(override val message: String = "NFC kapalı. Lütfen ayarlardan açın.") :
        NecklaceError("NFC_DISABLED", message)

    data class PermissionDenied(override val message: String = "Bu içeriğe erişim izniniz yok.") :
        NecklaceError("PERMISSION_DENIED", message)

    data class InternalError(override val message: String, val requestId: String? = null) :
        NecklaceError("INTERNAL_ERROR", message)

    companion object {
        fun fromErrorCode(code: String, message: String, requestId: String? = null): NecklaceError {
            return when (code.trim().uppercase()) {
                "INVALID_REQUEST" -> InvalidRequest(message)
                "SELF_PAIR_NOT_ALLOWED" -> SelfPairNotAllowed(message)
                "UNAUTHENTICATED" -> Unauthenticated(message)
                "INVALID_TAG" -> InvalidTag(message)
                "REPLAY_DETECTED" -> ReplayDetected(message)
                "NECKLACE_LOCKED" -> NecklaceLocked(message)
                "NOT_FOUND" -> NotFound(message)
                "ALREADY_CLAIMED" -> AlreadyClaimed(message)
                "ALREADY_PAIRED" -> AlreadyPaired(message)
                "INVITE_EXPIRED" -> InviteExpired(message)
                "RATE_LIMITED" -> RateLimited(message)
                "NETWORK_UNAVAILABLE" -> NetworkUnavailable(message)
                "NFC_UNAVAILABLE" -> NfcUnavailable(message)
                "NFC_DISABLED" -> NfcDisabled(message)
                "PERMISSION_DENIED" -> PermissionDenied(message)
                else -> InternalError(message = message, requestId = requestId)
            }
        }
    }
}

/**
 * Lightweight domain result wrapper so repositories never leak raw exceptions to Compose UI.
 */
sealed interface NecklaceResult<out T> {
    data class Success<T>(val value: T) : NecklaceResult<T>
    data class Failure(val error: NecklaceError) : NecklaceResult<Nothing>
}

inline fun <T, R> NecklaceResult<T>.map(transform: (T) -> R): NecklaceResult<R> = when (this) {
    is NecklaceResult.Success -> NecklaceResult.Success(transform(value))
    is NecklaceResult.Failure -> this
}

inline fun <T, R> NecklaceResult<T>.fold(
    onSuccess: (T) -> R,
    onFailure: (NecklaceError) -> R,
): R = when (this) {
    is NecklaceResult.Success -> onSuccess(value)
    is NecklaceResult.Failure -> onFailure(error)
}
