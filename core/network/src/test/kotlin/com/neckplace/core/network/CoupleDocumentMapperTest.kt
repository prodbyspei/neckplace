package com.neckplace.core.network

import com.neckplace.core.model.CoupleStatus
import com.neckplace.core.model.SharedTheme
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoupleDocumentMapperTest {
    @Test
    fun preferencesUpdateContainsOnlyFirestoreAllowedKeys() {
        val payload = CoupleDocumentMapper.buildPreferencesUpdate(
            sharedTheme = SharedTheme.ROSE_QUARTZ,
            anniversaryTimestamp = "TS_ANNIV",
            firstMetTimestamp = null,
            serverTimestamp = "SERVER_TIME",
            deleteSentinel = "DELETE_FIELD",
        )
        assertEquals(
            setOf("sharedTheme", "anniversaryDate", "firstMetDate", "updatedAt"),
            payload.keys,
        )
        assertEquals("ROSE_QUARTZ", payload["sharedTheme"])
        assertEquals("TS_ANNIV", payload["anniversaryDate"])
        assertEquals("DELETE_FIELD", payload["firstMetDate"])
        assertEquals("SERVER_TIME", payload["updatedAt"])
    }

    @Test
    fun parsesTurkishAndIsoDatesAndRejectsInvalidOrFutureDates() {
        val today = LocalDate.of(2026, 12, 30)
        assertNull(CoupleDocumentMapper.parseDateInputToEpochMillis("  ", today).getOrThrow())

        val trMillis = CoupleDocumentMapper.parseDateInputToEpochMillis("14.02.2025", today).getOrThrow()!!
        val isoMillis = CoupleDocumentMapper.parseDateInputToEpochMillis("2025-02-14", today).getOrThrow()!!
        assertEquals(trMillis, isoMillis)
        assertEquals("14.02.2025", CoupleDocumentMapper.formatEpochForInput(trMillis))
        assertEquals("14 Şub 2025", CoupleDocumentMapper.formatEpochForDisplay(trMillis))

        assertTrue(CoupleDocumentMapper.parseDateInputToEpochMillis("32.02.2025", today).isFailure)
        assertTrue(CoupleDocumentMapper.parseDateInputToEpochMillis("31.12.2026", today).isFailure)
    }

    @Test
    fun calculatesDaysTogetherAccurately() {
        val start = LocalDate.of(2026, 12, 20).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val now = LocalDate.of(2026, 12, 30).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        assertEquals(10, CoupleDocumentMapper.daysTogetherSince(start, now))
        assertEquals(0, CoupleDocumentMapper.daysTogetherSince(now, start))
    }

    @Test
    fun mapsCoupleDocumentSafely() {
        val couple = CoupleDocumentMapper.mapToCouple(
            data = mapOf(
                "memberIds" to listOf("uid_a", "uid_b"),
                "status" to "ACTIVE",
                "sharedTheme" to "SILVER_MOON",
                "streakCount" to 14L,
                "totalScanCount" to 42L,
            ),
            fallbackCoupleId = "cpl_42",
        )
        assertEquals("cpl_42", couple.coupleId)
        assertEquals(CoupleStatus.ACTIVE, couple.status)
        assertEquals(SharedTheme.SILVER_MOON, couple.sharedTheme)
        assertEquals(14, couple.streakCount)
        assertEquals(42, couple.totalScanCount)
    }
}
