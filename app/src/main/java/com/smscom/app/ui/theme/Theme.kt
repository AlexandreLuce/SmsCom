package com.smscom.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Palette proposée pour les boutons. */
val ButtonColors = listOf(
    Color(0xFF5B4BE8), // indigo
    Color(0xFF0EA5E9), // bleu ciel
    Color(0xFF10B981), // émeraude
    Color(0xFFF59E0B), // ambre
    Color(0xFFEF4444), // rouge
    Color(0xFFEC4899), // rose
    Color(0xFF8B5CF6), // violet
    Color(0xFF64748B), // ardoise
)

fun buttonColor(index: Int): Color = ButtonColors[index.mod(ButtonColors.size)]

private val Light = lightColorScheme(
    primary = Color(0xFF5B4BE8),
    secondary = Color(0xFF0EA5E9),
    background = Color(0xFFF7F7FB),
    surface = Color(0xFFF7F7FB),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFB4AAFF),
    secondary = Color(0xFF7DD3FC),
)

@Composable
fun SmsComTheme(
    dark: Boolean = isSystemInDarkTheme(),
    /** Couleurs du fond d'écran (Android 12+) ; désactivable pour les captures d'écran. */
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val ctx = LocalContext.current
    val scheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
