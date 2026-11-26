package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.AppThemeMode

@Immutable
data class MisExtendedColors(
    val positive: Color,
    val warning: Color,
    val negative: Color,
    val accentGold: Color,
    val chartPrimary: Color,
    val chartSecondary: Color,
    val cardBorder: Color,
    val surfaceElevated: Color,
    val isDark: Boolean
)

val LocalMisColors = staticCompositionLocalOf {
    MisExtendedColors(
        positive = FinanceGreenDark,
        warning = FinanceAmberDark,
        negative = FinanceRedDark,
        accentGold = GoldAccent,
        chartPrimary = GoldAccent,
        chartSecondary = Color(0xFF4F8EF7),
        cardBorder = NavyBorder,
        surfaceElevated = NavySurfaceElevated,
        isDark = true
    )
}

@Composable
fun RealEstate360Theme(
    themeMode: AppThemeMode = AppThemeMode.EXECUTIVE_NAVY_GOLD,
    content: @Composable () -> Unit
) {
    val (colorScheme, extendedColors) = when (themeMode) {
        AppThemeMode.EXECUTIVE_NAVY_GOLD -> darkColorScheme(
            primary = GoldAccent,
            onPrimary = NavyBg,
            primaryContainer = NavySurfaceElevated,
            onPrimaryContainer = GoldAccent,
            secondary = Color(0xFF5B9BD5),
            onSecondary = NavyBg,
            secondaryContainer = Color(0xFF1D3557),
            onSecondaryContainer = IvoryText,
            tertiary = FinanceGreenDark,
            onTertiary = NavyBg,
            background = NavyBg,
            onBackground = IvoryText,
            surface = NavySurface,
            onSurface = IvoryText,
            surfaceVariant = NavySurfaceElevated,
            onSurfaceVariant = NavyMutedText,
            outline = NavyBorder,
            error = FinanceRedDark,
            onError = Color.White
        ) to MisExtendedColors(
            positive = FinanceGreenDark,
            warning = FinanceAmberDark,
            negative = FinanceRedDark,
            accentGold = GoldAccent,
            chartPrimary = GoldAccent,
            chartSecondary = Color(0xFF60A5FA),
            cardBorder = NavyBorder,
            surfaceElevated = NavySurfaceElevated,
            isDark = true
        )

        AppThemeMode.CORPORATE_WHITE_BLUE -> lightColorScheme(
            primary = CorpBlue,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDBEAFE),
            onPrimaryContainer = CorpBlue,
            secondary = CorpTeal,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFCCFBF1),
            onSecondaryContainer = CorpTeal,
            tertiary = FinanceAmberLight,
            onTertiary = Color.White,
            background = CorpBg,
            onBackground = CorpInk,
            surface = CorpSurface,
            onSurface = CorpInk,
            surfaceVariant = CorpSurfaceElevated,
            onSurfaceVariant = CorpMutedText,
            outline = CorpBorder,
            error = FinanceRedLight,
            onError = Color.White
        ) to MisExtendedColors(
            positive = FinanceGreenLight,
            warning = FinanceAmberLight,
            negative = FinanceRedLight,
            accentGold = Color(0xFFB45309),
            chartPrimary = CorpBlue,
            chartSecondary = CorpTeal,
            cardBorder = CorpBorder,
            surfaceElevated = CorpSurfaceElevated,
            isDark = false
        )

        AppThemeMode.MIDNIGHT_DARK -> darkColorScheme(
            primary = MidnightCyan,
            onPrimary = MidnightBg,
            primaryContainer = MidnightSurfaceElevated,
            onPrimaryContainer = MidnightCyan,
            secondary = MidnightIndigo,
            onSecondary = MidnightBg,
            secondaryContainer = Color(0xFF1E1B4B),
            onSecondaryContainer = MidnightText,
            tertiary = FinanceGreenDark,
            background = MidnightBg,
            onBackground = MidnightText,
            surface = MidnightSurface,
            onSurface = MidnightText,
            surfaceVariant = MidnightSurfaceElevated,
            onSurfaceVariant = MidnightMuted,
            outline = MidnightBorder,
            error = FinanceRedDark,
            onError = Color.White
        ) to MisExtendedColors(
            positive = FinanceGreenDark,
            warning = FinanceAmberDark,
            negative = FinanceRedDark,
            accentGold = MidnightCyan,
            chartPrimary = MidnightCyan,
            chartSecondary = MidnightIndigo,
            cardBorder = MidnightBorder,
            surfaceElevated = MidnightSurfaceElevated,
            isDark = true
        )

        AppThemeMode.EMERALD_FINANCE -> darkColorScheme(
            primary = EmeraldMint,
            onPrimary = EmeraldBg,
            primaryContainer = EmeraldSurfaceElevated,
            onPrimaryContainer = EmeraldMint,
            secondary = EmeraldGold,
            onSecondary = EmeraldBg,
            secondaryContainer = Color(0xFF283618),
            onSecondaryContainer = EmeraldText,
            background = EmeraldBg,
            onBackground = EmeraldText,
            surface = EmeraldSurface,
            onSurface = EmeraldText,
            surfaceVariant = EmeraldSurfaceElevated,
            onSurfaceVariant = EmeraldMuted,
            outline = EmeraldBorder,
            error = FinanceRedDark,
            onError = Color.White
        ) to MisExtendedColors(
            positive = EmeraldMint,
            warning = EmeraldGold,
            negative = FinanceRedDark,
            accentGold = EmeraldGold,
            chartPrimary = EmeraldMint,
            chartSecondary = EmeraldGold,
            cardBorder = EmeraldBorder,
            surfaceElevated = EmeraldSurfaceElevated,
            isDark = true
        )

        AppThemeMode.GRAPHITE_COPPER -> darkColorScheme(
            primary = CopperAccent,
            onPrimary = GraphiteBg,
            primaryContainer = GraphiteSurfaceElevated,
            onPrimaryContainer = CopperAccent,
            secondary = CopperBronze,
            onSecondary = GraphiteBg,
            secondaryContainer = Color(0xFF3A2E25),
            onSecondaryContainer = GraphiteText,
            background = GraphiteBg,
            onBackground = GraphiteText,
            surface = GraphiteSurface,
            onSurface = GraphiteText,
            surfaceVariant = GraphiteSurfaceElevated,
            onSurfaceVariant = GraphiteMuted,
            outline = GraphiteBorder,
            error = FinanceRedDark,
            onError = Color.White
        ) to MisExtendedColors(
            positive = FinanceGreenDark,
            warning = FinanceAmberDark,
            negative = FinanceRedDark,
            accentGold = CopperAccent,
            chartPrimary = CopperAccent,
            chartSecondary = CopperBronze,
            cardBorder = GraphiteBorder,
            surfaceElevated = GraphiteSurfaceElevated,
            isDark = true
        )
    }

    CompositionLocalProvider(LocalMisColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RealEstateTypography,
            content = content
        )
    }
}
