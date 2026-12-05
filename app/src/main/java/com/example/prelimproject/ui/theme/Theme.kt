package com.example.prelimproject.ui.theme

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** Appearance choice, like Settings > Display & Brightness on iOS. */
enum class ThemeMode(val label: String) {
    SYSTEM("Automatic"),
    LIGHT("Light"),
    DARK("Dark")
}

/** Persists the appearance choice across launches. */
class ThemeSettings(private val prefs: SharedPreferences) {
    var mode: ThemeMode by mutableStateOf(
        runCatching { ThemeMode.valueOf(prefs.getString(KEY, null) ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)
    )
        private set

    /** Index into [AccentOptions]. */
    var accentIndex: Int by mutableIntStateOf(prefs.getInt(ACCENT_KEY, 0))
        private set

    /** Multiplier on top of the system font size, like Settings > Display > Text Size. */
    var textScale: Float by mutableFloatStateOf(prefs.getFloat(TEXT_KEY, 1f))
        private set

    var reminderEnabled: Boolean by mutableStateOf(prefs.getBoolean(REMINDER_KEY, false))
        private set

    var reminderHour: Int by mutableIntStateOf(prefs.getInt(REMINDER_HOUR_KEY, 19))
        private set

    fun update(newMode: ThemeMode) {
        mode = newMode
        prefs.edit().putString(KEY, newMode.name).apply()
    }

    fun updateAccent(index: Int) {
        accentIndex = index
        prefs.edit().putInt(ACCENT_KEY, index).apply()
    }

    fun updateTextScale(scale: Float) {
        textScale = scale
        prefs.edit().putFloat(TEXT_KEY, scale).apply()
    }

    fun updateReminder(enabled: Boolean, hour: Int = reminderHour) {
        reminderEnabled = enabled
        reminderHour = hour
        prefs.edit().putBoolean(REMINDER_KEY, enabled).putInt(REMINDER_HOUR_KEY, hour).apply()
    }

    companion object {
        const val PREFS = "flashiq_settings"
        private const val KEY = "theme_mode"
        private const val ACCENT_KEY = "accent"
        private const val TEXT_KEY = "text_scale"
        const val REMINDER_KEY = "reminder_enabled"
        const val REMINDER_HOUR_KEY = "reminder_hour"
    }
}

/** Tint choices shown in Settings, as (name, light, dark). */
val AccentOptions = listOf(
    Triple("Blue", Color(0xFF007AFF), Color(0xFF0A84FF)),
    Triple("Indigo", Color(0xFF5856D6), Color(0xFF5E5CE6)),
    Triple("Purple", Color(0xFFAF52DE), Color(0xFFBF5AF2)),
    Triple("Pink", Color(0xFFFF2D55), Color(0xFFFF375F)),
    Triple("Orange", Color(0xFFFF9500), Color(0xFFFF9F0A)),
    Triple("Green", Color(0xFF34C759), Color(0xFF30D158)),
    Triple("Teal", Color(0xFF30B0C7), Color(0xFF40C8E0))
)

val LocalIosColors = staticCompositionLocalOf { LightIosColors }
val LocalThemeSettings = staticCompositionLocalOf<ThemeSettings> {
    error("ThemeSettings is provided by FlashIQTheme")
}

/** Shortcut for the active iOS palette: `Ios.colors.accent`. */
object Ios {
    val colors: IosColors
        @Composable get() = LocalIosColors.current
}

private val IosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun IosColors.toMaterial() = if (isDark) {
    darkColorScheme(
        primary = accent, onPrimary = onAccent,
        primaryContainer = cell, onPrimaryContainer = label,
        secondary = gray, onSecondary = label,
        background = groupedBackground, onBackground = label,
        surface = cell, onSurface = label,
        surfaceVariant = cell, onSurfaceVariant = secondaryLabel,
        surfaceContainer = alertBackground, surfaceContainerLow = cell,
        surfaceContainerHigh = alertBackground, surfaceContainerHighest = alertBackground,
        outline = separator, outlineVariant = separator,
        error = red, onError = label
    )
} else {
    lightColorScheme(
        primary = accent, onPrimary = onAccent,
        primaryContainer = cell, onPrimaryContainer = label,
        secondary = gray, onSecondary = cell,
        background = groupedBackground, onBackground = label,
        surface = cell, onSurface = label,
        surfaceVariant = cell, onSurfaceVariant = secondaryLabel,
        surfaceContainer = cell, surfaceContainerLow = cell,
        surfaceContainerHigh = cell, surfaceContainerHighest = cell,
        outline = separator, outlineVariant = separator,
        error = red, onError = cell
    )
}

@Composable
fun FlashIQTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val settings = remember {
        ThemeSettings(context.getSharedPreferences(ThemeSettings.PREFS, Context.MODE_PRIVATE))
    }
    val dark = when (settings.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val accent = AccentOptions.getOrElse(settings.accentIndex) { AccentOptions[0] }
    val colors = (if (dark) DarkIosColors else LightIosColors)
        .copy(accent = if (dark) accent.third else accent.second)
    val baseDensity = LocalDensity.current
    val density = Density(baseDensity.density, baseDensity.fontScale * settings.textScale)

    // Status/navigation bar icons follow the app's appearance, not only the system's.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    MaterialTheme(
        colorScheme = colors.toMaterial(),
        typography = MaterialTypography,
        shapes = IosShapes
    ) {
        CompositionLocalProvider(
            LocalIosColors provides colors,
            LocalDensity provides density,
            LocalThemeSettings provides settings,
            LocalContentColor provides colors.label,
            LocalTextSelectionColors provides TextSelectionColors(
                handleColor = colors.accent,
                backgroundColor = colors.accent.copy(alpha = 0.35f)
            ),
            content = content
        )
    }
}
