package com.huarongdao.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.huarongdao.app.model.DifficultyTier
import com.huarongdao.app.model.ThemeMode

@Immutable
data class HuarongPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val cardSurface: Color,
    val cardSurfaceAlt: Color,
    val cardBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val accentCrimson: Color,
    val accentGold: Color,
    val boardFrameTop: Color,
    val boardFrameBottom: Color,
    val boardFrameTrim: Color,
    val boardWell: Color,
    val boardGroove: Color,
    val caoCaoTop: Color,
    val caoCaoBottom: Color,
    val caoCaoBorder: Color,
    val caoCaoText: Color,
    val horizontalTop: Color,
    val horizontalBottom: Color,
    val horizontalBorder: Color,
    val horizontalText: Color,
    val verticalTop: Color,
    val verticalBottom: Color,
    val verticalBorder: Color,
    val verticalText: Color,
    val soldierTop: Color,
    val soldierBottom: Color,
    val soldierBorder: Color,
    val soldierText: Color
) {
    fun tierColors(tier: DifficultyTier): Pair<Color, Color> = when (tier) {
        DifficultyTier.BEGINNER -> if (isDark) {
            Color(0xFF1F4536) to Color(0xFF9EE0C0)
        } else {
            Color(0xFFE0F0E7) to Color(0xFF1D5C43)
        }
        DifficultyTier.INTERMEDIATE -> if (isDark) {
            Color(0xFF213B57) to Color(0xFFA3C7ED)
        } else {
            Color(0xFFE1ECF7) to Color(0xFF234B75)
        }
        DifficultyTier.ADVANCED -> if (isDark) {
            Color(0xFF4D3417) to Color(0xFFF3C878)
        } else {
            Color(0xFFF7EBD5) to Color(0xFF8C5312)
        }
        DifficultyTier.MASTER -> if (isDark) {
            Color(0xFF541E1C) to Color(0xFFF5ACA8)
        } else {
            Color(0xFFF9E2E1) to Color(0xFF9E211C)
        }
    }
}

val ParchmentPalette = HuarongPalette(
    isDark = false,
    bgTop = Color(0xFFF7F0E3),
    bgBottom = Color(0xFFEBDCC4),
    cardSurface = Color(0xFFFFFBF3),
    cardSurfaceAlt = Color(0xFFF3E6D0),
    cardBorder = Color(0xFFD8C3A5),
    inkPrimary = Color(0xFF2B1D14),
    inkSecondary = Color(0xFF6E5643),
    accentCrimson = Color(0xFFB82D28),
    accentGold = Color(0xFFC9933B),
    boardFrameTop = Color(0xFF5B3622),
    boardFrameBottom = Color(0xFF3E2315),
    boardFrameTrim = Color(0xFF8C5A3C),
    boardWell = Color(0xFF2A170E),
    boardGroove = Color(0xFF3B2216),
    caoCaoTop = Color(0xFFBC2E28),
    caoCaoBottom = Color(0xFF8B1B17),
    caoCaoBorder = Color(0xFFEBC670),
    caoCaoText = Color(0xFFFFF6E0),
    horizontalTop = Color(0xFF276E56),
    horizontalBottom = Color(0xFF194D3C),
    horizontalBorder = Color(0xFF9FD1B8),
    horizontalText = Color(0xFFF5FBF8),
    verticalTop = Color(0xFF315175),
    verticalBottom = Color(0xFF1F3652),
    verticalBorder = Color(0xFF98B7D6),
    verticalText = Color(0xFFF2F7FC),
    soldierTop = Color(0xFFDDA958),
    soldierBottom = Color(0xFFB88234),
    soldierBorder = Color(0xFFF5D69B),
    soldierText = Color(0xFF382010)
)

val RosewoodPalette = HuarongPalette(
    isDark = true,
    bgTop = Color(0xFF1A120E),
    bgBottom = Color(0xFF120C09),
    cardSurface = Color(0xFF261A14),
    cardSurfaceAlt = Color(0xFF332219),
    cardBorder = Color(0xFF473124),
    inkPrimary = Color(0xFFF4E8D6),
    inkSecondary = Color(0xFFB59D84),
    accentCrimson = Color(0xFFD1433E),
    accentGold = Color(0xFFE5B85B),
    boardFrameTop = Color(0xFF4B2C1B),
    boardFrameBottom = Color(0xFF2F1A0F),
    boardFrameTrim = Color(0xFF7A4E34),
    boardWell = Color(0xFF170C07),
    boardGroove = Color(0xFF28170F),
    caoCaoTop = Color(0xFFBC2E28),
    caoCaoBottom = Color(0xFF8B1B17),
    caoCaoBorder = Color(0xFFEBC670),
    caoCaoText = Color(0xFFFFF6E0),
    horizontalTop = Color(0xFF276E56),
    horizontalBottom = Color(0xFF194D3C),
    horizontalBorder = Color(0xFF9FD1B8),
    horizontalText = Color(0xFFF5FBF8),
    verticalTop = Color(0xFF315175),
    verticalBottom = Color(0xFF1F3652),
    verticalBorder = Color(0xFF98B7D6),
    verticalText = Color(0xFFF2F7FC),
    soldierTop = Color(0xFFDDA958),
    soldierBottom = Color(0xFFB88234),
    soldierBorder = Color(0xFFF5D69B),
    soldierText = Color(0xFF382010)
)

val LocalHuarongPalette = staticCompositionLocalOf { ParchmentPalette }

@Composable
fun HuarongDaoTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.PARCHMENT -> false
        ThemeMode.ROSEWOOD -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDark) RosewoodPalette else ParchmentPalette
    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.accentGold,
            secondary = palette.accentCrimson,
            background = palette.bgTop,
            surface = palette.cardSurface,
            onPrimary = Color(0xFF1E130D),
            onBackground = palette.inkPrimary,
            onSurface = palette.inkPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.accentCrimson,
            secondary = palette.accentGold,
            background = palette.bgTop,
            surface = palette.cardSurface,
            onPrimary = Color.White,
            onBackground = palette.inkPrimary,
            onSurface = palette.inkPrimary
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalHuarongPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
