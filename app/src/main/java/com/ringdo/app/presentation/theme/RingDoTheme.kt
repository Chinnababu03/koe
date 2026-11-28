package com.ringdo.app.presentation.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ringdo.app.R

// ── Typography: Manrope (Headings & Numbers) + Inter (Body & UI) ─────────────
@OptIn(ExperimentalTextApi::class)
val ManropeFontFamily = FontFamily(
    Font(
        resId = R.font.manrope,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.manrope,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.manrope,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.manrope,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

@OptIn(ExperimentalTextApi::class)
val InterFontFamily = FontFamily(
    Font(
        resId = R.font.inter,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.inter,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.inter,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.inter,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

val RingDoTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = ManropeFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

// ── Option 2: Bento Spatial Glass (Dark Mode) ────────────────────────────────
val BentoDarkBg = Color(0xFF0D1017)
val BentoDarkSurface = Color(0xFF151A24)
val BentoDarkSurfaceElevated = Color(0xFF1C2331)
val BentoCoral = Color(0xFFFF5A36)
val BentoMint = Color(0xFF34D399)
val BentoGlassBorder = Color(0x24FFFFFF)
val BentoGlassSubtleBorder = Color(0x14FFFFFF)

private val DarkColorScheme = darkColorScheme(
    primary = BentoCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3A1D18),
    onPrimaryContainer = Color(0xFFFFDAD1),
    secondary = BentoMint,
    onSecondary = Color(0xFF06281E),
    secondaryContainer = Color(0xFF12322A),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = BentoMint,
    onTertiary = Color(0xFF06281E),
    background = BentoDarkBg,
    onBackground = Color(0xFFF3F5F8),
    surface = BentoDarkSurface,
    onSurface = Color(0xFFF3F5F8),
    surfaceVariant = BentoDarkSurfaceElevated,
    onSurfaceVariant = Color(0xFFA6B0C2),
    outline = BentoGlassBorder,
    outlineVariant = BentoGlassSubtleBorder,
    error = Color(0xFFEF5350),
    onError = Color.White
)

// ── Option 3: Warm Editorial Daylight (Light Mode) ───────────────────────────
val EditorialPaperBg = Color(0xFFF7F5F2)
val EditorialCardWhite = Color(0xFFFFFFFF)
val EditorialWarmSurface = Color(0xFFEDEAE4)
val EditorialInk = Color(0xFF18181B)
val EditorialVermilion = Color(0xFFE53924)
val EditorialBorder = Color(0xFFE4E0D8)

private val LightColorScheme = lightColorScheme(
    primary = EditorialVermilion,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5E0),
    onPrimaryContainer = Color(0xFF5C0F06),
    secondary = EditorialInk,
    onSecondary = Color.White,
    secondaryContainer = EditorialWarmSurface,
    onSecondaryContainer = EditorialInk,
    tertiary = Color(0xFF10B981),
    onTertiary = Color.White,
    background = EditorialPaperBg,
    onBackground = EditorialInk,
    surface = EditorialCardWhite,
    onSurface = EditorialInk,
    surfaceVariant = EditorialWarmSurface,
    onSurfaceVariant = Color(0xFF52525B),
    outline = EditorialBorder,
    outlineVariant = Color(0xFFECE8E1),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val LocalIsRingDoDark = staticCompositionLocalOf { false }

@Composable
fun RingDoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalIsRingDoDark provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RingDoTypography,
            content = content
        )
    }
}

/**
 * Shared card styling helper:
 * - Dark mode (Bento Spatial Glass): translucent navy-glass card with subtle light-catch border.
 * - Light mode (Warm Editorial Daylight): crisp pure-white card with soft warm border.
 */
object RingDoCardStyle {
    val Shape = RoundedCornerShape(18.dp)

    @Composable
    fun colors(selected: Boolean = false) = CardDefaults.cardColors(
        containerColor = when {
            selected -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surface
        }
    )

    @Composable
    fun border(selected: Boolean = false): BorderStroke {
        val isDark = LocalIsRingDoDark.current
        return when {
            selected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            isDark -> BorderStroke(1.dp, BentoGlassBorder)
            else -> BorderStroke(1.dp, EditorialBorder)
        }
    }

    @Composable
    fun glassBrush(accentColor: Color? = null): Brush {
        val isDark = LocalIsRingDoDark.current
        return if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    (accentColor ?: BentoDarkSurfaceElevated).copy(alpha = if (accentColor != null) 0.28f else 0.92f),
                    BentoDarkSurface.copy(alpha = 0.96f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    EditorialCardWhite,
                    EditorialCardWhite
                )
            )
        }
    }
}
