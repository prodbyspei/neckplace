package com.neckplace.core.database

import com.neckplace.core.model.SharedTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoupleWidgetPolicyTest {

    @Test
    fun encodeAndDecodeRoundTripPreservesTurkishFieldsAndTheme() {
        val original = CoupleWidgetSnapshot(
            isSignedIn = true,
            isPaired = true,
            coupleId = "cpl_live_abc123",
            currentUid = "uid_owner_1",
            daysLabel = "365 Gün",
            daysSubtitle = "Yıldönümü: 14 Şub 2025",
            partnerName = "Ece Yılmaz",
            partnerMoodLabel = "Özledim",
            sharedThemeName = SharedTheme.ROSE_QUARTZ.name,
            hapticEnabled = false,
            lastFeedback = "Seni Düşünüyorum gönderildi",
            lastFeedbackAtMillis = 1_700_000_000_000L,
            updatedAtMillis = 1_700_000_005_000L,
        )

        val encoded = CoupleWidgetPolicy.encodeSnapshot(original)
        val decoded = CoupleWidgetPolicy.decodeSnapshot(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun decodeMalformedOrShortPayloadFallsBackSafely() {
        assertEquals(CoupleWidgetSnapshot(), CoupleWidgetPolicy.decodeSnapshot(null))
        assertEquals(CoupleWidgetSnapshot(), CoupleWidgetPolicy.decodeSnapshot("invalid"))
        assertEquals(
            CoupleWidgetSnapshot(),
            CoupleWidgetPolicy.decodeSnapshot(MemoryInteractionPolicy.encodeStringList(listOf("1", "0"))),
        )
    }

    @Test
    fun sanitizeTextCollapsesWhitespaceAndTruncatesWithEllipsis() {
        assertEquals(
            "Merhaba dünya",
            CoupleWidgetPolicy.sanitizeText("  Merhaba\n   dünya \r ", "Yedek", 30),
        )
        assertEquals(
            "Yedek",
            CoupleWidgetPolicy.sanitizeText("   \n ", "Yedek", 30),
        )
        val longResult = CoupleWidgetPolicy.sanitizeText("Çok uzun bir partner adı yazıldı", "Yedek", 12)
        assertTrue(longResult.length <= 12)
        assertTrue(longResult.endsWith("…"))
    }

    @Test
    fun resolveActiveFeedbackRespectsTtlAndRejectsFutureTimestamps() {
        val now = 1_700_000_200_000L
        val fresh = CoupleWidgetSnapshot(
            lastFeedback = "Seni Düşünüyorum gönderildi",
            lastFeedbackAtMillis = now - 30_000L,
        )
        val expired = fresh.copy(
            lastFeedbackAtMillis = now - CoupleWidgetPolicy.FEEDBACK_TTL_MS - 1_000L,
        )
        val future = fresh.copy(
            lastFeedbackAtMillis = now + 5_000L,
        )

        assertEquals("Seni Düşünüyorum gönderildi", CoupleWidgetPolicy.resolveActiveFeedback(fresh, now))
        assertNull(CoupleWidgetPolicy.resolveActiveFeedback(expired, now))
        assertNull(CoupleWidgetPolicy.resolveActiveFeedback(future, now))
    }

    @Test
    fun quickPulseGatingAndStatusBadgeReflectAuthAndPairing() {
        val signedOut = CoupleWidgetSnapshot(isSignedIn = false, isPaired = false)
        assertFalse(CoupleWidgetPolicy.canSendQuickPulse(signedOut))
        assertEquals("Giriş yap", CoupleWidgetPolicy.statusBadgeText(signedOut))

        val unpaired = CoupleWidgetSnapshot(isSignedIn = true, isPaired = false, currentUid = "u1")
        assertFalse(CoupleWidgetPolicy.canSendQuickPulse(unpaired))
        assertEquals("Eşleşme bekleniyor", CoupleWidgetPolicy.statusBadgeText(unpaired))

        val debugPaired = unpaired.copy(isPaired = true, coupleId = "cpl_debug_1")
        assertTrue(CoupleWidgetPolicy.canSendQuickPulse(debugPaired))
        assertEquals("Önizleme", CoupleWidgetPolicy.statusBadgeText(debugPaired))
        assertFalse(CoupleWidgetPolicy.isRemoteCoupleId(debugPaired.coupleId))

        val remotePaired = unpaired.copy(isPaired = true, coupleId = "cpl_prod_xyz")
        assertTrue(CoupleWidgetPolicy.canSendQuickPulse(remotePaired))
        assertEquals("Bağlı", CoupleWidgetPolicy.statusBadgeText(remotePaired))
        assertTrue(CoupleWidgetPolicy.isRemoteCoupleId(remotePaired.coupleId))
    }
}
