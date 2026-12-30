package com.neckplace.core.network

import com.neckplace.core.model.PulseEvent
import com.neckplace.core.model.PulseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PulseDocumentMapperTest {
    @Test
    fun allPulsePatternsHaveValidTimingsAndAmplitudes() {
        PulseType.entries.forEach { type ->
            val spec = PulseDocumentMapper.patternFor(type)
            assertTrue("${type.name} timings empty", spec.timings.isNotEmpty())
            assertEquals("${type.name} array length mismatch", spec.timings.size, spec.amplitudes.size)
            assertEquals(0L, spec.timings.first())
            spec.timings.forEach { duration ->
                assertTrue("negative duration for ${type.name}", duration >= 0L)
            }
            spec.amplitudes.forEach { amp ->
                assertTrue("amplitude out of range for ${type.name}", amp in 0..255)
            }
            assertEquals(-1, spec.repeatIndex)
        }
    }

    @Test
    fun createAndReadUpdateMatchFirestoreRulesAllowedKeys() {
        val createPayload = PulseDocumentMapper.buildCreatePulseDocument(
            senderUid = "uid_me",
            type = PulseType.HEARTBEAT,
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(setOf("senderUid", "type", "createdAt"), createPayload.keys)
        assertEquals("uid_me", createPayload["senderUid"])
        assertEquals("HEARTBEAT", createPayload["type"])
        assertEquals("SERVER_TIME", createPayload["createdAt"])

        val readPayload = PulseDocumentMapper.buildMarkReadUpdate("SERVER_TIME")
        assertEquals(setOf("readAt"), readPayload.keys)
        assertEquals("SERVER_TIME", readPayload["readAt"])
    }

    @Test
    fun mapsValidPulseDocumentAndRejectsCorruptRecords() {
        val mapped = PulseDocumentMapper.mapToPulseEvent(
            data = mapOf(
                "senderUid" to "uid_partner",
                "type" to "HUG",
                "createdAt" to 1_700_000_000_000L,
                "readAt" to 1_700_000_005_000L,
            ),
            id = "p_1",
            timestampMillisExtractor = { it as? Long },
        )
        assertNotNull(mapped)
        assertEquals("p_1", mapped?.id)
        assertEquals(PulseType.HUG, mapped?.type)
        assertEquals(1_700_000_005_000L, mapped?.readAtEpochMillis)

        val invalid = PulseDocumentMapper.mapToPulseEvent(
            data = mapOf("senderUid" to "uid_partner", "type" to "UNKNOWN", "createdAt" to 10L),
            id = "p_bad",
            timestampMillisExtractor = { it as? Long },
        )
        assertNull(invalid)
    }

    @Test
    fun identifiesUnreadIncomingPulsesCorrectly() {
        val unreadIncoming = PulseEvent("p1", "uid_partner", PulseType.MISS_YOU, 1_000L, null)
        val readIncoming = PulseEvent("p2", "uid_partner", PulseType.MISS_YOU, 1_000L, 2_000L)
        val ownSent = PulseEvent("p3", "uid_me", PulseType.HEARTBEAT, 1_000L, null)

        assertTrue(PulseDocumentMapper.isIncomingUnread(unreadIncoming, "uid_me"))
        assertFalse(PulseDocumentMapper.isIncomingUnread(readIncoming, "uid_me"))
        assertFalse(PulseDocumentMapper.isIncomingUnread(ownSent, "uid_me"))
    }

    @Test
    fun providesTurkishLabelsForEveryPulseType() {
        assertEquals("Kalp Atışı", PulseDocumentMapper.displayLabelTr(PulseType.HEARTBEAT))
        assertEquals("Seni Özledim", PulseDocumentMapper.displayLabelTr(PulseType.MISS_YOU))
        assertEquals("Sarıl", PulseDocumentMapper.displayLabelTr(PulseType.HUG))
        assertEquals("Seni Düşünüyorum", PulseDocumentMapper.displayLabelTr(PulseType.THINKING))
    }
}
