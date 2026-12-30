package com.neckplace.core.network

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.NecklaceStatus
import com.neckplace.core.model.NecklaceTagPayload
import com.neckplace.core.model.ScanAction
import com.neckplace.core.model.ScanSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudRunTagVerificationServiceTest {
    private class FakeTransport(
        private val responder: (url: String, body: String, headers: Map<String, String>) -> HttpResponse,
    ) : HttpTransport {
        var callCount = 0
        var lastUrl: String? = null
        var lastBody: String? = null
        var lastHeaders: Map<String, String> = emptyMap()

        override suspend fun postJson(
            url: String,
            body: String,
            headers: Map<String, String>,
        ): HttpResponse {
            callCount++
            lastUrl = url
            lastBody = body
            lastHeaders = headers
            return responder(url, body, headers)
        }
    }

    @Test
    fun scanSendsBearerTokenAndDecodesPartnerActionsWithUnlockedNotes() = runBlocking {
        val transport = FakeTransport { _, _, _ ->
            HttpResponse(
                statusCode = 200,
                body = """
                    {
                      "action": "PARTNER_ACTIONS",
                      "necklace": {
                        "serialNo": "NP-2026-000123",
                        "modelCode": "SILVER_HEART_V1",
                        "chipType": "NTAG213",
                        "status": "ACTIVE",
                        "hasPairGroup": true
                      },
                      "scanUpdate": {
                        "scanCount": 42,
                        "coupleTotalScanCount": 87,
                        "unlockedNoteIds": ["note_1", "note_2"]
                      },
                      "lostFound": null
                    }
                """.trimIndent(),
            )
        }

        val service = CloudRunTagVerificationService(
            baseUrl = "https://neckplace-api.neckplace.app/",
            idTokenProvider = { "id_tok_abc" },
            transport = transport,
        )

        val result = service.verifyScan(
            TagVerificationRequest(
                payload = NecklaceTagPayload(
                    rawUrl = "https://neckplace.app/t/NP-2026-000123",
                    serialNo = "NP-2026-000123",
                    chipType = ChipType.NTAG213,
                ),
                source = ScanSource.READER_MODE,
                uidHex = "04AABBCCDD",
            ),
        )

        assertEquals("https://neckplace-api.neckplace.app/v1/nfc/scan", transport.lastUrl)
        assertEquals("Bearer id_tok_abc", transport.lastHeaders["Authorization"])
        assertNull(transport.lastHeaders["Idempotency-Key"])
        assertTrue(transport.lastBody!!.contains("\"chipType\":\"NTAG213\""))
        assertTrue(transport.lastBody!!.contains("\"uidHex\":\"04AABBCCDD\""))

        val outcome = (result as NecklaceResult.Success).value
        assertEquals(ScanAction.PARTNER_ACTIONS, outcome.action)
        assertEquals(ChipType.NTAG213, outcome.necklace.chipType)
        assertEquals(42, outcome.scanUpdate?.scanCount)
        assertEquals(listOf("note_1", "note_2"), outcome.scanUpdate?.unlockedNoteIds)
    }

    @Test
    fun verifyAndClaimSendsIdempotencyKeyAndEscapedNickname() = runBlocking {
        val transport = FakeTransport { _, _, _ ->
            HttpResponse(
                statusCode = 201,
                body = """
                    {
                      "necklace": {
                        "serialNo": "NP-2026-000124",
                        "modelCode": "PAIR_SET_GOLD_V1",
                        "chipType": "NTAG215",
                        "status": "ACTIVE",
                        "ownerUid": "uid_me",
                        "pairGroupId": "PG-2026-0042",
                        "scanCount": 1
                      },
                      "pairCandidate": {
                        "mateClaimed": true,
                        "canStartPairRitual": true
                      }
                    }
                """.trimIndent(),
            )
        }

        val service = CloudRunTagVerificationService(
            baseUrl = "https://neckplace-api.neckplace.app",
            idTokenProvider = { "tok_xyz" },
            transport = transport,
            idempotencyKeyProvider = { "idem-123" },
        )

        val result = service.verifyAndClaim(
            request = TagVerificationRequest(
                payload = NecklaceTagPayload(
                    rawUrl = "https://neckplace.app/t/NP-2026-000124",
                    serialNo = "NP-2026-000124",
                    chipType = ChipType.NTAG215,
                ),
                source = ScanSource.APP_LINK,
            ),
            nickname = "İlk \"Özel\" Kolye",
        )

        assertEquals("https://neckplace-api.neckplace.app/v1/nfc/verify-and-claim", transport.lastUrl)
        assertEquals("idem-123", transport.lastHeaders["Idempotency-Key"])
        assertTrue(transport.lastBody!!.contains("İlk \\\"Özel\\\" Kolye"))

        val claim = (result as NecklaceResult.Success).value
        assertEquals(NecklaceStatus.ACTIVE, claim.necklace.status)
        assertEquals("PG-2026-0042", claim.necklace.pairGroupId)
        assertTrue(claim.pairCandidate.canStartPairRitual)
    }

    @Test
    fun mapsAllContractErrorEnvelopesToTypedErrors() {
        val codes = listOf(
            409 to "ALREADY_CLAIMED" to NecklaceError.AlreadyClaimed::class,
            403 to "REPLAY_DETECTED" to NecklaceError.ReplayDetected::class,
            403 to "NECKLACE_LOCKED" to NecklaceError.NecklaceLocked::class,
            403 to "INVALID_TAG" to NecklaceError.InvalidTag::class,
            429 to "RATE_LIMITED" to NecklaceError.RateLimited::class,
            401 to "UNAUTHENTICATED" to NecklaceError.Unauthenticated::class,
        )
        for ((pair, expectedClass) in codes) {
            val (status, code) = pair
            val mapped = NecklaceApiJsonCodec.decodeErrorEnvelope(
                httpStatus = status,
                rawBody = """{"error":{"code":"$code","message":"Mesaj","requestId":"req_1"}}""",
            )
            assertEquals(expectedClass, mapped::class)
            assertEquals(code, mapped.code)
        }

        val internal = NecklaceApiJsonCodec.decodeErrorEnvelope(
            httpStatus = 500,
            rawBody = """{"error":{"code":"INTERNAL_ERROR","message":"Patladı","requestId":"req_99"}}""",
        ) as NecklaceError.InternalError
        assertEquals("req_99", internal.requestId)
    }

    @Test
    fun rejectsUnauthenticatedLocalPlaceholderAndMalformedSunWithoutCallingTransport() = runBlocking {
        val transport = FakeTransport { _, _, _ -> error("Should not be called") }

        val placeholderSvc = CloudRunTagVerificationService(
            baseUrl = "https://neckplace-api-dev.local",
            idTokenProvider = { "tok" },
            transport = transport,
        )
        val placeholderRes = placeholderSvc.verifyScan(
            TagVerificationRequest(
                payload = NecklaceTagPayload("https://neckplace.app/t/NP-1", "NP-1", ChipType.NTAG213),
                source = ScanSource.READER_MODE,
            ),
        )
        assertTrue((placeholderRes as NecklaceResult.Failure).error is NecklaceError.NetworkUnavailable)

        val unauthSvc = CloudRunTagVerificationService(
            baseUrl = "https://neckplace-api.neckplace.app",
            idTokenProvider = { null },
            transport = transport,
        )
        val unauthRes = unauthSvc.verifyScan(
            TagVerificationRequest(
                payload = NecklaceTagPayload("https://neckplace.app/t/NP-1", "NP-1", ChipType.NTAG213),
                source = ScanSource.READER_MODE,
            ),
        )
        assertTrue((unauthRes as NecklaceResult.Failure).error is NecklaceError.Unauthenticated)

        val badSunRes = unauthSvc.verifyScan(
            TagVerificationRequest(
                payload = NecklaceTagPayload("https://neckplace.app/t/NP-1", "NP-1", ChipType.NTAG424_DNA),
                source = ScanSource.READER_MODE,
            ),
        )
        assertTrue((badSunRes as NecklaceResult.Failure).error is NecklaceError.InvalidTag)
        assertEquals(0, transport.callCount)
        assertFalse(badSunRes is NecklaceResult.Success)
    }
}
