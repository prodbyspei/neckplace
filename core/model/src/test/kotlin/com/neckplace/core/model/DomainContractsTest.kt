package com.neckplace.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainContractsTest {
    @Test
    fun mapsAllKnownApiErrorCodes() {
        val codes = listOf(
            "INVALID_REQUEST",
            "SELF_PAIR_NOT_ALLOWED",
            "UNAUTHENTICATED",
            "INVALID_TAG",
            "REPLAY_DETECTED",
            "NECKLACE_LOCKED",
            "NOT_FOUND",
            "ALREADY_CLAIMED",
            "ALREADY_PAIRED",
            "INVITE_EXPIRED",
            "RATE_LIMITED",
            "NETWORK_UNAVAILABLE",
            "NFC_UNAVAILABLE",
            "NFC_DISABLED",
            "PERMISSION_DENIED",
        )
        codes.forEach { code ->
            val err = NecklaceError.fromErrorCode(code, "msg")
            assertEquals(code, err.code)
        }
    }

    @Test
    fun mapsLowercaseAndUnknownErrorCodesSafely() {
        val claimed = NecklaceError.fromErrorCode(" already_claimed ", "taken")
        assertTrue(claimed is NecklaceError.AlreadyClaimed)

        val unknown = NecklaceError.fromErrorCode("SOMETHING_NEW", "oops", requestId = "req_1")
        assertTrue(unknown is NecklaceError.InternalError)
        assertEquals("req_1", (unknown as NecklaceError.InternalError).requestId)
    }

    @Test
    fun resultMapAndFoldWorkAsExpected() {
        val success: NecklaceResult<Int> = NecklaceResult.Success(21)
        val doubled = success.map { it * 2 }
        assertEquals(42, doubled.fold(onSuccess = { it }, onFailure = { -1 }))

        val failure: NecklaceResult<Int> = NecklaceResult.Failure(NecklaceError.InvalidTag("bad"))
        assertEquals(
            "INVALID_TAG",
            failure.map { it + 1 }.fold(onSuccess = { "OK" }, onFailure = { it.code }),
        )
    }

    @Test
    fun scanOutcomeKeepsOptionalFieldsNullByDefault() {
        val outcome = ScanOutcome(
            action = ScanAction.CLAIM_WIZARD,
            necklace = ScannedNecklaceSummary(
                serialNo = "NP-2026-000999",
                modelCode = "SILVER_HEART_V1",
                chipType = ChipType.NTAG215,
                status = NecklaceStatus.UNCLAIMED,
                hasPairGroup = true,
            ),
        )
        assertEquals(null, outcome.scanUpdate)
        assertEquals(null, outcome.lostFound)
        assertTrue(outcome.necklace.hasPairGroup)
    }
}
