package com.neckplace.core.nfc

import com.neckplace.core.model.ChipType
import java.util.Locale

enum class FieldTestCategory(val labelTr: String) {
    HARDWARE_CASE("Donanım & Kılıf"),
    LOCK_SCREEN("Kilit Ekranı"),
    APP_LINKS("App Links & AAR"),
    BATTERY_SAVER("Pil Tasarrufu"),
    OFFLINE_SYNC("Çevrimdışı"),
    MULTI_TAG("Çoklu & Güvenlik"),
}

data class FieldTestScenario(
    val id: String,
    val category: FieldTestCategory,
    val titleTr: String,
    val stepsTr: String,
    val expectedTr: String,
    val recommendedChip: String = "NTAG213 / 215 / 216",
)

data class DeviceFieldSnapshot(
    val manufacturer: String,
    val model: String,
    val androidSdk: Int,
    val appVersion: String,
    val nfcAvailability: NfcAvailability,
    val lastDetectedChip: ChipType? = null,
    val batterySaverActive: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
    val passedScenarioIds: Set<String> = emptySet(),
    val notes: String = "",
)

data class FieldReadinessSummary(
    val passedCount: Int,
    val totalCount: Int,
    val completionPercent: Int,
    val isReadyForRelease: Boolean,
    val labelTr: String,
)

/**
 * Pure Kotlin field-testing matrix, OEM NFC/battery tips, and PII-free diagnostic report builder
 * for real-device validation (Day 42).
 */
object NfcFieldDiagnostics {

    val scenarios: List<FieldTestScenario> = listOf(
        FieldTestScenario(
            id = "case_bare_ntag",
            category = FieldTestCategory.HARDWARE_CASE,
            titleTr = "Kılıfsız standart okutma",
            stepsTr = "Kılıfı çıkar, ekran açıkken kolyeyi anten bölgesine 1–2 sn yaklaştır.",
            expectedTr = "Titreşim + doğrulama veya sertifika ekranı 2 sn içinde açılır.",
        ),
        FieldTestScenario(
            id = "case_thick_or_ring",
            category = FieldTestCategory.HARDWARE_CASE,
            titleTr = "Kalın kılıf / cüzdan / metal halka testi",
            stepsTr = "Günlük kalın kılıf (ve varsa manyetik halka) takılıyken 3 farklı açıdan dene.",
            expectedTr = "Kısa temasta algılama başarısı veya metal engeli uyarısı net gözlenir.",
        ),
        FieldTestScenario(
            id = "lock_screen_behavior",
            category = FieldTestCategory.LOCK_SCREEN,
            titleTr = "Kilitli ekran vs. açık ekran",
            stepsTr = "Ekran kilitliyken kolyeyi yaklaştır; ardından kilidi açıp tekrar dene.",
            expectedTr = "Android kilitliyken güvenli biçimde açmaz; kilit açılınca doğrudan okur.",
        ),
        FieldTestScenario(
            id = "app_closed_applink",
            category = FieldTestCategory.APP_LINKS,
            titleTr = "Uygulama kapalıyken App Link + AAR açılışı",
            stepsTr = "Uygulamayı son uygulamalardan kapat ve kolyeyi ana ekrandayken okut.",
            expectedTr = "Neckplace otomatik açılır ve bekleyen NFC yükü doğrudan Tara ekranına gider.",
        ),
        FieldTestScenario(
            id = "battery_saver_doze",
            category = FieldTestCategory.BATTERY_SAVER,
            titleTr = "Pil tasarrufu & arka plan kısıtlaması",
            stepsTr = "Pil tasarrufunu aç; 2 dk bekle ve bildirim / pulse alımını kontrol et.",
            expectedTr = "Uygulama açılışında durum tutarlı kalır; kısıtlama notu rapora eklenir.",
        ),
        FieldTestScenario(
            id = "offline_airplane_sync",
            category = FieldTestCategory.OFFLINE_SYNC,
            titleTr = "Uçak modunda kuyruk & otomatik gönderim",
            stepsTr = "Uçak modunu aç, ruh hali/pulse gönder; sonra bağlantıyı geri aç.",
            expectedTr = "İşlem kuyruğa eklenir ve internet gelince WorkManager ile gönderilir.",
        ),
        FieldTestScenario(
            id = "rapid_double_tap",
            category = FieldTestCategory.MULTI_TAG,
            titleTr = "Arka arkaya hızlı dokundurma",
            stepsTr = "Aynı etiketi 3 saniye içinde art arda 2 kez yaklaştır.",
            expectedTr = "Çift ekran/çökme oluşmaz; tek doğrulama akışı stabil çalışır.",
        ),
        FieldTestScenario(
            id = "foreign_or_empty_tag",
            category = FieldTestCategory.MULTI_TAG,
            titleTr = "Boş veya yabancı etiket kontrolü",
            stepsTr = "Biçimlendirilmemiş boş bir NTAG veya farklı uygulama etiketini okut.",
            expectedTr = "Uygulama çökmez; anlaşılır Türkçe uyarı kartı görünür.",
        ),
        FieldTestScenario(
            id = "biometric_gate_nfc",
            category = FieldTestCategory.LOCK_SCREEN,
            titleTr = "Biyometrik kilit aktifken NFC okutma",
            stepsTr = "Ayarlar'dan Biyometrik Kilit'i aç, uygulamayı arka plana atıp etiketi okut.",
            expectedTr = "Önce biyometrik doğrulama istenir; açılınca veri güvenle gösterilir.",
        ),
        FieldTestScenario(
            id = "provision_write_verify",
            category = FieldTestCategory.APP_LINKS,
            titleTr = "NTAG213 provizyon yazma → okuma döngüsü",
            stepsTr = "Debug Simülatör'den test seri no yazma modunu açıp boş etikete yaz ve tekrar oku.",
            expectedTr = "Yazma sonrası URI + AAR geri okuması başarılı olarak raporlanır.",
            recommendedChip = "NTAG213 (137 B)",
        ),
    )

    fun buildOemTipsTr(manufacturer: String?): List<String> {
        val key = manufacturer?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when {
            key.contains("samsung") -> listOf(
                "Samsung anteni çoğunlukla arka kameranın hemen yanında veya orta-üst kısımdadır.",
                "Pil ayarlarında Neckplace için 'Sınırsız' seçeneği bildirim/WorkManager gecikmesini azaltır.",
                "One UI 'Uykuya Alınan Uygulamalar' listesinden Neckplace'i hariç tut.",
            )
            key.contains("xiaomi") || key.contains("redmi") || key.contains("poco") -> listOf(
                "MIUI/HyperOS anteni genelde üst-orta kamera bloğu çevresindedir; yavaşça 2 sn beklet.",
                "Uygulama bilgisi → Otomatik başlatma izni ver ve pil tasarrufunu 'Kısıtlama yok' yap.",
            )
            key.contains("huawei") || key.contains("honor") -> listOf(
                "Anten genelde üst kenara yakın kamera bölgesindedir.",
                "Pil → Uygulama başlatma ayarında 'Otomatik yönet' yerine manuel arka plan çalışmasına izin ver.",
            )
            key.contains("oneplus") || key.contains("oppo") || key.contains("realme") -> listOf(
                "Anten arka kapağın orta-üst kısmındadır; kalın silikon kılıfta üstten hafifçe kaydır.",
                "Arka plan etkinliğine izin ver ve uyku modu optimizasyonunu devre dışı bırak.",
            )
            key.contains("google") -> listOf(
                "Pixel telefonlarda NFC anteni genellikle arka kameranın hemen altındaki merkez bölgededir.",
                "Kilit açıkken hızlı okuma için 'Ekran kilidi açıkken NFC' ayarının etkin olduğundan emin ol.",
            )
            else -> listOf(
                "NFC anteni çoğu Android cihazda arka üst veya orta kısımdadır; 1–2 sn sabit tut.",
                "Bildirim veya çevrimdışı senkron gecikirse sistem pil optimizasyonunu 'Kısıtlama yok' yap.",
            )
        }
    }

    fun evaluateReadiness(
        passedScenarioIds: Set<String>,
        allScenarios: List<FieldTestScenario> = scenarios,
    ): FieldReadinessSummary {
        val validIds = allScenarios.map { it.id }.toSet()
        val passed = passedScenarioIds.count { it in validIds }
        val total = allScenarios.size
        val percent = if (total == 0) 0 else (passed * 100) / total
        val ready = total > 0 && passed == total
        val label = when {
            ready -> "Saha testi tamamlandı (%100)"
            passed == 0 -> "Henüz test işaretlenmedi"
            else -> "$passed / $total senaryo doğrulandı (%$percent)"
        }
        return FieldReadinessSummary(
            passedCount = passed,
            totalCount = total,
            completionPercent = percent,
            isReadyForRelease = ready,
            labelTr = label,
        )
    }

    /**
     * Generates a PII-free Markdown summary suitable for copying into a GitHub issue.
     */
    fun formatDiagnosticReport(snapshot: DeviceFieldSnapshot): String {
        val readiness = evaluateReadiness(snapshot.passedScenarioIds)
        val nfcLabel = when (snapshot.nfcAvailability) {
            NfcAvailability.AVAILABLE -> "Açık"
            NfcAvailability.DISABLED -> "Kapalı"
            NfcAvailability.UNSUPPORTED -> "Desteklenmiyor"
        }
        val chipLabel = snapshot.lastDetectedChip?.name ?: "Henüz okutulmadı"
        val cleanNote = snapshot.notes.trim()

        return buildString {
            appendLine("## Neckplace Gerçek Cihaz & NFC Saha Test Raporu")
            appendLine("- **Cihaz:** ${snapshot.manufacturer.trim().ifEmpty { "Bilinmiyor" }} ${snapshot.model.trim().ifEmpty { "" }}".trimEnd())
            appendLine("- **Android SDK:** API ${snapshot.androidSdk}")
            appendLine("- **Uygulama Sürümü:** ${snapshot.appVersion}")
            appendLine("- **NFC Durumu:** $nfcLabel")
            appendLine("- **Son Algılanan Çip:** $chipLabel")
            appendLine("- **Pil Tasarrufu:** ${if (snapshot.batterySaverActive) "Açık" else "Kapalı"}")
            appendLine("- **Pil Optimizasyonu Muafiyeti:** ${if (snapshot.ignoringBatteryOptimizations) "Var" else "Yok"}")
            appendLine("- **Sonuç:** ${readiness.labelTr}")
            appendLine()
            appendLine("### Senaryo Kontrol Listesi")
            scenarios.forEach { scenario ->
                val mark = if (scenario.id in snapshot.passedScenarioIds) "x" else " "
                appendLine("- [$mark] **${scenario.titleTr}** (${scenario.category.labelTr})")
            }
            if (cleanNote.isNotEmpty()) {
                appendLine()
                appendLine("### Gözlem Notu")
                appendLine(cleanNote.take(500))
            }
        }.trimEnd()
    }
}
