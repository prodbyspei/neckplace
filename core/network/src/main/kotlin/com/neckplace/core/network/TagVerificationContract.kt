package com.neckplace.core.network

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.ClaimResult
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.NecklaceTagPayload
import com.neckplace.core.model.ScanOutcome
import com.neckplace.core.model.ScanSource

/**
 * Request envelope sent from Android to the Cloud Run TagVerifier endpoints
 * (`POST /v1/nfc/scan` and `POST /v1/nfc/verify-and-claim`).
 */
data class TagVerificationRequest(
    val payload: NecklaceTagPayload,
    val source: ScanSource,
    val uidHex: String? = null,
    val activationCode: String? = null,
    val simulatedReadCounter: Long? = null,
)

/**
 * Server-verified metadata returned after authenticating a physical tag.
 */
data class VerifiedTagMetadata(
    val serialNo: String,
    val chipType: ChipType,
    val readCounter: Long? = null,
    val verifiedAtEpochMillis: Long,
)

/**
 * Client-side contract decoupling UI/ViewModels from the verification transport
 * (Cloud Run Admin SDK in production vs. [FakeTagVerificationService] in debug/tests).
 */
interface TagVerificationService {
    suspend fun verifyScan(request: TagVerificationRequest): NecklaceResult<ScanOutcome>

    suspend fun verifyAndClaim(
        request: TagVerificationRequest,
        nickname: String? = null,
    ): NecklaceResult<ClaimResult>
}

/**
 * Shared validation rules for production NTAG 424 DNA Secure Unique NFC (SUN) messages.
 * Actual AES-128 CMAC verification ALWAYS runs on the Cloud Run backend using keys from
 * Secret Manager — never on the Android client.
 */
object Ntag424SunPolicy {
    private val HEX_REGEX = Regex("^[0-9A-Fa-f]+$")
    private const val MIN_PICC_HEX_LENGTH = 16
    private const val EXPECTED_CMAC_HEX_LENGTH = 16

    fun validateSunParameters(
        piccData: String?,
        cmac: String?,
    ): NecklaceError? {
        val cleanPicc = piccData?.trim().orEmpty()
        val cleanCmac = cmac?.trim().orEmpty()

        if (cleanPicc.isEmpty() || cleanCmac.isEmpty()) {
            return NecklaceError.InvalidTag("NTAG 424 DNA doğrulama parametreleri (picc/cmac) eksik.")
        }
        if (cleanPicc.length < MIN_PICC_HEX_LENGTH || !HEX_REGEX.matches(cleanPicc)) {
            return NecklaceError.InvalidTag("Geçersiz picc veri biçimi.")
        }
        if (cleanCmac.length != EXPECTED_CMAC_HEX_LENGTH || !HEX_REGEX.matches(cleanCmac)) {
            return NecklaceError.InvalidTag("Geçersiz CMAC imza biçimi.")
        }
        return null
    }

    /**
     * Prevents replay attacks by enforcing a strictly increasing NTAG 424 DNA SDM read counter.
     */
    fun checkReadCounter(
        previousCounter: Long,
        incomingCounter: Long,
    ): NecklaceError? {
        if (incomingCounter < 0L) {
            return NecklaceError.InvalidRequest("Geçersiz okuma sayacı değeri.")
        }
        if (incomingCounter <= previousCounter) {
            return NecklaceError.ReplayDetected(
                "Kopya veya tekrar oynatılmış NFC taraması tespit edildi (sayaç ilerlemedi).",
            )
        }
        return null
    }
}
