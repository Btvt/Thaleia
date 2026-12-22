package com.paper.thaleia.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.paper.thaleia.data.AppSkin

val LocalAppSkin = staticCompositionLocalOf { AppSkin.EDITORIAL }
val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun ThaleiaTheme(
    skin: AppSkin = AppSkin.EDITORIAL,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val definition = skinDefinition(skin)
    val colorScheme = if (darkTheme) definition.darkColors else definition.lightColors
    val backgroundColors = if (darkTheme) definition.darkBackground else definition.lightBackground

    CompositionLocalProvider(
        LocalSkin provides definition,
        LocalAppSkin provides skin,
        LocalDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = definition.typography,
            shapes = definition.shapes,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(backgroundColors)),
            ) {
                content()
            }
        }
    }
}
