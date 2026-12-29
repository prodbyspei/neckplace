package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NdefTagExtractorTest {
    @Test
    fun returnsEmptyTagWhenNoUriRecords() {
        val event = NdefTagExtractor.extractNecklaceEvent(emptyList(), uidHex = "04AABB")
        assertTrue(event is NfcReadEvent.EmptyTag)
        assertEquals("04AABB", (event as NfcReadEvent.EmptyTag).uidHex)
    }

    @Test
    fun picksValidNeckplaceUriFromMixedRecords() {
        val event = NdefTagExtractor.extractNecklaceEvent(
            uriCandidates = listOf(
                "https://other.example/foo",
                "https://neckplace.app/t/NP-2026-000777?picc=AA&cmac=BB",
            ),
            uidHex = "04112233",
        )
        assertTrue(event is NfcReadEvent.Success)
        val success = event as NfcReadEvent.Success
        assertEquals("NP-2026-000777", success.payload.serialNo)
        assertEquals(ChipType.NTAG424_DNA, success.payload.chipType)
        assertEquals("04112233", success.uidHex)
    }

    @Test
    fun returnsInvalidTagWhenNoCandidateMatchesNeckplace() {
        val event = NdefTagExtractor.extractNecklaceEvent(
            uriCandidates = listOf("https://evil.example/t/NP-2026-000001"),
            uidHex = "0499",
        )
        assertTrue(event is NfcReadEvent.InvalidTag)
        assertEquals("0499", (event as NfcReadEvent.InvalidTag).uidHex)
    }

    @Test
    fun formatsBytesToUppercaseHex() {
        assertEquals("04AABB0F", NdefTagExtractor.bytesToHex(byteArrayOf(0x04, 0xAA.toByte(), 0xBB.toByte(), 0x0F)))
        assertNull(NdefTagExtractor.bytesToHex(null))
        assertNull(NdefTagExtractor.bytesToHex(byteArrayOf()))
    }
}
