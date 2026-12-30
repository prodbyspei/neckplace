package com.neckplace.core.network

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.ClaimResult
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.ScanOutcome
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class HttpResponse(
    val statusCode: Int,
    val body: String,
)

interface HttpTransport {
    suspend fun postJson(
        url: String,
        body: String,
        headers: Map<String, String>,
    ): HttpResponse
}

@Singleton
class UrlConnectionHttpTransport @Inject constructor() : HttpTransport {
    override suspend fun postJson(
        url: String,
        body: String,
        headers: Map<String, String>,
    ): HttpResponse = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(body)
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResponse(statusCode = code, body = responseBody)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
    }
}

/**
 * Production HTTP client talking to the Cloud Run Admin SDK endpoints defined in `docs/API_CONTRACT.md`.
 * Uses Bearer Firebase ID Token auth and `Idempotency-Key` headers for claim requests.
 */
class CloudRunTagVerificationService(
    private val baseUrl: String,
    private val idTokenProvider: suspend () -> String?,
    private val transport: HttpTransport,
    private val idempotencyKeyProvider: () -> String = { UUID.randomUUID().toString() },
) : TagVerificationService {

    override suspend fun verifyScan(request: TagVerificationRequest): NecklaceResult<ScanOutcome> {
        if (request.payload.chipType == ChipType.NTAG424_DNA) {
            Ntag424SunPolicy.validateSunParameters(
                piccData = request.payload.piccData,
                cmac = request.payload.cmac,
            )?.let { return NecklaceResult.Failure(it) }
        }

        val body = NecklaceApiJsonCodec.encodeScanRequest(request)
        return when (val response = postAuthenticated(NeckplaceApiEndpoints.NFC_SCAN, body, includeIdempotency = false)) {
            is NecklaceResult.Success -> {
                if (response.value.statusCode in 200..299) {
                    NecklaceApiJsonCodec.decodeScanOutcome(response.value.body)
                } else {
                    NecklaceResult.Failure(
                        NecklaceApiJsonCodec.decodeErrorEnvelope(
                            httpStatus = response.value.statusCode,
                            rawBody = response.value.body,
                        ),
                    )
                }
            }
            is NecklaceResult.Failure -> response
        }
    }

    override suspend fun verifyAndClaim(
        request: TagVerificationRequest,
        nickname: String?,
    ): NecklaceResult<ClaimResult> {
        if (request.payload.chipType == ChipType.NTAG424_DNA) {
            Ntag424SunPolicy.validateSunParameters(
                piccData = request.payload.piccData,
                cmac = request.payload.cmac,
            )?.let { return NecklaceResult.Failure(it) }
        }

        val body = NecklaceApiJsonCodec.encodeVerifyAndClaimRequest(request, nickname)
        return when (
            val response = postAuthenticated(
                path = NeckplaceApiEndpoints.NFC_VERIFY_AND_CLAIM,
                body = body,
                includeIdempotency = true,
            )
        ) {
            is NecklaceResult.Success -> {
                if (response.value.statusCode in 200..299) {
                    NecklaceApiJsonCodec.decodeClaimResult(response.value.body)
                } else {
                    NecklaceResult.Failure(
                        NecklaceApiJsonCodec.decodeErrorEnvelope(
                            httpStatus = response.value.statusCode,
                            rawBody = response.value.body,
                        ),
                    )
                }
            }
            is NecklaceResult.Failure -> response
        }
    }

    private suspend fun postAuthenticated(
        path: String,
        body: String,
        includeIdempotency: Boolean,
    ): NecklaceResult<HttpResponse> {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (cleanBase.isEmpty() || cleanBase.endsWith(".local")) {
            return NecklaceResult.Failure(
                NecklaceError.NetworkUnavailable(
                    "Cloud Run doğrulama sunucusu henüz yayınlanmadı ($cleanBase). " +
                        "Debug modda test için Simülatör doğrulayıcıyı kullanabilirsin.",
                ),
            )
        }
        val token = runCatching { idTokenProvider() }.getOrNull()?.trim()
        if (token.isNullOrEmpty()) {
            return NecklaceResult.Failure(
                NecklaceError.Unauthenticated("Kolye doğrulaması için önce oturum açmalısın."),
            )
        }

        val headers = linkedMapOf(
            "Authorization" to "Bearer $token",
        )
        if (includeIdempotency) {
            headers["Idempotency-Key"] = idempotencyKeyProvider()
        }

        return try {
            NecklaceResult.Success(
                transport.postJson(
                    url = "$cleanBase$path",
                    body = body,
                    headers = headers,
                ),
            )
        } catch (_: IOException) {
            NecklaceResult.Failure(
                NecklaceError.NetworkUnavailable("Doğrulama sunucusuna ulaşılamadı. Bağlantını kontrol edip tekrar dene."),
            )
        }
    }
}

/**
 * Hilt singleton providing the configured [CloudRunTagVerificationService] wired to
 * `FirebaseRuntime`'s active user ID token and `BuildConfig.API_BASE_URL`.
 */
@Singleton
class CloudRunVerificationFactory @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
    private val transport: UrlConnectionHttpTransport,
) {
    fun create(): CloudRunTagVerificationService = CloudRunTagVerificationService(
        baseUrl = firebaseRuntime.environment.apiBaseUrl,
        idTokenProvider = {
            firebaseRuntime.auth?.currentUser?.getIdToken(false)?.await()?.token
        },
        transport = transport,
    )
}
