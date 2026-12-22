package com.paper.thaleia.ui.core

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.ui.theme.LocalAppSkin
import com.paper.thaleia.ui.theme.LocalDarkTheme
import com.paper.thaleia.ui.theme.LocalSkin

/** Low-contrast decorative layer. It stays behind content and never carries information. */
@Composable
fun SkinBackdrop(modifier: Modifier = Modifier) {
    val skin = LocalAppSkin.current
    val definition = LocalSkin.current
    val dark = LocalDarkTheme.current
    val primary = definition.lightColors.primary.takeIf { !dark } ?: definition.darkColors.primary
    val secondary = definition.lightColors.secondary.takeIf { !dark } ?: definition.darkColors.secondary
    val tertiary = definition.lightColors.tertiary.takeIf { !dark } ?: definition.darkColors.tertiary

    Canvas(modifier = modifier.fillMaxSize()) {
        when (skin) {
            AppSkin.EDITORIAL -> {
                val ink = if (dark) Color(0xFFF0E8DC) else Color(0xFF211D18)
                val line = ink.copy(alpha = 0.045f)
                val step = 32.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
                drawCircle(
                    color = primary.copy(alpha = 0.045f),
                    radius = size.width * 0.48f,
                    center = Offset(size.width * 0.95f, size.height * 0.12f),
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawLine(
                    color = tertiary.copy(alpha = 0.12f),
                    start = Offset(24.dp.toPx(), 0f),
                    end = Offset(24.dp.toPx(), size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            AppSkin.BOTANICAL -> {
                val leaf = primary.copy(alpha = 0.07f)
                val stem = secondary.copy(alpha = 0.07f)
                val path = Path().apply {
                    moveTo(size.width * 0.88f, 0f)
                    cubicTo(
                        size.width * 0.72f,
                        size.height * 0.14f,
                        size.width * 0.86f,
                        size.height * 0.30f,
                        size.width * 0.68f,
                        size.height * 0.42f,
                    )
                }
                drawPath(path, stem, style = Stroke(width = 3.dp.toPx()))
                fun leaf(center: Offset, w: Float, h: Float, angle: Float) {
                    rotate(angle, center) {
                        drawOval(
                            color = leaf,
                            topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
                            size = Size(w, h),
                        )
                    }
                }
                leaf(Offset(size.width * 0.72f, size.height * 0.12f), size.width * 0.20f, size.width * 0.09f, -28f)
                leaf(Offset(size.width * 0.83f, size.height * 0.24f), size.width * 0.19f, size.width * 0.085f, 22f)
                leaf(Offset(size.width * 0.72f, size.height * 0.34f), size.width * 0.17f, size.width * 0.08f, -18f)
                drawCircle(
                    color = secondary.copy(alpha = 0.05f),
                    radius = size.width * 0.36f,
                    center = Offset(size.width * 0.08f, size.height * 0.82f),
                )
            }

            AppSkin.MINIMALIST -> {
                val line = if (dark) Color.White.copy(alpha = 0.035f) else Color.Black.copy(alpha = 0.035f)
                val step = 40.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(line, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
                drawRect(
                    color = tertiary.copy(alpha = 0.06f),
                    topLeft = Offset(size.width - 110.dp.toPx(), 0f),
                    size = Size(110.dp.toPx(), 8.dp.toPx()),
                )
            }

            AppSkin.CONTEMPORARY -> {
                drawRect(
                    color = primary.copy(alpha = 0.07f),
                    topLeft = Offset(size.width * 0.58f, 0f),
                    size = Size(size.width * 0.42f, size.height * 0.24f),
                )
                drawCircle(
                    color = secondary.copy(alpha = 0.08f),
                    radius = size.width * 0.28f,
                    center = Offset(size.width * 0.05f, size.height * 0.72f),
                )
                rotate(-16f, Offset(size.width * 0.82f, size.height * 0.18f)) {
                    drawRect(
                        color = tertiary.copy(alpha = 0.16f),
                        topLeft = Offset(size.width * 0.74f, size.height * 0.10f),
                        size = Size(size.width * 0.34f, 48.dp.toPx()),
                    )
                }
                val stripe = Path().apply {
                    moveTo(0f, size.height * 0.92f)
                    lineTo(size.width * 0.34f, size.height * 0.92f)
                    lineTo(size.width * 0.26f, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(stripe, primary.copy(alpha = 0.06f))
            }
        }
    }
}
