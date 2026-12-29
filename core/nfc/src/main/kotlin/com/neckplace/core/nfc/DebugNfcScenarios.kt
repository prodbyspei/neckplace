package com.neckplace.core.nfc

import com.neckplace.core.model.ScanAction

/**
 * Deterministic NFC tag simulation scenarios routed through the real [NdefTagExtractor] /
 * [NecklaceUriParser] pipeline so debug builds behave identically to physical tag taps.
 */
data class DebugNfcScenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val rawUrl: String,
    val uidHex: String,
    val expectedAction: ScanAction?,
) {
    fun toReadEvent(): NfcReadEvent = NdefTagExtractor.extractNecklaceEvent(
        uriCandidates = listOf(rawUrl),
        uidHex = uidHex,
    )
}

object DebugNfcScenarios {
    val all: List<DebugNfcScenario> = listOf(
        DebugNfcScenario(
            id = "UNCLAIMED_SINGLE",
            title = "Yeni Tekli Kolye",
            subtitle = "UNCLAIMED · NTAG213 / 215 / 216 · Sahiplenme sihirbazı",
            rawUrl = "${NdefMessageParser.TAG_URL_PREFIX}NP-SIM-SINGLE-001",
            uidHex = "04A10102030480",
            expectedAction = ScanAction.CLAIM_WIZARD,
        ),
        DebugNfcScenario(
            id = "UNCLAIMED_PAIR",
            title = "Yeni Çift Seti Kolye",
            subtitle = "UNCLAIMED · NTAG 424 DNA · Eş kolye grubu",
            rawUrl = "${NdefMessageParser.TAG_URL_PREFIX}NP-SIM-PAIR-001?picc=SIMPAIR1&cmac=CMAC0001",
            uidHex = "04A20102030480",
            expectedAction = ScanAction.CLAIM_WIZARD,
        ),
        DebugNfcScenario(
            id = "SELF",
            title = "Kendi Kolyem",
            subtitle = "ACTIVE (Ben) · Sertifika & hızlı aksiyonlar",
            rawUrl = "${NdefMessageParser.TAG_URL_PREFIX}NP-SIM-SELF-001",
            uidHex = "04A30102030480",
            expectedAction = ScanAction.SELF_ACTIONS,
        ),
        DebugNfcScenario(
            id = "PARTNER",
            title = "Partnerin Kolyesi",
            subtitle = "ACTIVE (Partner) · NTAG 424 DNA · Gizli not açma",
            rawUrl = "${NdefMessageParser.TAG_URL_PREFIX}NP-SIM-PARTNER-001?picc=SIMPART1&cmac=CMAC0002",
            uidHex = "04A40102030480",
            expectedAction = ScanAction.PARTNER_ACTIONS,
        ),
        DebugNfcScenario(
            id = "ALREADY_OWNED",
            title = "Başkasına Kayıtlı Kolye",
            subtitle = "ACTIVE (Yabancı) · Sahip bilgisi gizlenir",
            rawUrl = "${NdefMessageParser.TAG_URL_PREFIX}NP-SIM-OWNED-001",
            uidHex = "04A50102030480",
            expectedAction = ScanAction.ALREADY_OWNED,
        ),
        DebugNfcScenario(
            id = "LOST",
            title = "Kayıp Modu (Lost & Found)",
            subtitle = "LOST · Bulan kişiye güvenli mesaj",
            rawUrl = "${NdefMessageParser.TAG_URL_PREFIX}NP-SIM-LOST-001",
            uidHex = "04A60102030480",
            expectedAction = ScanAction.LOST_FOUND,
        ),
        DebugNfcScenario(
            id = "LOCKED",
            title = "Dondurulmuş / Kilitli Kolye",
            subtitle = "LOCKED · Destek incelemesinde",
            rawUrl = "${NdefMessageParser.TAG_URL_PREFIX}NP-SIM-LOCKED-001",
            uidHex = "04A70102030480",
            expectedAction = ScanAction.LOCKED,
        ),
        DebugNfcScenario(
            id = "INVALID",
            title = "Sahte / Yabancı Etiket",
            subtitle = "INVALID · Desteklenmeyen alan adı",
            rawUrl = "https://evil.example/t/FAKE-999",
            uidHex = "04FF0000000001",
            expectedAction = null,
        ),
    )
}
