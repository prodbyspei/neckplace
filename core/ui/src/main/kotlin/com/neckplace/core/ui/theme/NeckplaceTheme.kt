package com.neckplace.core.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neckplace.core.model.SharedTheme

object NeckplaceColors {
    val ObsidianVoid = Color(0xFF070709)
    val ObsidianBackground = Color(0xFF0B0B0E)
    val ObsidianSurface = Color(0xFF14141A)
    val ObsidianSurfaceElevated = Color(0xFF1C1C24)
    val HairlineSubtle = Color(0xFF262630)
    val IvoryPrimary = Color(0xFFF5F2EB)
    val StoneSecondary = Color(0xFFA8A39A)
    val AshMuted = Color(0xFF8C8880)
    val SuccessSage = Color(0xFF7CC4A4)
    val ErrorCrimson = Color(0xFFE56B6F)

    val GoldPrimary = Color(0xFFD4AF7A)
    val GoldContainer = Color(0xFF2B2318)
    val GoldBorder = Color(0xFF6B583B)

    val SilverPrimary = Color(0xFFC9CDD4)
    val SilverContainer = Color(0xFF202329)
    val SilverBorder = Color(0xFF5A606B)

    val RosePrimary = Color(0xFFE0A8B8)
    val RoseContainer = Color(0xFF2B1F24)
    val RoseBorder = Color(0xFF6E4E58)

    val ObsidianPlatinumPrimary = Color(0xFFB8B5B0)
    val ObsidianPlatinumContainer = Color(0xFF1D1D22)
    val ObsidianPlatinumBorder = Color(0xFF4A4A54)
}

fun previewColorFor(accent: NecklaceMaterialAccent): Color = when (accent) {
    NecklaceMaterialAccent.GOLD -> NeckplaceColors.GoldPrimary
    NecklaceMaterialAccent.SILVER -> NeckplaceColors.SilverPrimary
    NecklaceMaterialAccent.ROSE_GOLD -> NeckplaceColors.RosePrimary
    NecklaceMaterialAccent.OBSIDIAN -> NeckplaceColors.ObsidianPlatinumPrimary
}

@Immutable
data class NeckplaceExtendedColors(
    val borderAccent: Color,
    val hairline: Color,
    val glow: Color,
    val success: Color,
)

private val LocalExtendedColors = staticCompositionLocalOf {
    NeckplaceExtendedColors(
        borderAccent = NeckplaceColors.GoldBorder,
        hairline = NeckplaceColors.HairlineSubtle,
        glow = NeckplaceColors.GoldPrimary.copy(alpha = 0.28f),
        success = NeckplaceColors.SuccessSage,
    )
}

val NeckplaceTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 48.sp,
        lineHeight = 54.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.2.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.6.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.2.sp,
    ),
)

val NeckplaceShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NeckplaceTheme(
    sharedTheme: SharedTheme = SharedTheme.OBSIDIAN_GOLD,
    materialAccent: NecklaceMaterialAccent? = null,
    content: @Composable () -> Unit,
) {
    val resolvedAccent = materialAccent ?: NecklaceMaterialThemeResolver.fromSharedTheme(sharedTheme)
    val targetPrimary: Color
    val targetContainer: Color
    val targetBorderAccent: Color
    val glowAlpha: Float

    when (resolvedAccent) {
        NecklaceMaterialAccent.GOLD -> {
            targetPrimary = NeckplaceColors.GoldPrimary
            targetContainer = NeckplaceColors.GoldContainer
            targetBorderAccent = NeckplaceColors.GoldBorder
            glowAlpha = 0.28f
        }
        NecklaceMaterialAccent.SILVER -> {
            targetPrimary = NeckplaceColors.SilverPrimary
            targetContainer = NeckplaceColors.SilverContainer
            targetBorderAccent = NeckplaceColors.SilverBorder
            glowAlpha = 0.24f
        }
        NecklaceMaterialAccent.ROSE_GOLD -> {
            targetPrimary = NeckplaceColors.RosePrimary
            targetContainer = NeckplaceColors.RoseContainer
            targetBorderAccent = NeckplaceColors.RoseBorder
            glowAlpha = 0.26f
        }
        NecklaceMaterialAccent.OBSIDIAN -> {
            targetPrimary = NeckplaceColors.ObsidianPlatinumPrimary
            targetContainer = NeckplaceColors.ObsidianPlatinumContainer
            targetBorderAccent = NeckplaceColors.ObsidianPlatinumBorder
            glowAlpha = 0.22f
        }
    }

    val colorAnimSpec = tween<Color>(durationMillis = 420, easing = FastOutSlowInEasing)
    val primary by animateColorAsState(targetPrimary, colorAnimSpec, label = "themePrimary")
    val container by animateColorAsState(targetContainer, colorAnimSpec, label = "themeContainer")
    val borderAccent by animateColorAsState(targetBorderAccent, colorAnimSpec, label = "themeBorder")

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = NeckplaceColors.ObsidianBackground,
        primaryContainer = container,
        onPrimaryContainer = primary,
        background = NeckplaceColors.ObsidianBackground,
        onBackground = NeckplaceColors.IvoryPrimary,
        surface = NeckplaceColors.ObsidianSurface,
        onSurface = NeckplaceColors.IvoryPrimary,
        surfaceVariant = NeckplaceColors.ObsidianSurfaceElevated,
        onSurfaceVariant = NeckplaceColors.StoneSecondary,
        outline = NeckplaceColors.HairlineSubtle,
        error = NeckplaceColors.ErrorCrimson,
        onError = NeckplaceColors.ObsidianBackground,
    )

    val extendedColors = NeckplaceExtendedColors(
        borderAccent = borderAccent,
        hairline = NeckplaceColors.HairlineSubtle,
        glow = primary.copy(alpha = glowAlpha),
        success = NeckplaceColors.SuccessSage,
    )

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NeckplaceTypography,
            shapes = NeckplaceShapes,
            content = content,
        )
    }
}

object NeckplaceThemeTokens {
    val extendedColors: NeckplaceExtendedColors
        @Composable get() = LocalExtendedColors.current
}
