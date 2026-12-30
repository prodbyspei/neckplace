package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NecklaceUriParserTest {
    @Test
    fun parsesValidStandardUrlAndDetectsNtag213BySize() {
        val generic = NecklaceUriParser.parse("https://neckplace.app/t/NP-2026-000123")
        assertTrue(generic.isSuccess)
        assertEquals("NP-2026-000123", generic.getOrThrow().serialNo)
        assertEquals(ChipType.NTAG_GENERIC, generic.getOrThrow().chipType)

        val ntag213 = NecklaceUriParser.parse(
            rawUrl = "https://neckplace.app/t/NP-2026-000123",
            detectedNdefMaxBytes = 137,
        )
        assertTrue(ntag213.isSuccess)
        assertEquals(ChipType.NTAG213, ntag213.getOrThrow().chipType)
    }

    @Test
    fun detectsNtag424DnaWhenSunParamsPresent() {
        val result = NecklaceUriParser.parse(
            "https://neckplace.app/t/NP-2026-000124?picc=AABBCC&cmac=112233",
        )
        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertEquals(ChipType.NTAG424_DNA, payload.chipType)
        assertEquals("AABBCC", payload.piccData)
        assertEquals("112233", payload.cmac)
    }

    @Test
    fun rejectsUnknownHostOrScheme() {
        assertTrue(NecklaceUriParser.parse("http://neckplace.app/t/NP-2026-000123").isFailure)
        assertTrue(NecklaceUriParser.parse("https://evil.example/t/NP-2026-000123").isFailure)
    }

    @Test
    fun rejectsInvalidSerialCharacters() {
        assertTrue(NecklaceUriParser.parse("https://neckplace.app/t/../secret").isFailure)
        assertTrue(NecklaceUriParser.parse("https://neckplace.app/t/").isFailure)
    }
}
