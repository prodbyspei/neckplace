package com.neckplace.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineSyncPolicyTest {

    @Test
    fun retryableErrorDetectionMatchesNetworkFailuresOnly() {
        assertTrue(OfflineSyncPolicy.isRetryableErrorMessage("İnternet bağlantısı sağlanamadı, tekrar dene."))
        assertTrue(OfflineSyncPolicy.isRetryableErrorMessage("UNAVAILABLE: network timeout"))
        assertTrue(OfflineSyncPolicy.isRetryableErrorMessage("Device appears offline"))
        assertFalse(OfflineSyncPolicy.isRetryableErrorMessage("Firestore izni reddedildi."))
        assertFalse(OfflineSyncPolicy.isRetryableErrorMessage("Geçersiz başlık."))
        assertFalse(OfflineSyncPolicy.isRetryableErrorMessage(null))
    }

    @Test
    fun enqueueDeduplicatesPendingMoodUpdatesForSameUser() {
        val older = PendingSyncAction(
            id = "m1",
            kind = PendingSyncKind.MOOD,
            coupleId = "c1",
            ownerUid = "u1",
            payloadPrimary = "HAPPY",
            createdAtEpochMillis = 1_000L,
        )
        val otherUser = older.copy(id = "m2", ownerUid = "u2", createdAtEpochMillis = 1_500L)
        val newer = older.copy(id = "m3", payloadPrimary = "LOVE", createdAtEpochMillis = 2_000L)

        val result = OfflineSyncPolicy.enqueueWithCap(listOf(older, otherUser), newer)
        assertEquals(2, result.size)
        assertEquals(listOf("m2", "m3"), result.map { it.id })
        assertEquals("LOVE", result.last().payloadPrimary)
    }

    @Test
    fun enqueueCapsQueueSizeEvictingOldestEntries() {
        val initial = (1..OfflineSyncPolicy.MAX_QUEUE_SIZE).map { idx ->
            PendingSyncAction(
                id = "p_$idx",
                kind = PendingSyncKind.PULSE,
                coupleId = "c1",
                ownerUid = "u1",
                payloadPrimary = "HEARTBEAT",
                createdAtEpochMillis = idx.toLong(),
            )
        }
        val extra = PendingSyncAction(
            id = "p_new",
            kind = PendingSyncKind.PULSE,
            coupleId = "c1",
            ownerUid = "u1",
            payloadPrimary = "THINKING",
            createdAtEpochMillis = 999L,
        )

        val capped = OfflineSyncPolicy.enqueueWithCap(initial, extra)
        assertEquals(OfflineSyncPolicy.MAX_QUEUE_SIZE, capped.size)
        assertEquals("p_2", capped.first().id)
        assertEquals("p_new", capped.last().id)
    }

    @Test
    fun retryAttemptStopsAtMaxAttempts() {
        val base = PendingSyncAction(
            id = "a1",
            kind = PendingSyncKind.WISH,
            coupleId = "c1",
            ownerUid = "u1",
            payloadPrimary = "Kapadokya",
            attempts = OfflineSyncPolicy.MAX_ATTEMPTS - 1,
        )
        assertTrue(OfflineSyncPolicy.shouldRetry(base))
        val incremented = OfflineSyncPolicy.computeNextAttempt(base)
        assertEquals(OfflineSyncPolicy.MAX_ATTEMPTS, incremented.attempts)
        assertFalse(OfflineSyncPolicy.shouldRetry(incremented))
    }

    @Test
    fun summaryFormattingCoversZeroSingleAndMultiplePendingActions() {
        assertTrue(OfflineSyncPolicy.summarizeQueueTr(0).contains("Senkronize"))
        assertTrue(OfflineSyncPolicy.summarizeQueueTr(1).contains("1 işlem"))
        assertTrue(OfflineSyncPolicy.summarizeQueueTr(4).contains("4 işlem"))
        assertTrue(OfflineSyncPolicy.summarizeQueueEn(0).contains("Synced"))
        assertTrue(OfflineSyncPolicy.summarizeQueueEn(2).contains("2 actions"))
    }
}
