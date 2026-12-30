package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NdefMessageParserTest {
    @Test
    fun parsesValidNeckplaceUriWithMatchingAar() {
        val parsed = NdefMessageParser.parseRecords(
            uriCandidates = listOf("https://neckplace.app/t/NP-2026-000501"),
            aarPackages = listOf(NdefMessageParser.APP_PACKAGE_NAME),
            uidHex = "04CAFE",
            detectedNdefMaxBytes = 137,
        )
        assertTrue(parsed.event is NfcReadEvent.Success)
        assertEquals(NdefMessageParser.APP_PACKAGE_NAME, parsed.appRecordPackage)
        assertFalse(parsed.hasForeignAppRecord)
        val success = parsed.event as NfcReadEvent.Success
        assertEquals("NP-2026-000501", success.payload.serialNo)
        assertEquals(ChipType.NTAG213, success.payload.chipType)
    }

    @Test
    fun flagsForeignAppRecordWithoutUriAsInvalid() {
        val parsed = NdefMessageParser.parseRecords(
            uriCandidates = emptyList(),
            aarPackages = listOf("com.other.vendor"),
        )
        assertTrue(parsed.event is NfcReadEvent.InvalidTag)
        assertTrue(parsed.hasForeignAppRecord)
        assertEquals("com.other.vendor", parsed.appRecordPackage)
    }

    @Test
    fun parseLaunchUriHandlesValidInvalidAndUnrelatedLinks() {
        assertNull(NdefMessageParser.parseLaunchUri(null))
        assertNull(NdefMessageParser.parseLaunchUri("https://google.com"))

        val valid = NdefMessageParser.parseLaunchUri(
            "https://neckplace.app/t/NP-2026-000502?picc=AA11&cmac=BB22",
        )
        assertTrue(valid is NfcReadEvent.Success)
        assertEquals(ChipType.NTAG424_DNA, (valid as NfcReadEvent.Success).payload.chipType)

        val badScheme = NdefMessageParser.parseLaunchUri("http://neckplace.app/t/NP-2026-000502")
        assertTrue(badScheme is NfcReadEvent.InvalidTag)

        val badSerial = NdefMessageParser.parseLaunchUri("https://neckplace.app/t/x")
        assertTrue(badSerial is NfcReadEvent.InvalidTag)
    }
}
