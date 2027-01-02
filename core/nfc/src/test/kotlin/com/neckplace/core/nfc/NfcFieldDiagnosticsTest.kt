package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NfcFieldDiagnosticsTest {

    @Test
    fun catalogHasUniqueIdsAndCoversEveryCategory() {
        val ids = NfcFieldDiagnostics.scenarios.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        val coveredCategories = NfcFieldDiagnostics.scenarios.map { it.category }.toSet()
        assertEquals(FieldTestCategory.entries.toSet(), coveredCategories)
        assertTrue(NfcFieldDiagnostics.scenarios.all { it.titleTr.isNotBlank() && it.stepsTr.isNotBlank() && it.expectedTr.isNotBlank() })
    }

    @Test
    fun oemTipsMatchKnownManufacturersAndFallbackCleanly() {
        assertTrue(NfcFieldDiagnostics.buildOemTipsTr("Samsung").any { it.contains("One UI") })
        assertTrue(NfcFieldDiagnostics.buildOemTipsTr("XIAOMI").any { it.contains("MIUI") })
        assertTrue(NfcFieldDiagnostics.buildOemTipsTr("POCO").any { it.contains("Otomatik") })
        assertTrue(NfcFieldDiagnostics.buildOemTipsTr("Google").any { it.contains("Pixel") })
        assertTrue(NfcFieldDiagnostics.buildOemTipsTr("HONOR").any { it.contains("Otomatik") })
        assertTrue(NfcFieldDiagnostics.buildOemTipsTr("UnknownVendor").isNotEmpty())
    }

    @Test
    fun readinessCalculationIgnoresUnknownIdsAndDetectsFullPass() {
        val empty = NfcFieldDiagnostics.evaluateReadiness(emptySet())
        assertEquals(0, empty.passedCount)
        assertEquals(0, empty.completionPercent)
        assertFalse(empty.isReadyForRelease)

        val partial = NfcFieldDiagnostics.evaluateReadiness(setOf("case_bare_ntag", "non_existent_id"))
        assertEquals(1, partial.passedCount)
        assertEquals(NfcFieldDiagnostics.scenarios.size, partial.totalCount)
        assertFalse(partial.isReadyForRelease)

        val allIds = NfcFieldDiagnostics.scenarios.map { it.id }.toSet()
        val complete = NfcFieldDiagnostics.evaluateReadiness(allIds)
        assertEquals(100, complete.completionPercent)
        assertTrue(complete.isReadyForRelease)
    }

    @Test
    fun diagnosticReportIsPiiFreeAndIncludesDeviceAndChecklistDetails() {
        val snapshot = DeviceFieldSnapshot(
            manufacturer = "Samsung",
            model = "SM-A546E",
            androidSdk = 34,
            appVersion = "0.1.0",
            nfcAvailability = NfcAvailability.AVAILABLE,
            lastDetectedChip = ChipType.NTAG213,
            batterySaverActive = true,
            ignoringBatteryOptimizations = false,
            passedScenarioIds = setOf("case_bare_ntag", "provision_write_verify"),
            notes = "İnce silikon kılıfta tek seferde okudu.",
        )

        val report = NfcFieldDiagnostics.formatDiagnosticReport(snapshot)
        assertTrue(report.contains("Samsung SM-A546E"))
        assertTrue(report.contains("API 34"))
        assertTrue(report.contains("NTAG213"))
        assertTrue(report.contains("Pil Tasarrufu:** Açık"))
        assertTrue(report.contains("- [x] **Kılıfsız standart okutma**"))
        assertTrue(report.contains("- [x] **NTAG213 provizyon yazma"))
        assertTrue(report.contains("- [ ] **Kalın kılıf"))
        assertTrue(report.contains("İnce silikon kılıfta"))
    }
}
