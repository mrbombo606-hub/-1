package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.MaintenanceStatus
import com.example.data.ThemeMode

@Immutable
data class DashboardExtendedColors(
    val ok: Color,
    val okContainer: Color,
    val soon: Color,
    val soonContainer: Color,
    val overdue: Color,
    val overdueContainer: Color,
    val odometerBezel: Color,
    val odometerReel: Color,
    val isDark: Boolean
) {
    fun colorFor(status: MaintenanceStatus): Color = when (status) {
        MaintenanceStatus.OK -> ok
        MaintenanceStatus.DUE_SOON -> soon
        MaintenanceStatus.OVERDUE -> overdue
    }

    fun containerFor(status: MaintenanceStatus): Color = when (status) {
        MaintenanceStatus.OK -> okContainer
        MaintenanceStatus.DUE_SOON -> soonContainer
        MaintenanceStatus.OVERDUE -> overdueContainer
    }
}

val LocalDashboardColors = staticCompositionLocalOf {
    DashboardExtendedColors(
        ok = StatusOkLight,
        okContainer = StatusOkContainerLight,
        soon = StatusSoonLight,
        soonContainer = StatusSoonContainerLight,
        overdue = StatusOverdueLight,
        overdueContainer = StatusOverdueContainerLight,
        odometerBezel = OdometerBezelLight,
        odometerReel = OdometerReelLight,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TextPrimaryLight,
    secondary = TealPrimaryLight,
    onSecondary = Color.White,
    secondaryContainer = SurfaceVariantLight,
    onSecondaryContainer = TextPrimaryLight,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    outlineVariant = Color(0xFFDCE5E8),
    error = StatusOverdueLight,
    onError = Color.White,
    errorContainer = StatusOverdueContainerLight,
    onErrorContainer = StatusOverdueLight
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = Color(0xFF062025),
    primaryContainer = TealContainerDark,
    onPrimaryContainer = Color(0xFFB3E8EE),
    secondary = TealPrimaryLight,
    onSecondary = Color.White,
    secondaryContainer = SurfaceVariantDark,
    onSecondaryContainer = TextPrimaryDark,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF1E363E),
    error = StatusOverdueDark,
    onError = Color(0xFF2D0B0C),
    errorContainer = StatusOverdueContainerDark,
    onErrorContainer = StatusOverdueDark
)

private val DashboardShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ArabeytiTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        DashboardExtendedColors(
            ok = StatusOkDark,
            okContainer = StatusOkContainerDark,
            soon = StatusSoonDark,
            soonContainer = StatusSoonContainerDark,
            overdue = StatusOverdueDark,
            overdueContainer = StatusOverdueContainerDark,
            odometerBezel = OdometerBezelDark,
            odometerReel = OdometerReelDark,
            isDark = true
        )
    } else {
        DashboardExtendedColors(
            ok = StatusOkLight,
            okContainer = StatusOkContainerLight,
            soon = StatusSoonLight,
            soonContainer = StatusSoonContainerLight,
            overdue = StatusOverdueLight,
            overdueContainer = StatusOverdueContainerLight,
            odometerBezel = OdometerBezelLight,
            odometerReel = OdometerReelLight,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalDashboardColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = DashboardShapes,
            content = content
        )
    }
}
