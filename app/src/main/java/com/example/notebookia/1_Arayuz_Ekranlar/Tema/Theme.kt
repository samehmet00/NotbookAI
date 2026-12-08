package com.example.notebookia._1_Arayuz_Ekranlar.Tema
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
    primary = InkBlue40,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = InkBlue90,
    onPrimaryContainer = InkBlue10,
    secondary = Slate40,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    secondaryContainer = Slate90,
    onSecondaryContainer = Slate10,
    tertiary = Amber40,
    tertiaryContainer = Amber90,
    onTertiaryContainer = Amber40,
    background = NeutralSurface,
    surface = androidx.compose.ui.graphics.Color.White,
    surfaceVariant = NeutralSurface,
    onSurface = InkBlue10,
    onSurfaceVariant = Slate40,
    outline = NeutralBorder,
    outlineVariant = NeutralBorder,
)
private val DarkColorScheme = darkColorScheme(
    primary = InkBlue80,
    onPrimary = InkBlue20,
    primaryContainer = InkBlue20,
    onPrimaryContainer = InkBlue90,
    secondary = SlateDark,
    tertiaryContainer = Amber40,
    onTertiaryContainer = Amber90,
)
@Composable
fun NotebookIATheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,          // disabled – we control the palette
    content: @Composable () -> Unit,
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
        typography = Typography,
        content = content,
    )
}
