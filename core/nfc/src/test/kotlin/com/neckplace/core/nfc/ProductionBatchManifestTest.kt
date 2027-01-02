package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductionBatchManifestTest {
    private val sampleHash = "a".repeat(64)

    @Test
    fun parsesAndRoundTripsValidPairSetAndSingleRecord() {
        val csv = """
            # Neckplace sample batch
            ${ProductionBatchManifest.CSV_HEADER}
            NP-2027-000001,BATCH-2027-01,PAIR_SET_GOLD_V1,NTAG424_DNA,PG-2027-001,2027-01-02,$sampleHash
            NP-2027-000002,BATCH-2027-01,PAIR_SET_GOLD_V1,NTAG424_DNA,PG-2027-001,2027-01-02,
            NP-2027-000003,BATCH-2027-01,SILVER_HEART_V1,NTAG213,,2027-01-02,
        """.trimIndent()

        val result = ProductionBatchManifest.parseAndValidateCsv(csv)
        assertTrue(result.isValid)
        assertEquals(3, result.records.size)
        assertEquals(1, result.pairSetCount)
        assertEquals(1, result.singleCount)
        assertNull(result.records.last().pairGroupId)
        assertEquals(ChipType.NTAG213, result.records.last().chipType)

        val reExported = ProductionBatchManifest.exportCsv(result.records)
        val roundTripped = ProductionBatchManifest.parseAndValidateCsv(reExported)
        assertTrue(roundTripped.isValid)
        assertEquals(result.records, roundTripped.records)
    }

    @Test
    fun rejectsDuplicateSerialSimulatorChipBadPairCountAndPlaintextCode() {
        val invalidCsv = """
            ${ProductionBatchManifest.CSV_HEADER}
            NP-DUP-001,BATCH-01,SILVER_HEART_V1,NTAG213,,2027-01-02,PLAIN-CODE
            NP-DUP-001,BATCH-01,SILVER_HEART_V1,SIMULATOR,,2027-13-40,
            NP-ORPHAN-001,BATCH-01,SILVER_HEART_V1,NTAG213,PG-ORPHAN,2027-01-02,
        """.trimIndent()

        val result = ProductionBatchManifest.parseAndValidateCsv(invalidCsv)
        assertFalse(result.isValid)
        val messages = result.errors.joinToString("\n") { it.reasonTr }
        assertTrue(messages.contains("Tekrarlanan serialNo"))
        assertTrue(messages.contains("SIMULATOR"))
        assertTrue(messages.contains("SHA-256"))
        assertTrue(messages.contains("tarih"))
        assertTrue(messages.contains("tam 2 kolye"))
    }

    @Test
    fun rejectsMissingOrWrongHeader() {
        assertFalse(ProductionBatchManifest.parseAndValidateCsv("").isValid)
        val badHeader = ProductionBatchManifest.parseAndValidateCsv(
            "serial,batch\nNP-1,B1",
        )
        assertFalse(badHeader.isValid)
        assertTrue(badHeader.errors.first().reasonTr.contains("Geçersiz CSV başlığı"))
    }

    @Test
    fun buildsAdminSeedJsonAndProvisionUrlMatchingSchema() {
        val record = BatchTagRecord(
            serialNo = "NP-2027-000010",
            batchId = "BATCH-2027-01",
            modelCode = "ROSE_GOLD_HEART_V1",
            chipType = ChipType.NTAG424_DNA,
            pairGroupId = "PG-2027-009",
            manufacturedDateIso = "2027-01-02",
            activationCodeHash = sampleHash,
        )

        assertEquals(
            "https://neckplace.app/t/NP-2027-000010",
            ProductionBatchManifest.formatProvisionUrl(record.serialNo),
        )
        val json = ProductionBatchManifest.buildAdminSeedJson(listOf(record))
        assertTrue(json.contains("\"serialNo\": \"NP-2027-000010\""))
        assertTrue(json.contains("\"status\": \"UNCLAIMED\""))
        assertTrue(json.contains("\"lostModeEnabled\": false"))
        assertTrue(json.contains("\"scanCount\": 0"))
        assertTrue(json.contains("\"provisionUrl\": \"https://neckplace.app/t/NP-2027-000010\""))
    }
}
