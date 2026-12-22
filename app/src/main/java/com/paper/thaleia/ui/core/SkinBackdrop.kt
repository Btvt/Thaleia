package com.paper.thaleia.ui.core

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
    val art = definition.art

    Canvas(modifier = modifier.fillMaxSize()) {
        when (skin) {
            AppSkin.EDITORIAL -> {
                val ink = if (dark) Color(0xFFF0E8DC) else Color(0xFF211C17)
                val line = ink.copy(alpha = 0.04f)
                val step = 36.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
                val margin = 20.dp.toPx()
                drawLine(
                    color = art.accents[1].copy(alpha = 0.16f),
                    start = Offset(margin, 0f),
                    end = Offset(margin, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
                drawLine(
                    color = ink.copy(alpha = 0.10f),
                    start = Offset(margin + 4.dp.toPx(), 0f),
                    end = Offset(margin + 4.dp.toPx(), size.height),
                    strokeWidth = 1.dp.toPx(),
                )
                drawCircle(
                    color = primary.copy(alpha = 0.05f),
                    radius = size.width * 0.46f,
                    center = Offset(size.width * 0.96f, size.height * 0.10f),
                    style = Stroke(width = 1.5.dp.toPx()),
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
                drawCircle(
                    color = tertiary.copy(alpha = 0.05f),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.95f, size.height * 0.08f),
                )
                drawCircle(
                    color = primary.copy(alpha = 0.03f),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.02f, size.height * 0.86f),
                )
                drawCircle(
                    color = secondary.copy(alpha = 0.03f),
                    radius = size.width * 0.28f,
                    center = Offset(size.width * 0.22f, size.height * 0.16f),
                )
            }

            AppSkin.ROSEWATER -> {
                val blush = art.accents[0]
                val peach = art.accents[1]
                val sage = art.accents[2]
                drawCircle(
                    color = secondary.copy(alpha = 0.10f),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 1.02f, size.height * 0.02f),
                )
                drawCircle(
                    color = peach.copy(alpha = 0.12f),
                    radius = size.width * 0.38f,
                    center = Offset(size.width * 0.04f, size.height * 0.74f),
                )
                drawCircle(
                    color = blush.copy(alpha = 0.12f),
                    radius = size.width * 0.26f,
                    center = Offset(size.width * 0.12f, size.height * 0.20f),
                )
                drawCircle(
                    color = sage.copy(alpha = 0.10f),
                    radius = size.width * 0.20f,
                    center = Offset(size.width * 0.90f, size.height * 0.90f),
                )
            }

            AppSkin.AETHER -> {
                val sky = art.accents[1]
                val periwinkle = art.accents[2]
                val cloud = if (dark) Color(0xFFB8D9F0).copy(alpha = 0.05f) else Color.White.copy(alpha = 0.55f)
                drawCircle(
                    color = sky.copy(alpha = 0.14f),
                    radius = size.width * 0.64f,
                    center = Offset(size.width * 0.86f, size.height * 0.04f),
                )
                drawCircle(
                    color = periwinkle.copy(alpha = 0.10f),
                    radius = size.width * 0.42f,
                    center = Offset(size.width * 0.02f, size.height * 0.30f),
                )
                drawOval(
                    color = cloud,
                    topLeft = Offset(size.width * 0.44f, size.height * 0.78f),
                    size = Size(size.width * 0.68f, size.width * 0.24f),
                )
                drawOval(
                    color = cloud.copy(alpha = cloud.alpha * 0.8f),
                    topLeft = Offset(size.width * -0.20f, size.height * 0.88f),
                    size = Size(size.width * 0.74f, size.width * 0.26f),
                )
                val arc = sky.copy(alpha = 0.18f)
                drawArc(
                    color = arc,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.12f, size.height * 0.62f),
                    size = Size(size.width * 1.1f, size.width * 1.1f),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            AppSkin.SOLSTICE -> {
                val amber = art.accents[0]
                val apricot = art.lightHero.first()
                val coral = art.lightHero.last()
                val sunCenter = Offset(size.width * 0.88f, size.height * 0.10f)
                drawCircle(
                    color = amber.copy(alpha = if (dark) 0.08f else 0.14f),
                    radius = size.width * 0.44f,
                    center = sunCenter,
                )
                drawCircle(
                    color = apexColor(amber, coral, dark).copy(alpha = 0.10f),
                    radius = size.width * 0.30f,
                    center = sunCenter,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, apexColor(apricot, coral, dark).copy(alpha = 0.08f)),
                        startY = size.height * 0.72f,
                        endY = size.height,
                    ),
                    topLeft = Offset(0f, size.height * 0.70f),
                    size = Size(size.width, size.height * 0.30f),
                )
            }
        }
    }
}

private fun apexColor(light: Color, darkColor: Color, dark: Boolean): Color =
    if (dark) darkColor else light
