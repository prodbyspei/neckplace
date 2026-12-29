package com.neckplace.core.nfc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NfcProvisionSpecTest {
    @Test
    fun buildsValidProvisionUrlAndRejectsInvalidSerial() {
        val ok = NfcProvisionSpec.buildTagUrl(" NP-TEST-000101 ")
        assertTrue(ok.isSuccess)
        assertEquals("https://neckplace.app/t/NP-TEST-000101", ok.getOrThrow())

        assertTrue(NfcProvisionSpec.buildTagUrl("ab").isFailure)
        assertTrue(NfcProvisionSpec.buildTagUrl("NP/../HACK").isFailure)
        assertTrue(NfcProvisionSpec.buildTagUrl("").isFailure)
    }

    @Test
    fun estimatesReasonableByteSizeForNtag215() {
        val url = "https://neckplace.app/t/NP-TEST-000101"
        val size = NfcProvisionSpec.estimateMessageBytes(url)
        // NTAG215 holds ~504 bytes of user memory; URI + AAR must fit comfortably.
        assertTrue("Expected size in 40..120 bytes, got $size", size in 40..120)
    }

    @Test
    fun verifyReadBackRequiresMatchingSerialAndOwnAar() {
        val valid = NdefMessageParser.parseRecords(
            uriCandidates = listOf("https://neckplace.app/t/NP-TEST-000101"),
            aarPackages = listOf(NdefMessageParser.APP_PACKAGE_NAME),
        )
        assertTrue(NfcProvisionSpec.verifyReadBack("NP-TEST-000101", valid))
        assertFalse(NfcProvisionSpec.verifyReadBack("NP-TEST-999999", valid))

        val foreign = NdefMessageParser.parseRecords(
            uriCandidates = listOf("https://neckplace.app/t/NP-TEST-000101"),
            aarPackages = listOf("com.other.app"),
        )
        assertFalse(NfcProvisionSpec.verifyReadBack("NP-TEST-000101", foreign))

        val missingAar = NdefMessageParser.parseRecords(
            uriCandidates = listOf("https://neckplace.app/t/NP-TEST-000101"),
            aarPackages = emptyList(),
        )
        assertFalse(NfcProvisionSpec.verifyReadBack("NP-TEST-000101", missingAar))
    }
}
