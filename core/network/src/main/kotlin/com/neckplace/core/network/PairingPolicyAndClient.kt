package com.neckplace.core.network

import com.neckplace.core.model.Couple
import com.neckplace.core.model.CoupleStatus
import com.neckplace.core.model.InviteDetails
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.SharedTheme
import java.io.IOException
import java.security.SecureRandom
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await

/**
 * Pure Kotlin validation and URI helpers for 6-digit single-use pairing invites
 * (`https://neckplace.app/pair?code=482913`).
 */
object PairingCodePolicy {
    const val CODE_LENGTH = 6
    const val INVITE_TTL_MILLIS = 24L * 60L * 60L * 1000L
    const val PAIR_URL_PREFIX = "https://neckplace.app/pair?code="
    private val SIX_DIGIT_REGEX = Regex("^\\d{6}$")
    private val PAIR_URI_CODE_REGEX = Regex("[?&]code=(\\d{6})(?:&|$)")

    fun normalizeCode(raw: String): String =
        raw.filter { it.isDigit() }.take(CODE_LENGTH)

    fun validateCode(raw: String): NecklaceError? {
        val clean = raw.trim()
        return if (SIX_DIGIT_REGEX.matches(clean)) {
            null
        } else {
            NecklaceError.InvalidRequest("Davet kodu 6 haneli rakamdan oluşmalıdır.")
        }
    }

    fun formatSpacedCode(raw: String): String {
        val digits = normalizeCode(raw)
        return if (digits.length == CODE_LENGTH) {
            "${digits.substring(0, 3)} ${digits.substring(3, 6)}"
        } else {
            digits
        }
    }

    fun buildPairUri(code: String): String = "$PAIR_URL_PREFIX${normalizeCode(code)}"

    fun extractCodeFromUri(rawUri: String?): String? {
        val uri = rawUri?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (!uri.contains("/pair", ignoreCase = true)) return null
        return PAIR_URI_CODE_REGEX.find(uri)?.groupValues?.getOrNull(1)
    }

    fun generateLocalDebugCode(random: SecureRandom = SecureRandom()): String {
        val value = random.nextInt(900_000) + 100_000
        return value.toString()
    }
}

interface PairingService {
    suspend fun createInvite(): NecklaceResult<InviteDetails>
    suspend fun pairByInviteCode(inviteCode: String): NecklaceResult<Couple>
    suspend fun pairByPairGroup(serialNo: String, rawUrl: String): NecklaceResult<Couple>
    suspend fun archiveCouple(coupleId: String, confirmPhrase: String): NecklaceResult<Unit>
}

object PairingApiJsonCodec {
    fun encodePairByCodeRequest(inviteCode: String): String =
        "{\"method\":\"INVITE_CODE\",\"inviteCode\":\"${inviteCode.trim()}\"}"

    fun encodePairByGroupRequest(serialNo: String, rawUrl: String): String =
        "{\"method\":\"PAIR_GROUP\",\"serialNo\":\"${escape(serialNo.trim())}\",\"rawUrl\":\"${escape(rawUrl.trim())}\"}"

    fun encodeArchiveCoupleRequest(coupleId: String): String =
        "{\"coupleId\":\"${escape(coupleId.trim())}\"}"

    fun decodeInviteDetails(rawBody: String, fallbackNowMillis: Long = System.currentTimeMillis()): NecklaceResult<InviteDetails> {
        val code = extractStringField(rawBody, "inviteCode")
            ?: return NecklaceResult.Failure(NecklaceError.InternalError("Davet yanıtında 'inviteCode' eksik."))
        val qrPayload = extractStringField(rawBody, "qrPayload")
            ?: PairingCodePolicy.buildPairUri(code)
        val expiresAtIso = extractStringField(rawBody, "expiresAt")
        val expiresAtMillis = expiresAtIso
            ?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
            ?: (fallbackNowMillis + PairingCodePolicy.INVITE_TTL_MILLIS)
        return NecklaceResult.Success(
            InviteDetails(
                inviteCode = code,
                qrPayload = qrPayload,
                expiresAtEpochMillis = expiresAtMillis,
            ),
        )
    }

    fun decodeCoupleResponse(rawBody: String): NecklaceResult<Couple> {
        val coupleId = extractStringField(rawBody, "coupleId")
            ?: return NecklaceResult.Failure(NecklaceError.InternalError("Eşleşme yanıtında 'coupleId' eksik."))
        val statusRaw = extractStringField(rawBody, "status")
        val themeRaw = extractStringField(rawBody, "sharedTheme")
        val status = CoupleStatus.entries.firstOrNull { it.name == statusRaw?.uppercase() } ?: CoupleStatus.ACTIVE
        val theme = SharedTheme.entries.firstOrNull { it.name == themeRaw?.uppercase() } ?: SharedTheme.OBSIDIAN_GOLD
        val memberIds = extractStringArray(rawBody, "memberIds")
        val streak = extractIntField(rawBody, "streakCount") ?: 0
        val totalScan = extractIntField(rawBody, "totalScanCount") ?: 0
        return NecklaceResult.Success(
            Couple(
                coupleId = coupleId,
                memberIds = memberIds,
                status = status,
                sharedTheme = theme,
                streakCount = streak,
                totalScanCount = totalScan,
            ),
        )
    }

    private fun extractStringField(json: String, field: String): String? {
        val regex = Regex("\"$field\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
        return regex.find(json)?.groupValues?.getOrNull(1)
            ?.replace("\\\"", "\"")
            ?.replace("\\\\", "\\")
    }

    private fun extractIntField(json: String, field: String): Int? {
        val regex = Regex("\"$field\"\\s*:\\s*(\\d+)")
        return regex.find(json)?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun extractStringArray(json: String, field: String): List<String> {
        val arrayRegex = Regex("\"$field\"\\s*:\\s*\\[([^]]*)]")
        val inner = arrayRegex.find(json)?.groupValues?.getOrNull(1) ?: return emptyList()
        return Regex("\"((?:\\\\.|[^\"\\\\])*)\"")
            .findAll(inner)
            .map { it.groupValues[1] }
            .toList()
    }

    private fun escape(value: String): String =
        value.replace("\\", "\\\\").replace("\"", "\\\"")
}

class CloudRunPairingService(
    private val baseUrl: String,
    private val idTokenProvider: suspend () -> String?,
    private val transport: HttpTransport,
    private val idempotencyKeyProvider: () -> String = { UUID.randomUUID().toString() },
) : PairingService {
    override suspend fun createInvite(): NecklaceResult<InviteDetails> =
        when (val res = post(NeckplaceApiEndpoints.COUPLES_INVITE, "{}", includeIdempotency = false)) {
            is NecklaceResult.Success -> {
                if (res.value.statusCode in 200..299) {
                    PairingApiJsonCodec.decodeInviteDetails(res.value.body)
                } else {
                    NecklaceResult.Failure(NecklaceApiJsonCodec.decodeErrorEnvelope(res.value.statusCode, res.value.body))
                }
            }
            is NecklaceResult.Failure -> res
        }

    override suspend fun pairByInviteCode(inviteCode: String): NecklaceResult<Couple> {
        val clean = PairingCodePolicy.normalizeCode(inviteCode)
        PairingCodePolicy.validateCode(clean)?.let { return NecklaceResult.Failure(it) }
        val body = PairingApiJsonCodec.encodePairByCodeRequest(clean)
        return when (val res = post(NeckplaceApiEndpoints.COUPLES_PAIR, body, includeIdempotency = true)) {
            is NecklaceResult.Success -> {
                if (res.value.statusCode in 200..299) {
                    PairingApiJsonCodec.decodeCoupleResponse(res.value.body)
                } else {
                    NecklaceResult.Failure(NecklaceApiJsonCodec.decodeErrorEnvelope(res.value.statusCode, res.value.body))
                }
            }
            is NecklaceResult.Failure -> res
        }
    }

    override suspend fun pairByPairGroup(serialNo: String, rawUrl: String): NecklaceResult<Couple> {
        val body = PairingApiJsonCodec.encodePairByGroupRequest(serialNo, rawUrl)
        return when (val res = post(NeckplaceApiEndpoints.COUPLES_PAIR, body, includeIdempotency = true)) {
            is NecklaceResult.Success -> {
                if (res.value.statusCode in 200..299) {
                    PairingApiJsonCodec.decodeCoupleResponse(res.value.body)
                } else {
                    NecklaceResult.Failure(NecklaceApiJsonCodec.decodeErrorEnvelope(res.value.statusCode, res.value.body))
                }
            }
            is NecklaceResult.Failure -> res
        }
    }

    override suspend fun archiveCouple(coupleId: String, confirmPhrase: String): NecklaceResult<Unit> {
        val cleanId = coupleId.trim()
        if (cleanId.isEmpty()) {
            return NecklaceResult.Failure(NecklaceError.InvalidRequest("Arşivlenecek aktif bir eşleşme bulunamadı."))
        }
        CoupleArchivePolicy.validateConfirmation(confirmPhrase)?.let {
            return NecklaceResult.Failure(it)
        }
        val body = PairingApiJsonCodec.encodeArchiveCoupleRequest(cleanId)
        return when (val res = post(NeckplaceApiEndpoints.COUPLES_ARCHIVE, body, includeIdempotency = true)) {
            is NecklaceResult.Success -> {
                if (res.value.statusCode in 200..299) {
                    NecklaceResult.Success(Unit)
                } else {
                    NecklaceResult.Failure(NecklaceApiJsonCodec.decodeErrorEnvelope(res.value.statusCode, res.value.body))
                }
            }
            is NecklaceResult.Failure -> res
        }
    }

    private suspend fun post(
        path: String,
        body: String,
        includeIdempotency: Boolean,
    ): NecklaceResult<HttpResponse> {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (cleanBase.isEmpty() || cleanBase.endsWith(".local")) {
            return NecklaceResult.Failure(
                NecklaceError.NetworkUnavailable(
                    "Cloud Run eşleştirme sunucusu henüz yayınlanmadı ($cleanBase).",
                ),
            )
        }
        val token = runCatching { idTokenProvider() }.getOrNull()?.trim()
        if (token.isNullOrEmpty()) {
            return NecklaceResult.Failure(
                NecklaceError.Unauthenticated("Eşleşme için önce oturum açmalısın."),
            )
        }
        val headers = linkedMapOf("Authorization" to "Bearer $token")
        if (includeIdempotency) {
            headers["Idempotency-Key"] = idempotencyKeyProvider()
        }
        return try {
            NecklaceResult.Success(transport.postJson("$cleanBase$path", body, headers))
        } catch (_: IOException) {
            NecklaceResult.Failure(
                NecklaceError.NetworkUnavailable("Eşleştirme sunucusuna ulaşılamadı."),
            )
        }
    }
}

/**
 * In-memory pairing implementation used strictly in DEBUG builds while Cloud Run isn't deployed.
 * NEVER use in release builds.
 */
class DebugLocalPairingService(
    private val currentUid: String = "debug-preview-user",
) : PairingService {
    private var lastGeneratedCode: String? = null

    override suspend fun createInvite(): NecklaceResult<InviteDetails> {
        val code = PairingCodePolicy.generateLocalDebugCode()
        lastGeneratedCode = code
        return NecklaceResult.Success(
            InviteDetails(
                inviteCode = code,
                qrPayload = PairingCodePolicy.buildPairUri(code),
                expiresAtEpochMillis = System.currentTimeMillis() + PairingCodePolicy.INVITE_TTL_MILLIS,
            ),
        )
    }

    override suspend fun pairByInviteCode(inviteCode: String): NecklaceResult<Couple> {
        val clean = PairingCodePolicy.normalizeCode(inviteCode)
        PairingCodePolicy.validateCode(clean)?.let { return NecklaceResult.Failure(it) }
        if (clean == lastGeneratedCode) {
            return NecklaceResult.Failure(
                NecklaceError.SelfPairNotAllowed("Kendi ürettiğin davet koduyla eşleşemezsin."),
            )
        }
        return NecklaceResult.Success(
            Couple(
                coupleId = "cpl_debug_${clean}",
                memberIds = listOf(currentUid, "partner_debug_demo"),
                status = CoupleStatus.ACTIVE,
                sharedTheme = SharedTheme.OBSIDIAN_GOLD,
                streakCount = 1,
                totalScanCount = 1,
            ),
        )
    }

    override suspend fun pairByPairGroup(serialNo: String, rawUrl: String): NecklaceResult<Couple> =
        NecklaceResult.Success(
            Couple(
                coupleId = "cpl_pair_${serialNo.takeLast(4)}",
                memberIds = listOf(currentUid, "partner_debug_demo"),
                status = CoupleStatus.ACTIVE,
                sharedTheme = SharedTheme.OBSIDIAN_GOLD,
                streakCount = 1,
                totalScanCount = 2,
            ),
        )

    override suspend fun archiveCouple(coupleId: String, confirmPhrase: String): NecklaceResult<Unit> {
        if (coupleId.isBlank()) {
            return NecklaceResult.Failure(NecklaceError.InvalidRequest("Aktif eşleşme bulunamadı."))
        }
        CoupleArchivePolicy.validateConfirmation(confirmPhrase)?.let {
            return NecklaceResult.Failure(it)
        }
        return NecklaceResult.Success(Unit)
    }
}

@Singleton
class CloudRunPairingFactory @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
    private val transport: UrlConnectionHttpTransport,
) {
    fun create(): CloudRunPairingService = CloudRunPairingService(
        baseUrl = firebaseRuntime.environment.apiBaseUrl,
        idTokenProvider = {
            firebaseRuntime.auth?.currentUser?.getIdToken(false)?.await()?.token
        },
        transport = transport,
    )
}
