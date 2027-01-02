package com.neckplace.core.database

import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineSyncPayloadRoundTripTest {

    @Test
    fun secretNotePayloadPreservesTurkishCharactersNewlinesQuotesAndBackslashes() {
        val original = listOf(
            "Günaydın \"Aşkım\" \\ 2027",
            "Seni çok özledim!\nBugün öğleden sonra buluşalım: ğüşiöçİĞÜŞİÖÇ",
            "AUDIO",
            "https://example.com/voice/note_01.m4a?token=a&b=2",
        )

        val encoded = MemoryInteractionPolicy.encodeStringList(original)
        val decoded = MemoryInteractionPolicy.decodeStringList(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun secretNotePayloadHandlesEmptyTitleAndEmptyMediaUrl() {
        val original = listOf("", "Kısa gizli mesaj", "TEXT", "")
        val decoded = MemoryInteractionPolicy.decodeStringList(
            MemoryInteractionPolicy.encodeStringList(original),
        )

        assertEquals(original, decoded)
        assertEquals("", decoded[0])
        assertEquals("TEXT", decoded[2])
        assertEquals("", decoded[3])
    }

    @Test
    fun decodeReturnsEmptyListForCorruptPayloads() {
        assertEquals(emptyList<String>(), MemoryInteractionPolicy.decodeStringList(null))
        assertEquals(emptyList<String>(), MemoryInteractionPolicy.decodeStringList(""))
        assertEquals(emptyList<String>(), MemoryInteractionPolicy.decodeStringList("plain-text"))
        assertEquals(emptyList<String>(), MemoryInteractionPolicy.decodeStringList("[]"))
    }

    @Test
    fun mixedQueueKeepsFifoOrderWhileDeduplicatingOnlySameUserMood() {
        val pulse = PendingSyncAction(
            id = "p1",
            kind = PendingSyncKind.PULSE,
            coupleId = "c1",
            ownerUid = "u1",
            payloadPrimary = "HEARTBEAT",
            createdAtEpochMillis = 100L,
        )
        val mood1 = PendingSyncAction(
            id = "m1",
            kind = PendingSyncKind.MOOD,
            coupleId = "c1",
            ownerUid = "u1",
            payloadPrimary = "MISSING_YOU",
            createdAtEpochMillis = 200L,
        )
        val wish = PendingSyncAction(
            id = "w1",
            kind = PendingSyncKind.WISH,
            coupleId = "c1",
            ownerUid = "u1",
            payloadPrimary = "Kapadokya",
            payloadTertiary = "TRAVEL",
            createdAtEpochMillis = 300L,
        )
        val mood2 = mood1.copy(id = "m2", payloadPrimary = "LOVE", createdAtEpochMillis = 400L)

        var queue = emptyList<PendingSyncAction>()
        listOf(pulse, mood1, wish, mood2).forEach { action ->
            queue = OfflineSyncPolicy.enqueueWithCap(queue, action)
        }

        assertEquals(listOf("p1", "w1", "m2"), queue.map { it.id })
        assertEquals("LOVE", queue.last().payloadPrimary)
    }
}
