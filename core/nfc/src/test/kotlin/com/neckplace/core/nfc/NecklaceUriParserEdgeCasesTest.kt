package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NecklaceUriParserEdgeCasesTest {

    @Test
    fun parsesTrimmedUppercaseSchemeHostAndTrailingSlash() {
        val result = NecklaceUriParser.parse(
            rawUrl = "  HTTPS://NECKPLACE.APP/t/NP-2026-000999/  ",
            detectedNdefMaxBytes = 492,
        )
        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertEquals("NP-2026-000999", payload.serialNo)
        assertEquals(ChipType.NTAG215, payload.chipType)
        assertNull(payload.piccData)
        assertNull(payload.cmac)
    }

    @Test
    fun keepsSizeBasedChipTypeWhenOnlyOneSunParamIsPresent() {
        val piccOnly = NecklaceUriParser.parse(
            rawUrl = "https://neckplace.app/t/NP-2026-000501?picc=AABBCC",
            detectedNdefMaxBytes = 137,
        ).getOrThrow()
        assertEquals(ChipType.NTAG213, piccOnly.chipType)
        assertEquals("AABBCC", piccOnly.piccData)
        assertNull(piccOnly.cmac)

        val cmacOnly = NecklaceUriParser.parse(
            rawUrl = "https://neckplace.app/t/NP-2026-000502?cmac=112233",
            detectedNdefMaxBytes = 868,
        ).getOrThrow()
        assertEquals(ChipType.NTAG216, cmacOnly.chipType)
        assertNull(cmacOnly.piccData)
        assertEquals("112233", cmacOnly.cmac)
    }

    @Test
    fun enforcesSerialLengthPathPrefixAndMalformedQueryBoundaries() {
        assertTrue(NecklaceUriParser.parse("https://neckplace.app/t/ab").isFailure)
        assertTrue(NecklaceUriParser.parse("https://neckplace.app/t/" + "A".repeat(65)).isFailure)
        assertTrue(NecklaceUriParser.parse("https://neckplace.app/t/" + "A".repeat(64)).isSuccess)
        assertTrue(NecklaceUriParser.parse("https://neckplace.app/pair?code=123456").isFailure)
        assertTrue(NecklaceUriParser.parse("not a valid uri :::").isFailure)

        val ignoredKey = NecklaceUriParser.parse(
            rawUrl = "https://neckplace.app/t/NP-2026-000777?flagonly&picc=&cmac=",
            detectedNdefMaxBytes = 504,
        ).getOrThrow()
        assertEquals(ChipType.NTAG215, ignoredKey.chipType)
        assertNull(ignoredKey.piccData)
        assertNull(ignoredKey.cmac)
    }

    @Test
    fun classifiesNtagBoundaryCapacitiesDeterministically() {
        assertEquals(ChipType.NTAG_GENERIC, NfcTagClassifier.classifyByMaxSize(null))
        assertEquals(ChipType.NTAG_GENERIC, NfcTagClassifier.classifyByMaxSize(0))
        assertEquals(ChipType.NTAG213, NfcTagClassifier.classifyByMaxSize(137))
        assertEquals(ChipType.NTAG213, NfcTagClassifier.classifyByMaxSize(180))
        assertEquals(ChipType.NTAG215, NfcTagClassifier.classifyByMaxSize(181))
        assertEquals(ChipType.NTAG215, NfcTagClassifier.classifyByMaxSize(600))
        assertEquals(ChipType.NTAG216, NfcTagClassifier.classifyByMaxSize(601))
    }

    @Test
    fun parseLaunchUriFiltersUnrelatedLinksAndFlagsHttpDowngrade() {
        assertNull(NdefMessageParser.parseLaunchUri(null))
        assertNull(NdefMessageParser.parseLaunchUri("   "))
        assertNull(NdefMessageParser.parseLaunchUri("https://neckplace.app/pair?code=AB12CD"))

        val insecure = NdefMessageParser.parseLaunchUri("http://neckplace.app/t/NP-2026-000111")
        assertTrue(insecure is NfcReadEvent.InvalidTag)

        val valid = NdefMessageParser.parseLaunchUri("https://neckplace.app/t/NP-2026-000111")
        assertTrue(valid is NfcReadEvent.Success)
        assertEquals("NP-2026-000111", (valid as NfcReadEvent.Success).payload.serialNo)
    }

    @Test
    fun parseRecordsDistinguishesForeignAarFromMatchingNeckplaceAar() {
        val foreign = NdefMessageParser.parseRecords(
            uriCandidates = emptyList(),
            aarPackages = listOf("com.other.vendor"),
            uidHex = "04AABB",
        )
        assertTrue(foreign.hasForeignAppRecord)
        assertEquals("com.other.vendor", foreign.appRecordPackage)
        assertTrue(foreign.event is NfcReadEvent.InvalidTag)

        val matching = NdefMessageParser.parseRecords(
            uriCandidates = listOf("https://neckplace.app/t/NP-2026-000222"),
            aarPackages = listOf(NdefMessageParser.APP_PACKAGE_NAME),
            uidHex = "04CCDD",
            detectedNdefMaxBytes = 137,
        )
        assertFalse(matching.hasForeignAppRecord)
        assertEquals(NdefMessageParser.APP_PACKAGE_NAME, matching.appRecordPackage)
        assertTrue(matching.event is NfcReadEvent.Success)
        assertEquals(ChipType.NTAG213, (matching.event as NfcReadEvent.Success).payload.chipType)
    }
}
