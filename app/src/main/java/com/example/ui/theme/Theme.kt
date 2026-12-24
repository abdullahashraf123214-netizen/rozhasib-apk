package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.ThemeMode

@Immutable
data class RozHisabColors(
    val gold: Color,
    val goldContainer: Color,
    val onGoldContainer: Color,
    val mint: Color,
    val mintContainer: Color,
    val onMintContainer: Color,
    val softCard: Color,
    val softCardElevated: Color,
    val subtleBorder: Color,
    val isDark: Boolean
)

val LocalRozHisabColors = staticCompositionLocalOf {
    RozHisabColors(
        gold = SoftGold,
        goldContainer = SoftGoldContainer,
        onGoldContainer = SoftGoldOnContainer,
        mint = CalmMint,
        mintContainer = CalmMintContainer,
        onMintContainer = CalmMintOnContainer,
        softCard = WarmCard,
        softCardElevated = WarmCardElevated,
        subtleBorder = WarmOutlineSubtle,
        isDark = false
    )
}

private val RozHisabLightScheme = lightColorScheme(
    primary = MaroonPrimary,
    onPrimary = WarmOnPrimary,
    primaryContainer = MaroonSoftContainer,
    onPrimaryContainer = MaroonOnContainer,
    secondary = SoftGold,
    onSecondary = SoftGoldOnContainer,
    secondaryContainer = SoftGoldContainer,
    onSecondaryContainer = SoftGoldOnContainer,
    tertiary = CalmMint,
    onTertiary = WarmOnPrimary,
    tertiaryContainer = CalmMintContainer,
    onTertiaryContainer = CalmMintOnContainer,
    background = WarmCream,
    onBackground = WarmInk,
    surface = SoftParchment,
    onSurface = WarmInk,
    surfaceVariant = WarmCard,
    onSurfaceVariant = WarmInkMuted,
    outline = WarmOutline,
    outlineVariant = WarmOutlineSubtle,
    error = ErrorLight,
    onError = WarmOnPrimary,
    errorContainer = ErrorContainerLight,
    onErrorContainer = WarmInk
)

private val RozHisabDarkScheme = darkColorScheme(
    primary = MutedRose,
    onPrimary = DarkOnPrimary,
    primaryContainer = MutedRoseContainer,
    onPrimaryContainer = MutedRoseOnContainer,
    secondary = DarkGold,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = DarkGoldOnContainer,
    tertiary = DarkMint,
    onTertiary = DarkOnPrimary,
    tertiaryContainer = DarkMintContainer,
    onTertiaryContainer = DarkMintOnContainer,
    background = DeepNavy,
    onBackground = CreamInk,
    surface = NavySurface,
    onSurface = CreamInk,
    surfaceVariant = NavyCard,
    onSurfaceVariant = CreamInkMuted,
    outline = NavyOutline,
    outlineVariant = NavyOutlineSubtle,
    error = ErrorDark,
    onError = DarkOnPrimary,
    errorContainer = ErrorContainerDark,
    onErrorContainer = CreamInk
)

private val RozHisabShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object RozHisabThemeTokens {
    val colors: RozHisabColors
        @Composable get() = LocalRozHisabColors.current
}

@Composable
fun RozHisabTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.ENGLISH,
    easyMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = if (useDark) RozHisabDarkScheme else RozHisabLightScheme
    val extendedColors = if (useDark) {
        RozHisabColors(
            gold = DarkGold,
            goldContainer = DarkGoldContainer,
            onGoldContainer = DarkGoldOnContainer,
            mint = DarkMint,
            mintContainer = DarkMintContainer,
            onMintContainer = DarkMintOnContainer,
            softCard = NavyCard,
            softCardElevated = NavyCardElevated,
            subtleBorder = NavyOutlineSubtle,
            isDark = true
        )
    } else {
        RozHisabColors(
            gold = SoftGold,
            goldContainer = SoftGoldContainer,
            onGoldContainer = SoftGoldOnContainer,
            mint = CalmMint,
            mintContainer = CalmMintContainer,
            onMintContainer = CalmMintOnContainer,
            softCard = WarmCard,
            softCardElevated = WarmCardElevated,
            subtleBorder = WarmOutlineSubtle,
            isDark = false
        )
    }

    val typography = buildRozHisabTypography(
        isHindi = language == AppLanguage.HINDI,
        easyMode = easyMode
    )

    CompositionLocalProvider(LocalRozHisabColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = RozHisabShapes,
            content = content
        )
    }
}
