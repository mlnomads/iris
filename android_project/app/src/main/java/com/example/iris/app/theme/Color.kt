package com.example.iris.app.theme

import androidx.compose.ui.graphics.Color

/**
 * Iris Design System — Color Tokens
 *
 * Deep-space glassmorphism palette inspired by nebulae and starlight.
 * All surfaces are dark with layered transparency for depth.
 */
object IrisColors {

    // ── Core Backgrounds ──────────────────────────────────────────
    /** Primary canvas — the void of deep space */
    val PrimaryBackground = Color(0xFF070A13)

    /** Elevated cards, sheets, dialogs */
    val ElevatedSurface = Color(0xFF111827)

    /** Deeper surface for insets and wells */
    val DeepSurface = Color(0xFF0F172A)

    /** Glassmorphic overlay — 45 % opacity with blur applied separately */
    val GlassSurface = Color(0x730F172A) // rgba(15,23,42,0.45)

    /** Slightly more opaque glass for interactive elements */
    val GlassSurfaceStrong = Color(0xA60F172A) // ~65 % opacity

    // ── Accent Colors ─────────────────────────────────────────────
    /** Primary action — Active Cyan */
    val ActiveCyan = Color(0xFF0EA5E9)

    /** Secondary accent — Excitation Pink */
    val ExcitationPink = Color(0xFFF43F5E)

    /** Success state */
    val SuccessGreen = Color(0xFF10B981)

    /** Warning state */
    val WarningAmber = Color(0xFFF59E0B)

    // ── Text Hierarchy ────────────────────────────────────────────
    /** High-emphasis text */
    val TextPrimary = Color(0xFFF8FAFC)

    /** Medium-emphasis text */
    val TextSecondary = Color(0xFF94A3B8)

    /** Low-emphasis / disabled text */
    val TextDisabled = Color(0xFF475569)

    // ── Borders & Dividers ────────────────────────────────────────
    val GlassBorder = Color(0x1AFFFFFF) // 10 % white
    val GlassBorderHover = Color(0x33FFFFFF) // 20 % white
    val Divider = Color(0xFF1E293B)

    // ── Shimmer ───────────────────────────────────────────────────
    val ShimmerBase = Color(0xFF111827)
    val ShimmerHighlight = Color(0xFF1E293B)

    // ── Badge tiers (match confidence) ────────────────────────────
    val BadgeHigh = ActiveCyan
    val BadgeMedium = WarningAmber
    val BadgeLow = TextDisabled

    // ── Gradients (use as list in Brush.linearGradient) ───────────
    val CyanGradient = listOf(Color(0xFF0EA5E9), Color(0xFF6366F1))
    val PinkGradient = listOf(Color(0xFFF43F5E), Color(0xFFEC4899))
    val SurfaceGradient = listOf(Color(0xFF111827), Color(0xFF0F172A))
}
