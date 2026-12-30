package com.neckplace.app.ui

import com.neckplace.core.model.ChipType

enum class ClaimWizardStep(val stepIndex: Int) {
    VERIFYING(0),
    PREVIEW(1),
    NICKNAME(2),
    SUBMITTING(2),
    SUCCESS(3),
    ERROR(3),
}

/**
 * Pure Kotlin formatting and validation rules for the Necklace Claim Wizard,
 * kept aligned with `firestore.rules` (`nickname <= 60`).
 */
object ClaimWizardPolicy {
    const val MAX_NICKNAME_LENGTH = 60

    val suggestedNicknames: List<String> = listOf(
        "Kalbimin Yarısı",
        "Yıldızım",
        "İlk Hediyem",
    )

    fun normalizeNickname(raw: String): String? =
        raw.trim().takeIf { it.isNotEmpty() }

    fun validateNickname(raw: String): String? = when {
        raw.trim().length > MAX_NICKNAME_LENGTH ->
            "Takma ad en fazla $MAX_NICKNAME_LENGTH karakter olabilir."
        else -> null
    }

    fun formatModelLabel(modelCode: String): String = when (modelCode.trim().uppercase()) {
        "SILVER_HEART_V1" -> "Silver Heart v1"
        "GOLD_MOON_V1" -> "Gold Moon v1"
        "PAIR_SET_GOLD_V1" -> "Gold Pair Set v1"
        "ROSE_STAR_V1" -> "Rose Star v1"
        else -> modelCode
            .trim()
            .replace('_', ' ')
            .lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifEmpty { "Neckplace Koleksiyon" }
    }

    fun formatChipLabel(chipType: ChipType): String = when (chipType) {
        ChipType.NTAG213 -> "NTAG 213"
        ChipType.NTAG215 -> "NTAG 215"
        ChipType.NTAG216 -> "NTAG 216"
        ChipType.NTAG_GENERIC -> "NTAG (Standart)"
        ChipType.NTAG424_DNA -> "NTAG 424 DNA"
        ChipType.SIMULATOR -> "Simülatör"
    }

    fun buildPreviewSubtitle(hasPairGroup: Boolean): String = if (hasPairGroup) {
        "Çift Seti · Eş kolye ile bağlanmaya hazır"
    } else {
        "Tekli Koleksiyon · Kişisel dijital sertifika"
    }
}
