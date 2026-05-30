package com.example.iris.app.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Iris Dark Color Scheme
 *
 * Maps the design-system tokens onto Material 3's semantic slots.
 * The app is always dark — no light theme variant.
 */
private val IrisDarkColorScheme = darkColorScheme(
    // ── Primary ───────────────────────────────────────
    primary = IrisColors.ActiveCyan,
    onPrimary = IrisColors.PrimaryBackground,
    primaryContainer = IrisColors.DeepSurface,
    onPrimaryContainer = IrisColors.ActiveCyan,

    // ── Secondary ─────────────────────────────────────
    secondary = IrisColors.ExcitationPink,
    onSecondary = IrisColors.PrimaryBackground,
    secondaryContainer = IrisColors.DeepSurface,
    onSecondaryContainer = IrisColors.ExcitationPink,

    // ── Tertiary ──────────────────────────────────────
    tertiary = IrisColors.SuccessGreen,
    onTertiary = IrisColors.PrimaryBackground,
    tertiaryContainer = IrisColors.DeepSurface,
    onTertiaryContainer = IrisColors.SuccessGreen,

    // ── Error ─────────────────────────────────────────
    error = IrisColors.ExcitationPink,
    onError = IrisColors.TextPrimary,
    errorContainer = IrisColors.DeepSurface,
    onErrorContainer = IrisColors.ExcitationPink,

    // ── Backgrounds & Surfaces ────────────────────────
    background = IrisColors.PrimaryBackground,
    onBackground = IrisColors.TextPrimary,
    surface = IrisColors.ElevatedSurface,
    onSurface = IrisColors.TextPrimary,
    surfaceVariant = IrisColors.DeepSurface,
    onSurfaceVariant = IrisColors.TextSecondary,
    surfaceTint = IrisColors.ActiveCyan,

    // ── Outline / Dividers ────────────────────────────
    outline = IrisColors.Divider,
    outlineVariant = IrisColors.GlassBorder,

    // ── Inverse (for snackbars, tooltips) ─────────────
    inverseSurface = IrisColors.TextPrimary,
    inverseOnSurface = IrisColors.PrimaryBackground,
    inversePrimary = IrisColors.ActiveCyan,

    // ── Scrim ─────────────────────────────────────────
    scrim = IrisColors.PrimaryBackground,
)

/**
 * Root theme composable for the Iris app.
 *
 * Applies the deep-space dark color scheme, custom typography,
 * shape system, and sets the system bar colors to match the
 * immersive aesthetic.
 *
 * @param content The composable tree to theme.
 */
@Composable
fun IrisTheme(
    content: @Composable () -> Unit,
) {
    val colorScheme = IrisDarkColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Immersive dark system bars
            window.statusBarColor = IrisColors.PrimaryBackground.toArgb()
            window.navigationBarColor = IrisColors.PrimaryBackground.toArgb()

            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = IrisTypography,
        shapes = IrisShapes,
        content = content,
    )
}
