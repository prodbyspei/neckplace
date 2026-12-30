package com.neckplace.core.network

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.Couple
import com.neckplace.core.model.CoupleStatus
import com.neckplace.core.model.Necklace
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.NecklaceStatus
import com.neckplace.core.model.PulseEvent
import com.neckplace.core.model.PulseType
import com.neckplace.core.model.SharedTheme
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoupleArchiveAndExportTest {
    @Test
    fun validatesArchiveConfirmationKeywordAcrossTurkishKeyboards() {
        assertNull(CoupleArchivePolicy.validateConfirmation("AYRIL"))
        assertNull(CoupleArchivePolicy.validateConfirmation("  ayrıl  "))
        assertNull(CoupleArchivePolicy.validateConfirmation("ayril"))
        assertNotNull(CoupleArchivePolicy.validateConfirmation("TAMAM"))
        assertNotNull(CoupleArchivePolicy.validateConfirmation(""))
    }

    @Test
    fun buildsSanitizedExportFilename() {
        val now = LocalDate.of(2026, 12, 30).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        assertEquals(
            "neckplace_export_cpl_42_2026-12-30.json",
            CoupleArchivePolicy.buildExportFilename("cpl/42", now),
        )
        assertEquals(
            "neckplace_export_personal_2026-12-30.json",
            CoupleArchivePolicy.buildExportFilename(null, now),
        )
    }

    @Test
    fun exportsValidPiiFreeJsonWithEscapedCharacters() {
        val anniv = LocalDate.of(2025, 2, 14).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val json = CoupleDataExportBuilder.buildJsonExport(
            exportedAtIso = "2026-12-30T12:00:00Z",
            ownerUid = "uid_me",
            ownerDisplayName = "Çağrı \"Test\"",
            couple = Couple(
                coupleId = "cpl_01",
                memberIds = listOf("uid_me", "uid_partner"),
                status = CoupleStatus.ACTIVE,
                sharedTheme = SharedTheme.ROSE_QUARTZ,
                streakCount = 12,
                totalScanCount = 34,
            ),
            dates = RelationshipDates(anniversaryDateEpochMillis = anniv),
            partnerDisplayName = "Ece\nKaya",
            necklaces = listOf(
                Necklace(
                    serialNo = "NP-2026-000123",
                    chipType = ChipType.NTAG213,
                    modelCode = "SILVER_HEART_V1",
                    ownerUid = "uid_me",
                    status = NecklaceStatus.ACTIVE,
                    nickname = "İlk Hediyem",
                    scanCount = 12,
                ),
            ),
            pulses = listOf(
                PulseEvent("p1", "uid_me", PulseType.HEARTBEAT, 1_700_000_000_000L),
            ),
        )

        assertTrue(json.contains("\"displayName\": \"Çağrı \\\"Test\\\"\""))
        assertTrue(json.contains("\"partnerDisplayName\": \"Ece\\nKaya\""))
        assertTrue(json.contains("\"anniversaryDate\": \"14.02.2025\""))
        assertTrue(json.contains("\"serialNo\": \"NP-2026-000123\""))
        assertTrue(json.contains("\"type\": \"HEARTBEAT\""))
        assertFalse(json.contains("email"))
        assertFalse(json.contains("fcmToken"))
    }

    @Test
    fun cloudRunArchiveCallsPostCouplesArchiveWithBearerAndIdempotencyKey() = runBlocking {
        var capturedUrl: String? = null
        var capturedBody: String? = null
        var capturedHeaders: Map<String, String> = emptyMap()
        val transport = object : HttpTransport {
            override suspend fun postJson(
                url: String,
                body: String,
                headers: Map<String, String>,
            ): HttpResponse {
                capturedUrl = url
                capturedBody = body
                capturedHeaders = headers
                return HttpResponse(200, """{"status":"ARCHIVED"}""")
            }
        }
        val service = CloudRunPairingService(
            baseUrl = "https://neckplace-api.neckplace.app",
            idTokenProvider = { "tok_archive" },
            transport = transport,
            idempotencyKeyProvider = { "idem-arch" },
        )

        val badConfirm = service.archiveCouple("cpl_01", "HAYIR")
        assertTrue(badConfirm is NecklaceResult.Failure)

        val ok = service.archiveCouple("cpl_01", "ayrıl")
        assertTrue(ok is NecklaceResult.Success)
        assertEquals("https://neckplace-api.neckplace.app/v1/couples/archive", capturedUrl)
        assertEquals("""{"coupleId":"cpl_01"}""", capturedBody)
        assertEquals("Bearer tok_archive", capturedHeaders["Authorization"])
        assertEquals("idem-arch", capturedHeaders["Idempotency-Key"])

        val debug = DebugLocalPairingService()
        assertTrue(debug.archiveCouple("cpl_debug_1", "AYRIL") is NecklaceResult.Success)
        assertTrue(debug.archiveCouple("cpl_debug_1", "YANLIS") is NecklaceResult.Failure)
    }
}
