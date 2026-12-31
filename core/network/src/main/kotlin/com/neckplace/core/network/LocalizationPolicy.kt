package com.neckplace.core.network

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Pure Kotlin localization fallback helpers and WCAG 2.1 contrast ratio validation
 * for Neckplace's luxury dark palettes and large-font accessibility checks.
 */
object LocalizationPolicy {
    const val WCAG_AA_NORMAL_TEXT = 4.5
    const val WCAG_AA_LARGE_TEXT = 3.0

    fun resolveAppLocale(rawTag: String?): AppLocale {
        val clean = rawTag?.trim()?.lowercase().orEmpty()
        return if (clean.startsWith("en")) AppLocale.EN else AppLocale.TR
    }

    fun relativeLuminance(rgbHex: Int): Double {
        fun channel(shift: Int): Double {
            val srgb = ((rgbHex ushr shift) and 0xFF) / 255.0
            return if (srgb <= 0.03928) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        val r = channel(16)
        val g = channel(8)
        val b = channel(0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(foregroundHex: Int, backgroundHex: Int): Double {
        val l1 = relativeLuminance(foregroundHex)
        val l2 = relativeLuminance(backgroundHex)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun meetsWcagAA(
        foregroundHex: Int,
        backgroundHex: Int,
        isLargeText: Boolean = false,
    ): Boolean {
        val threshold = if (isLargeText) WCAG_AA_LARGE_TEXT else WCAG_AA_NORMAL_TEXT
        return contrastRatio(foregroundHex, backgroundHex) >= threshold
    }

    fun navLabelFor(route: String, locale: AppLocale): String = when (route.trim().lowercase()) {
        "biz" -> if (locale == AppLocale.EN) "Us" else "Biz"
        "kolyem" -> if (locale == AppLocale.EN) "Necklace" else "Kolyem"
        "anilar" -> if (locale == AppLocale.EN) "Memories" else "Anılar"
        "ayarlar" -> if (locale == AppLocale.EN) "Settings" else "Ayarlar"
        else -> if (locale == AppLocale.EN) "Us" else "Biz"
    }

    fun describeFontScaleCategory(fontScale: Float): String = when {
        fontScale >= 1.5f -> "XL"
        fontScale >= 1.2f -> "L"
        else -> "DEFAULT"
    }
}
