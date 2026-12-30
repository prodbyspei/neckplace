package com.neckplace.core.network

import com.neckplace.core.model.TimeCapsule
import com.neckplace.core.model.UnlockType
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeCapsuleDocumentMapperTest {
    private val nowMillis = Instant.parse("2026-12-30T12:00:00Z").toEpochMilli()
    private val futureMillis = Instant.parse("2027-02-14T00:00:00Z").toEpochMilli()

    @Test
    fun validatesDateAndScanCountCapsulesStrictly() {
        assertNull(
            TimeCapsuleDocumentMapper.validateCapsuleDraft(
                title = "Yıldönümü Kapsülü",
                body = "Seni her geçen gün daha çok seviyorum.",
                mediaUrl = "https://cdn.neckplace.app/capsule/pic.jpg",
                unlockType = UnlockType.DATE,
                unlockAtEpochMillis = futureMillis,
                unlockScanTarget = null,
                currentTotalScans = 12,
                nowEpochMillis = nowMillis,
            ),
        )
        assertNotNull(
            TimeCapsuleDocumentMapper.validateCapsuleDraft(
                title = "Geçmiş Tarih",
                body = "Mesaj",
                mediaUrl = null,
                unlockType = UnlockType.DATE,
                unlockAtEpochMillis = nowMillis - 1000L,
                unlockScanTarget = null,
                currentTotalScans = 12,
                nowEpochMillis = nowMillis,
            ),
        )
        assertNotNull(
            TimeCapsuleDocumentMapper.validateCapsuleDraft(
                title = "Düşük Hedef",
                body = "Mesaj",
                mediaUrl = null,
                unlockType = UnlockType.SCAN_COUNT,
                unlockAtEpochMillis = null,
                unlockScanTarget = 12,
                currentTotalScans = 12,
                nowEpochMillis = nowMillis,
            ),
        )
        assertNull(
            TimeCapsuleDocumentMapper.validateCapsuleDraft(
                title = "50. Okutma",
                body = "Sürpriz!",
                mediaUrl = null,
                unlockType = UnlockType.SCAN_COUNT,
                unlockAtEpochMillis = null,
                unlockScanTarget = 50,
                currentTotalScans = 12,
                nowEpochMillis = nowMillis,
            ),
        )
        assertNotNull(
            TimeCapsuleDocumentMapper.validateCapsuleDraft(
                title = "Kötü URL",
                body = "Mesaj",
                mediaUrl = "http://insecure.example.com/a.jpg",
                unlockType = UnlockType.SCAN_COUNT,
                unlockAtEpochMillis = null,
                unlockScanTarget = 50,
                currentTotalScans = 12,
                nowEpochMillis = nowMillis,
            ),
        )
    }

    @Test
    fun buildsMutuallyExclusiveMetadataAndStrictPayload() {
        val dateMeta = TimeCapsuleDocumentMapper.buildCreateCapsuleMetadata(
            creatorUid = "uid_me",
            title = "  Sevgililer Günü  ",
            unlockType = UnlockType.DATE,
            unlockAtTimestamp = "UNLOCK_TS",
            unlockScanTarget = 99,
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(setOf("creatorUid", "title", "unlockType", "unlockAt", "createdAt"), dateMeta.keys)
        assertFalse(dateMeta.containsKey("unlockScanTarget"))

        val scanMeta = TimeCapsuleDocumentMapper.buildCreateCapsuleMetadata(
            creatorUid = "uid_me",
            title = "100. Dokunuş",
            unlockType = UnlockType.SCAN_COUNT,
            unlockAtTimestamp = "IGNORED",
            unlockScanTarget = 100,
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(setOf("creatorUid", "title", "unlockType", "unlockScanTarget", "createdAt"), scanMeta.keys)
        assertFalse(scanMeta.containsKey("unlockAt"))

        val payloadNoMedia = TimeCapsuleDocumentMapper.buildCreateCapsulePayload(
            creatorUid = "uid_me",
            body = "  Sürpriz mesaj  ",
            mediaUrl = "   ",
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(setOf("creatorUid", "body", "createdAt"), payloadNoMedia.keys)

        val payloadWithMedia = TimeCapsuleDocumentMapper.buildCreateCapsulePayload(
            creatorUid = "uid_me",
            body = "Anı",
            mediaUrl = "https://cdn.neckplace.app/p.jpg",
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals("https://cdn.neckplace.app/p.jpg", payloadWithMedia["mediaUrl"])
    }

    @Test
    fun evaluatesUnlockStateForBothTypes() {
        val dateCapsule = TimeCapsule(
            id = "c1",
            creatorUid = "uid_partner",
            title = "Gelecek",
            unlockType = UnlockType.DATE,
            unlockAtEpochMillis = futureMillis,
            createdAtEpochMillis = nowMillis,
        )
        assertFalse(TimeCapsuleDocumentMapper.isUnlocked(dateCapsule, 0, nowMillis))
        assertTrue(TimeCapsuleDocumentMapper.isUnlocked(dateCapsule, 0, futureMillis))
        assertTrue(TimeCapsuleDocumentMapper.isUnlocked(dateCapsule, 0, futureMillis + 1000L))

        val scanCapsule = TimeCapsule(
            id = "c2",
            creatorUid = "uid_partner",
            title = "Okutma",
            unlockType = UnlockType.SCAN_COUNT,
            unlockScanTarget = 25,
            createdAtEpochMillis = nowMillis,
        )
        assertFalse(TimeCapsuleDocumentMapper.isUnlocked(scanCapsule, 24, nowMillis))
        assertTrue(TimeCapsuleDocumentMapper.isUnlocked(scanCapsule, 25, nowMillis))
    }

    @Test
    fun formatsCountdownAndProgressAccurately() {
        val dateCapsule = TimeCapsule(
            id = "c1",
            creatorUid = "uid_partner",
            title = "Yıldönümü",
            unlockType = UnlockType.DATE,
            unlockAtEpochMillis = futureMillis,
            createdAtEpochMillis = nowMillis,
        )
        assertTrue(TimeCapsuleDocumentMapper.formatCountdownLabelTr(dateCapsule, 0, nowMillis).contains("46 gün kaldı"))
        assertEquals("Kilit açıldı · Okumaya hazır", TimeCapsuleDocumentMapper.formatCountdownLabelTr(dateCapsule, 0, futureMillis))

        val soonCapsule = dateCapsule.copy(unlockAtEpochMillis = nowMillis + 5 * 3_600_000L)
        assertTrue(TimeCapsuleDocumentMapper.formatCountdownLabelTr(soonCapsule, 0, nowMillis).contains("5 saat kaldı"))

        val scanCapsule = TimeCapsule(
            id = "c2",
            creatorUid = "uid_partner",
            title = "50. Dokunuş",
            unlockType = UnlockType.SCAN_COUNT,
            unlockScanTarget = 50,
            createdAtEpochMillis = nowMillis,
        )
        assertEquals("12 / 50 okutma · 38 kaldı", TimeCapsuleDocumentMapper.formatCountdownLabelTr(scanCapsule, 12, nowMillis))
        assertEquals(0.24f, TimeCapsuleDocumentMapper.progressFraction(scanCapsule, 12, nowMillis), 0.001f)
    }

    @Test
    fun parseFutureDateAcceptsTurkishAndIsoAndRejectsPast() {
        assertTrue(TimeCapsuleDocumentMapper.parseFutureDateToEpochMillis("14.02.2027", nowMillis).isSuccess)
        assertTrue(TimeCapsuleDocumentMapper.parseFutureDateToEpochMillis("2027-02-14", nowMillis).isSuccess)
        assertTrue(TimeCapsuleDocumentMapper.parseFutureDateToEpochMillis("30.12.2026", nowMillis).isFailure)
        assertTrue(TimeCapsuleDocumentMapper.parseFutureDateToEpochMillis("geçersiz", nowMillis).isFailure)
        assertTrue(TimeCapsuleDocumentMapper.parseFutureDateToEpochMillis("  ", nowMillis).isFailure)
    }
}
