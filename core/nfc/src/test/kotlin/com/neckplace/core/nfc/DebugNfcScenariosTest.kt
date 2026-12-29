package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DebugNfcScenariosTest {
    @Test
    fun definesAllEightUniqueScenarios() {
        val scenarios = DebugNfcScenarios.all
        assertEquals(8, scenarios.size)
        assertEquals(8, scenarios.map { it.id }.toSet().size)
    }

    @Test
    fun validScenariosPassThroughRealUriParser() {
        val valid = DebugNfcScenarios.all.filter { it.id != "INVALID" }
        assertEquals(7, valid.size)
        valid.forEach { scenario ->
            val event = scenario.toReadEvent()
            assertTrue("Expected success for ${scenario.id}", event is NfcReadEvent.Success)
        }
    }

    @Test
    fun pairAndPartnerScenariosDetectNtag424Dna() {
        val pair = DebugNfcScenarios.all.first { it.id == "UNCLAIMED_PAIR" }.toReadEvent() as NfcReadEvent.Success
        val partner = DebugNfcScenarios.all.first { it.id == "PARTNER" }.toReadEvent() as NfcReadEvent.Success
        assertEquals(ChipType.NTAG424_DNA, pair.payload.chipType)
        assertEquals(ChipType.NTAG424_DNA, partner.payload.chipType)
    }

    @Test
    fun invalidScenarioIsRejectedAsInvalidTag() {
        val event = DebugNfcScenarios.all.first { it.id == "INVALID" }.toReadEvent()
        assertTrue(event is NfcReadEvent.InvalidTag)
    }
}
