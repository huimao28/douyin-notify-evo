/*
 * SPDX-FileCopyrightText: 2026 huimao28 and Douyin Notify Evolution contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */
package com.huimaotech.douyinnotifyevo

import android.os.Build
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigationevent.NavigationEvent

object GoogleSettingsTransitions {
    private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    private val StandardDecelerate = CubicBezierEasing(0.0f, 0.0f, 0.0f, 1.0f)
    private val StandardAccelerate = CubicBezierEasing(0.3f, 0.0f, 1.0f, 1.0f)
    private const val FORWARD_MS = 320
    private const val BACK_MS = 280
    const val PREDICTIVE_BACK_MS = 300

    fun forward(): ContentTransform = ContentTransform(
        targetContentEnter = slideInHorizontally(
            animationSpec = tween(durationMillis = FORWARD_MS, easing = EmphasizedDecelerate),
            initialOffsetX = { fullWidth -> fullWidth },
        ),
        initialContentExit = slideOutHorizontally(
            animationSpec = tween(durationMillis = FORWARD_MS, easing = EmphasizedDecelerate),
            targetOffsetX = { fullWidth -> -(fullWidth * 0.25f).toInt() },
        ),
        targetContentZIndex = 1f,
    )

    fun backward(): ContentTransform = ContentTransform(
        targetContentEnter = slideInHorizontally(
            animationSpec = tween(durationMillis = BACK_MS, easing = EmphasizedDecelerate),
            initialOffsetX = { fullWidth -> -(fullWidth * 0.25f).toInt() },
        ),
        initialContentExit = slideOutHorizontally(
            animationSpec = tween(durationMillis = BACK_MS, easing = EmphasizedDecelerate),
            targetOffsetX = { fullWidth -> fullWidth },
        ),
        targetContentZIndex = -1f,
    )

    fun predictiveBack(swipeEdge: Int): ContentTransform {
        val isRightEdge = swipeEdge == NavigationEvent.EDGE_RIGHT
        return ContentTransform(
            targetContentEnter = slideInHorizontally(
                animationSpec = tween(durationMillis = PREDICTIVE_BACK_MS, easing = LinearOutSlowInEasing),
                initialOffsetX = { fullWidth ->
                    val parallax = (fullWidth * 0.12f).toInt()
                    if (isRightEdge) parallax else -parallax
                },
            ),
            initialContentExit = scaleOut(
                targetScale = 0.86f,
                transformOrigin = TransformOrigin(
                    pivotFractionX = if (isRightEdge) 0.15f else 0.85f,
                    pivotFractionY = 0.5f,
                ),
                animationSpec = tween(durationMillis = PREDICTIVE_BACK_MS, easing = StandardDecelerate),
            ) + slideOutHorizontally(
                animationSpec = tween(
                    durationMillis = 170,
                    delayMillis = 130,
                    easing = StandardAccelerate,
                ),
                targetOffsetX = { fullWidth -> if (isRightEdge) -fullWidth else fullWidth },
            ),
            targetContentZIndex = -1f,
        )
    }

    fun tabSwitch(): ContentTransform = ContentTransform(
        targetContentEnter = EnterTransition.None,
        initialContentExit = ExitTransition.None,
    )
}

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private val ExpressiveTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.15).sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.Medium),
    )
}

/** Fallback Material 3 Expressive Douyin Cyan & Rose-Red palette. */
private val DneLightColors = lightColorScheme(
    primary = Color(0xFF006874),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF97F0FF),
    onPrimaryContainer = Color(0xFF001F24),
    secondary = Color(0xFFB9173D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9DE),
    onSecondaryContainer = Color(0xFF3F0010),
    tertiary = Color(0xFF5D5B7D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE3DFFF),
    onTertiaryContainer = Color(0xFF191836),
    background = Color(0xFFFFF8F8),
    surface = Color(0xFFFFF8F8),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF0F2),
    surfaceContainer = Color(0xFFFBEAEC),
    surfaceContainerHigh = Color(0xFFF5E4E7),
    surfaceContainerHighest = Color(0xFFEFDEE1),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DneDarkColors = darkColorScheme(
    primary = Color(0xFF4FD8EB),
    onPrimary = Color(0xFF00363D),
    primaryContainer = Color(0xFF004F58),
    onPrimaryContainer = Color(0xFF97F0FF),
    secondary = Color(0xFFFFB2BC),
    onSecondary = Color(0xFF67001F),
    secondaryContainer = Color(0xFF91002E),
    onSecondaryContainer = Color(0xFFFFD9DE),
    tertiary = Color(0xFFC6C2EA),
    onTertiary = Color(0xFF2E2D4D),
    tertiaryContainer = Color(0xFF454364),
    onTertiaryContainer = Color(0xFFE3DFFF),
    background = Color(0xFF141118),
    surface = Color(0xFF141118),
    surfaceContainerLowest = Color(0xFF0E0C12),
    surfaceContainerLow = Color(0xFF1C1821),
    surfaceContainer = Color(0xFF211C26),
    surfaceContainerHigh = Color(0xFF2B2630),
    surfaceContainerHighest = Color(0xFF36313B),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

/**
 * Opaque per-scene gradient. Page Scaffolds are transparent (background = Transparent)
 * so the gradient shows through; each NavDisplay scene must paint this itself,
 * otherwise predictive-back scaling reveals the underlying scene through the
 * whole top page instead of only around its edges.
 */
val LocalAppGradient = staticCompositionLocalOf<Brush> {
    Brush.verticalGradient(listOf(Color.Black, Color.Black))
}

@Composable
fun DouyinNotifyEvoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    var prefDynamic by remember(context) { mutableStateOf(Prefs.isDynamicColorEnabled(context)) }
    DisposableEffect(context) {
        val store = Prefs.store(context)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "dynamic_color_enabled") prefDynamic = Prefs.isDynamicColorEnabled(context)
        }
        store.registerOnSharedPreferenceChangeListener(listener)
        onDispose { store.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val useDynamic = dynamicColor ?: prefDynamic
    val baseScheme = remember(context, darkTheme, useDynamic) {
        when {
            useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> DneDarkColors
            else -> DneLightColors
        }
    }
    // Gradient canvas (brand palette when Monet is off, dynamic palette when on);
    // transparent background lets page Scaffolds show the gradient through.
    val gradient = remember(baseScheme) {
        Brush.verticalGradient(
            listOf(
                lerp(baseScheme.background, baseScheme.primary, 0.22f),
                lerp(baseScheme.background, baseScheme.primary, 0.10f),
                baseScheme.background,
                lerp(baseScheme.background, Color.Black, if (darkTheme) 0.25f else 0.03f),
            )
        )
    }
    MaterialTheme(
        colorScheme = baseScheme.copy(background = Color.Transparent),
        shapes = ExpressiveShapes,
        typography = ExpressiveTypography,
    ) {
        CompositionLocalProvider(LocalAppGradient provides gradient) {
            Box(Modifier.fillMaxSize().background(gradient)) { content() }
        }
    }
}
