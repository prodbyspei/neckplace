package com.neckplace.app.widget

import androidx.compose.ui.graphics.Color
import com.neckplace.core.model.SharedTheme

data class NeckplaceWidgetPalette(
    val background: Color,
    val surfaceElevated: Color,
    val primary: Color,
    val primaryContainer: Color,
    val onPrimary: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val success: Color,
)

fun resolveWidgetPalette(theme: SharedTheme): NeckplaceWidgetPalette {
    val background = Color(0xFF14141A)
    val surfaceElevated = Color(0xFF1C1C24)
    val onPrimary = Color(0xFF0B0B0E)
    val onSurface = Color(0xFFF5F3EF)
    val onSurfaceMuted = Color(0xFFA6A3AD)
    val success = Color(0xFF68B684)

    return when (theme) {
        SharedTheme.OBSIDIAN_GOLD -> NeckplaceWidgetPalette(
            background = background,
            surfaceElevated = surfaceElevated,
            primary = Color(0xFFD4AF7A),
            primaryContainer = Color(0xFF2B2318),
            onPrimary = onPrimary,
            onSurface = onSurface,
            onSurfaceMuted = onSurfaceMuted,
            success = success,
        )
        SharedTheme.SILVER_MOON -> NeckplaceWidgetPalette(
            background = background,
            surfaceElevated = surfaceElevated,
            primary = Color(0xFFC9CDD4),
            primaryContainer = Color(0xFF202329),
            onPrimary = onPrimary,
            onSurface = onSurface,
            onSurfaceMuted = onSurfaceMuted,
            success = success,
        )
        SharedTheme.ROSE_QUARTZ -> NeckplaceWidgetPalette(
            background = background,
            surfaceElevated = surfaceElevated,
            primary = Color(0xFFE0A8B8),
            primaryContainer = Color(0xFF2B1F24),
            onPrimary = onPrimary,
            onSurface = onSurface,
            onSurfaceMuted = onSurfaceMuted,
            success = success,
        )
    }
}
