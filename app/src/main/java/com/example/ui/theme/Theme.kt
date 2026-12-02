package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracottaPrimary,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = UmberSecondary,
    onSecondary = OnUmberSecondary,
    secondaryContainer = UmberContainer,
    onSecondaryContainer = OnUmberContainer,
    tertiary = JadeTertiary,
    onTertiary = OnJadeTertiary,
    tertiaryContainer = JadeContainer,
    onTertiaryContainer = OnJadeContainer,
    background = ParchmentBackground,
    onBackground = InkOnBackground,
    surface = ParchmentSurface,
    onSurface = InkOnBackground,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = UmberSecondary,
    surfaceContainerLow = ParchmentSurfaceElevated,
    surfaceContainer = ParchmentSurfaceVariant,
    outline = UmberOutline,
    outlineVariant = UmberOutlineVariant,
    error = CrimsonError,
    errorContainer = CrimsonErrorContainer,
    onErrorContainer = OnCrimsonErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = SaffronPrimaryDark,
    onPrimary = OnSaffronPrimaryDark,
    primaryContainer = SaffronContainerDark,
    onPrimaryContainer = OnSaffronContainerDark,
    secondary = UmberSecondaryDark,
    onSecondary = OnUmberSecondaryDark,
    secondaryContainer = UmberContainerDark,
    onSecondaryContainer = OnUmberContainerDark,
    tertiary = JadeTertiaryDark,
    onTertiary = OnJadeTertiaryDark,
    tertiaryContainer = JadeContainerDark,
    onTertiaryContainer = OnJadeContainerDark,
    background = LampblackBackground,
    onBackground = ParchmentOnDark,
    surface = LampblackSurface,
    onSurface = ParchmentOnDark,
    surfaceVariant = LampblackSurfaceVariant,
    onSurfaceVariant = UmberSecondaryDark,
    surfaceContainerLow = LampblackSurfaceVariant,
    surfaceContainer = LampblackSurfaceVariant,
    outline = LampblackOutline,
    outlineVariant = LampblackOutlineVariant
)

@Composable
fun RamayanaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RamayanaTypography,
        content = content
    )
}
