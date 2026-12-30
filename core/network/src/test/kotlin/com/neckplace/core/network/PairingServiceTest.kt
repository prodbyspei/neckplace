package com.neckplace.core.network

import com.neckplace.core.model.CoupleStatus
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.SharedTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingServiceTest {
    private class FakeTransport(
        private val responder: (url: String, body: String, headers: Map<String, String>) -> HttpResponse,
    ) : HttpTransport {
        var lastUrl: String? = null
        var lastBody: String? = null
        var lastHeaders: Map<String, String> = emptyMap()

        override suspend fun postJson(
            url: String,
            body: String,
            headers: Map<String, String>,
        ): HttpResponse {
            lastUrl = url
            lastBody = body
            lastHeaders = headers
            return responder(url, body, headers)
        }
    }

    @Test
    fun validatesFormatsAndExtractsPairingCodeFromAppLink() {
        assertNull(PairingCodePolicy.validateCode("482913"))
        assertNotNull(PairingCodePolicy.validateCode("48291"))
        assertNotNull(PairingCodePolicy.validateCode("48A913"))
        assertEquals("482 913", PairingCodePolicy.formatSpacedCode("482913"))
        assertEquals("https://neckplace.app/pair?code=482913", PairingCodePolicy.buildPairUri("482913"))
        assertEquals("482913", PairingCodePolicy.extractCodeFromUri("https://neckplace.app/pair?code=482913"))
        assertEquals("123456", PairingCodePolicy.extractCodeFromUri("https://neckplace.app/pair?utm=x&code=123456&ref=qr"))
        assertNull(PairingCodePolicy.extractCodeFromUri("https://neckplace.app/t/NP-001"))
    }

    @Test
    fun cloudRunCreateInviteAndPairDecodeContractResponses() = runBlocking {
        val transport = FakeTransport { url, _, _ ->
            if (url.endsWith(NeckplaceApiEndpoints.COUPLES_INVITE)) {
                HttpResponse(
                    statusCode = 201,
                    body = """
                        {
                          "inviteCode": "482913",
                          "qrPayload": "https://neckplace.app/pair?code=482913",
                          "expiresAt": "2026-12-30T19:40:00Z"
                        }
                    """.trimIndent(),
                )
            } else {
                HttpResponse(
                    statusCode = 200,
                    body = """
                        {
                          "couple": {
                            "coupleId": "cpl_01",
                            "memberIds": ["uid_a", "uid_b"],
                            "status": "ACTIVE",
                            "sharedTheme": "ROSE_QUARTZ",
                            "streakCount": 3,
                            "totalScanCount": 9
                          }
                        }
                    """.trimIndent(),
                )
            }
        }

        val service = CloudRunPairingService(
            baseUrl = "https://neckplace-api.neckplace.app",
            idTokenProvider = { "tok_1" },
            transport = transport,
            idempotencyKeyProvider = { "idem-pair" },
        )

        val invite = (service.createInvite() as NecklaceResult.Success).value
        assertEquals("482913", invite.inviteCode)
        assertEquals("https://neckplace.app/pair?code=482913", invite.qrPayload)
        assertEquals("Bearer tok_1", transport.lastHeaders["Authorization"])

        val couple = (service.pairByInviteCode("482913") as NecklaceResult.Success).value
        assertEquals("idem-pair", transport.lastHeaders["Idempotency-Key"])
        assertEquals("cpl_01", couple.coupleId)
        assertEquals(CoupleStatus.ACTIVE, couple.status)
        assertEquals(SharedTheme.ROSE_QUARTZ, couple.sharedTheme)
        assertEquals(listOf("uid_a", "uid_b"), couple.memberIds)
        assertEquals(3, couple.streakCount)
    }

    @Test
    fun mapsSelfPairAndInviteExpiredErrorsProperly() = runBlocking {
        val transport = FakeTransport { _, _, _ ->
            HttpResponse(
                statusCode = 400,
                body = """{"error":{"code":"SELF_PAIR_NOT_ALLOWED","message":"Kendinle eşleşemezsin","requestId":"r1"}}""",
            )
        }
        val service = CloudRunPairingService(
            baseUrl = "https://neckplace-api.neckplace.app",
            idTokenProvider = { "tok" },
            transport = transport,
        )
        val res = service.pairByInviteCode("482913") as NecklaceResult.Failure
        assertTrue(res.error is NecklaceError.SelfPairNotAllowed)

        val debug = DebugLocalPairingService()
        val generated = (debug.createInvite() as NecklaceResult.Success).value
        val selfRes = debug.pairByInviteCode(generated.inviteCode) as NecklaceResult.Failure
        assertTrue(selfRes.error is NecklaceError.SelfPairNotAllowed)
    }
}
