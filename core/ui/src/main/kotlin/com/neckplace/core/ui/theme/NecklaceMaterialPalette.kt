package com.neckplace.core.ui.theme

import com.neckplace.core.model.SharedTheme
import java.util.Locale

enum class NecklaceMaterialAccent(
    val shortLabelTr: String,
    val fullLabelTr: String,
    val sharedTheme: SharedTheme,
) {
    GOLD(
        shortLabelTr = "Altın",
        fullLabelTr = "Şampanya Altın",
        sharedTheme = SharedTheme.OBSIDIAN_GOLD,
    ),
    SILVER(
        shortLabelTr = "Gümüş",
        fullLabelTr = "Ay Işığı Gümüş",
        sharedTheme = SharedTheme.SILVER_MOON,
    ),
    ROSE_GOLD(
        shortLabelTr = "Rose",
        fullLabelTr = "Rose Gold",
        sharedTheme = SharedTheme.ROSE_QUARTZ,
    ),
    OBSIDIAN(
        shortLabelTr = "Obsidyen",
        fullLabelTr = "Obsidyen Platin",
        sharedTheme = SharedTheme.OBSIDIAN_GOLD,
    ),
}

/**
 * Pure Kotlin resolver mapping Neckplace hardware `modelCode` strings
 * (e.g. `SILVER_HEART_V1`, `ROSE_GOLD_ARC`, `GOLD_COIN`, `ONYX_OBSIDIAN`)
 * to the corresponding metallic UI accent palette.
 */
object NecklaceMaterialThemeResolver {
    private val ROSE_TOKENS = listOf("ROSE_GOLD", "ROSEGOLD", "ROSE", "KUVARS", "QUARTZ", "BLUSH", "PINK")
    private val OBSIDIAN_TOKENS = listOf("OBSIDIAN", "OBSIDYEN", "ONYX", "BLACK", "SIYAH", "MATTE")
    private val SILVER_TOKENS = listOf("SILVER", "GUMUS", "MOON", "PLATINUM", "CHROME", "STEEL")
    private val GOLD_TOKENS = listOf("GOLD", "ALTIN", "CHAMPAGNE", "BRASS")

    fun detectMaterialFromModelCode(modelCode: String?): NecklaceMaterialAccent? {
        val normalized = modelCode
            ?.trim()
            ?.uppercase(Locale.ROOT)
            ?.takeIf { it.isNotEmpty() }
            ?: return null

        // Check rose gold before gold so "ROSE_GOLD_HEART" never misclassifies as plain gold.
        return when {
            ROSE_TOKENS.any { normalized.contains(it) } -> NecklaceMaterialAccent.ROSE_GOLD
            OBSIDIAN_TOKENS.any { normalized.contains(it) } -> NecklaceMaterialAccent.OBSIDIAN
            SILVER_TOKENS.any { normalized.contains(it) } -> NecklaceMaterialAccent.SILVER
            GOLD_TOKENS.any { normalized.contains(it) } -> NecklaceMaterialAccent.GOLD
            else -> null
        }
    }

    fun fromSharedTheme(theme: SharedTheme): NecklaceMaterialAccent = when (theme) {
        SharedTheme.OBSIDIAN_GOLD -> NecklaceMaterialAccent.GOLD
        SharedTheme.SILVER_MOON -> NecklaceMaterialAccent.SILVER
        SharedTheme.ROSE_QUARTZ -> NecklaceMaterialAccent.ROSE_GOLD
    }

    fun fromStoredName(rawName: String?, fallbackTheme: SharedTheme): NecklaceMaterialAccent {
        return NecklaceMaterialAccent.entries.firstOrNull {
            it.name.equals(rawName?.trim(), ignoreCase = true)
        } ?: fromSharedTheme(fallbackTheme)
    }

    fun shouldSuggestAutoMatch(
        detected: NecklaceMaterialAccent?,
        current: NecklaceMaterialAccent,
    ): Boolean = detected != null && detected != current
}
