package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType
import org.junit.Assert.assertEquals
import org.junit.Test

class NfcTagClassifierTest {
    @Test
    fun classifiesNtag213Ntag215Ntag216AndGeneric() {
        assertEquals(ChipType.NTAG_GENERIC, NfcTagClassifier.classifyByMaxSize(null))
        assertEquals(ChipType.NTAG_GENERIC, NfcTagClassifier.classifyByMaxSize(0))
        assertEquals(ChipType.NTAG213, NfcTagClassifier.classifyByMaxSize(137))
        assertEquals(ChipType.NTAG213, NfcTagClassifier.classifyByMaxSize(144))
        assertEquals(ChipType.NTAG215, NfcTagClassifier.classifyByMaxSize(492))
        assertEquals(ChipType.NTAG215, NfcTagClassifier.classifyByMaxSize(504))
        assertEquals(ChipType.NTAG216, NfcTagClassifier.classifyByMaxSize(868))
    }
}
