package com.paper.thaleia.ui.core

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.domain.CalendarDayDisplay
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.FlowLevel
import com.paper.thaleia.domain.LogCategory
import com.paper.thaleia.domain.LogLabel
import com.paper.thaleia.ui.LocalCategoryOrder
import com.paper.thaleia.ui.codeRes
import com.paper.thaleia.ui.iconRes
import com.paper.thaleia.ui.labelRes
import com.paper.thaleia.ui.phaseColor
import com.paper.thaleia.ui.theme.LocalAppSkin
import com.paper.thaleia.ui.theme.LocalSkin
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun SkinCalendarHeader(
    monthLabel: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthClick: () -> Unit,
    onLegendClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalAppSkin.current
    val infoIcon = LocalSkin.current.icons.info
    val legendLabel = stringResource(R.string.calendar_legend_open)
    val previousLabel = stringResource(R.string.calendar_previous_month)
    val nextLabel = stringResource(R.string.calendar_next_month)
    when (skin) {
        AppSkin.EDITORIAL -> Column(modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onPreviousMonth, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
                    Text("←", style = MaterialTheme.typography.titleMedium)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onMonthClick)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = onLegendClick) {
                    Icon(painterResource(infoIcon), contentDescription = legendLabel)
                }
                TextButton(onClick = onNextMonth, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
                    Text("→", style = MaterialTheme.typography.titleMedium)
                }
            }
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
            )
            androidx.compose.material3.HorizontalDivider(
                modifier = Modifier.padding(top = 2.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }

        AppSkin.BOTANICAL -> Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onPreviousMonth) { Text("‹", style = MaterialTheme.typography.headlineSmall) }
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onMonthClick)
                        .padding(vertical = 8.dp),
                )
                IconButton(onClick = onLegendClick) {
                    Icon(painterResource(infoIcon), contentDescription = legendLabel)
                }
                TextButton(onClick = onNextMonth) { Text("›", style = MaterialTheme.typography.headlineSmall) }
            }
        }

        AppSkin.MINIMALIST -> Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onPreviousMonth) {
                    Text("←", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onMonthClick)
                        .padding(vertical = 12.dp),
                )
                IconButton(onClick = onLegendClick) {
                    Icon(
                        painterResource(infoIcon),
                        contentDescription = legendLabel,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onNextMonth) {
                    Text("→", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        AppSkin.ROSEWATER -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                onClick = onPreviousMonth,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("‹", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onMonthClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onLegendClick, modifier = Modifier.size(44.dp)) {
                Icon(
                    painterResource(infoIcon),
                    contentDescription = legendLabel,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                onClick = onNextMonth,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        AppSkin.AETHER -> Column(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onPreviousMonth, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
                    Text("←", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onMonthClick)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = onLegendClick) {
                    Icon(painterResource(infoIcon), contentDescription = legendLabel)
                }
                TextButton(onClick = onNextMonth, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
                    Text("→", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .width(56.dp)
                    .size(width = 56.dp, height = 2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.secondary,
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0f),
                            ),
                        ),
                    ),
            )
        }

        AppSkin.SOLSTICE -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                onClick = onPreviousMonth,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("‹", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onMonthClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            IconButton(onClick = onLegendClick, modifier = Modifier.size(44.dp)) {
                Icon(
                    painterResource(infoIcon),
                    contentDescription = legendLabel,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                onClick = onNextMonth,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkinCalendarCell(
    date: LocalDate,
    phase: CyclePhase?,
    isToday: Boolean,
    isLogged: Boolean,
    isPredicted: Boolean,
    cycleDayNumber: Int?,
    showCycleDayNumber: Boolean,
    isHighlighted: Boolean,
    isPregnancyDay: Boolean = false,
    inRange: Boolean,
    isSelected: Boolean,
    display: CalendarDayDisplay,
    description: String,
    aspectRatio: Float = 1.2f,
    iconSize: Dp = 10.dp,
    wrapLabels: Boolean = false,
    onClick: () -> Unit,
) {
    val skin = LocalAppSkin.current
    val locale = LocalConfiguration.current.locales[0]
    val visibleCategories = LocalCategoryOrder.current
    val displayedLabels = display.visibleLabels.filter { it.category in visibleCategories }
    val showFlow = display.flow != FlowLevel.NONE && LogCategory.FLOW in visibleCategories
    val shape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(2.dp)
        AppSkin.BOTANICAL -> RoundedCornerShape(18.dp)
        AppSkin.MINIMALIST -> RoundedCornerShape(16.dp)
        AppSkin.ROSEWATER -> CircleShape
        AppSkin.AETHER -> CircleShape
        AppSkin.SOLSTICE -> RoundedCornerShape(14.dp)
    }
    val background = when (skin) {
        AppSkin.EDITORIAL -> when {
            inRange -> MaterialTheme.colorScheme.tertiaryContainer
            isHighlighted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            isPregnancyDay -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            isLogged -> MaterialTheme.colorScheme.primaryContainer
            isPredicted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            phase != null -> phaseColor(phase)
            else -> Color.Transparent
        }
        AppSkin.BOTANICAL -> when {
            inRange -> MaterialTheme.colorScheme.tertiaryContainer
            isHighlighted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            isPregnancyDay -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            isLogged -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
            isPredicted -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
            phase != null -> phaseColor(phase).copy(alpha = 0.7f)
            else -> Color.Transparent
        }
        AppSkin.MINIMALIST -> when {
            inRange -> MaterialTheme.colorScheme.tertiaryContainer
            isHighlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            isPregnancyDay -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            isLogged -> MaterialTheme.colorScheme.primary
            isPredicted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            phase != null -> phaseColor(phase).copy(alpha = 0.55f)
            else -> Color.Transparent
        }
        AppSkin.ROSEWATER -> when {
            inRange -> MaterialTheme.colorScheme.secondaryContainer
            isHighlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            isPregnancyDay -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            isLogged -> MaterialTheme.colorScheme.secondary
            isPredicted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            phase != null -> phaseColor(phase).copy(alpha = 0.9f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        }
        AppSkin.AETHER -> when {
            inRange -> MaterialTheme.colorScheme.tertiaryContainer
            isHighlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
            isPregnancyDay -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            isLogged -> MaterialTheme.colorScheme.secondary
            isPredicted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            phase != null -> phaseColor(phase).copy(alpha = 0.9f)
            else -> Color.Transparent
        }
        AppSkin.SOLSTICE -> when {
            inRange -> MaterialTheme.colorScheme.tertiaryContainer
            isHighlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
            isPregnancyDay -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            isLogged -> MaterialTheme.colorScheme.secondary
            isPredicted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            phase != null -> phaseColor(phase).copy(alpha = 0.9f)
            else -> Color.Transparent
        }
    }
    val emphasis = inRange || isSelected || isToday || isHighlighted
    val borderWidth = when (skin) {
        AppSkin.MINIMALIST, AppSkin.ROSEWATER, AppSkin.AETHER, AppSkin.SOLSTICE -> if (emphasis) 2.dp else 0.dp
        else -> if (emphasis) 2.dp else 0.dp
    }
    val borderColor = when {
        inRange -> MaterialTheme.colorScheme.tertiary
        isSelected || isToday -> MaterialTheme.colorScheme.primary
        isHighlighted -> MaterialTheme.colorScheme.secondary
        else -> Color.Transparent
    }
    val filled = when {
        skin == AppSkin.MINIMALIST && isLogged -> MaterialTheme.colorScheme.onPrimary
        isLogged && (skin == AppSkin.ROSEWATER || skin == AppSkin.AETHER || skin == AppSkin.SOLSTICE) ->
            MaterialTheme.colorScheme.onSecondary
        else -> null
    }
    val dateColor = filled ?: if (isPregnancyDay) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val markerTint = filled ?: MaterialTheme.colorScheme.onSurfaceVariant
    val dateLabel = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    val phaseCode = phase?.let { stringResource(it.codeRes()) }
    val showPhaseCode = phaseCode != null &&
        (skin == AppSkin.EDITORIAL || skin == AppSkin.BOTANICAL || skin == AppSkin.MINIMALIST)
    val circleCell = skin == AppSkin.ROSEWATER || skin == AppSkin.AETHER
    val markerAlignment = if (circleCell) Alignment.TopCenter else Alignment.TopStart
    val markerInset = when (skin) {
        AppSkin.EDITORIAL -> 2.dp
        AppSkin.BOTANICAL -> 8.dp
        AppSkin.MINIMALIST -> 6.dp
        AppSkin.ROSEWATER, AppSkin.AETHER -> 2.dp
        AppSkin.SOLSTICE -> 5.dp
    }
    val phaseCodeEndPadding = when (skin) {
        AppSkin.BOTANICAL, AppSkin.MINIMALIST -> 8.dp
        else -> 3.dp
    }
    val cycleBubbleInset = when (skin) {
        AppSkin.BOTANICAL -> 6.dp
        else -> markerInset
    }
    val cycleBubbleSize = when (skin) {
        AppSkin.BOTANICAL -> 13.dp
        else -> 15.dp
    }

    Box(
        modifier = Modifier
            .padding(2.dp)
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        // Keep the colored shape clipped, but draw number bubbles and markers above it
        // without clipping so round and rounded cells never cut them.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(background)
                .border(borderWidth, borderColor, shape),
        )
        if (showCycleDayNumber && cycleDayNumber != null) {
            Box(
                modifier = Modifier
                    .align(markerAlignment)
                    .padding(top = cycleBubbleInset, start = if (circleCell) 0.dp else cycleBubbleInset)
                    .size(cycleBubbleSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = cycleDayNumber.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 8.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        } else if (isLogged) {
            Box(
                modifier = Modifier
                    .align(markerAlignment)
                    .padding(top = markerInset, start = if (circleCell) 0.dp else markerInset)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (skin == AppSkin.MINIMALIST) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    ),
            )
        } else if (isPredicted) {
            Box(
                modifier = Modifier
                    .align(markerAlignment)
                    .padding(top = markerInset, start = if (circleCell) 0.dp else markerInset)
                    .size(5.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
        if (showPhaseCode) {
            Text(
                text = phaseCode.orEmpty(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (skin == AppSkin.MINIMALIST) 8.sp else 9.sp,
                    lineHeight = 10.sp,
                ),
                color = filled ?: MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = phaseCodeEndPadding),
            )
        }
        Text(
            text = date.dayOfMonth.toString(),
            style = when (skin) {
                AppSkin.EDITORIAL -> MaterialTheme.typography.bodyLarge
                AppSkin.MINIMALIST -> MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                AppSkin.BOTANICAL -> MaterialTheme.typography.bodyMedium
                AppSkin.ROSEWATER -> MaterialTheme.typography.bodyMedium
                AppSkin.AETHER -> MaterialTheme.typography.bodyMedium
                AppSkin.SOLSTICE -> MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (isToday || isLogged || isSelected) FontWeight.Bold else FontWeight.Normal,
            textDecoration = if (skin == AppSkin.EDITORIAL && isToday) TextDecoration.Underline else null,
            color = dateColor,
            modifier = if (wrapLabels) {
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
            } else {
                Modifier.align(Alignment.Center)
            },
        )
        if (showFlow ||
            display.hasNote ||
            display.inFertileWindow ||
            displayedLabels.isNotEmpty() ||
            display.hiddenLabelCount > 0
        ) {
            if (wrapLabels) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(28.dp)
                        .padding(start = 2.dp, end = 2.dp, bottom = 2.dp),
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.Top),
                    ) {
                        CellIndicators(
                            display = display,
                            displayedLabels = displayedLabels,
                            showFlow = showFlow,
                            filled = filled,
                            markerTint = markerTint,
                            dateColor = dateColor,
                            iconSize = iconSize,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 2.dp, end = 2.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CellIndicators(
                        display = display,
                        displayedLabels = displayedLabels,
                        showFlow = showFlow,
                        filled = filled,
                        markerTint = markerTint,
                        dateColor = dateColor,
                        iconSize = iconSize,
                    )
                }
            }
        }
    }
}

@Composable
private fun CellIndicators(
    display: CalendarDayDisplay,
    displayedLabels: List<LogLabel>,
    showFlow: Boolean,
    filled: Color?,
    markerTint: Color,
    dateColor: Color,
    iconSize: Dp,
) {
    if (showFlow) {
        Icon(
            painter = painterResource(display.flow.iconRes()),
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = filled ?: MaterialTheme.colorScheme.primary,
        )
    }
    if (display.hasNote) {
        Icon(
            painter = painterResource(LocalSkin.current.icons.note),
            contentDescription = null,
            modifier = Modifier.size(iconSize * 0.8f),
            tint = markerTint,
        )
    }
    displayedLabels.forEach { label ->
        Icon(
            painter = painterResource(label.iconRes()),
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = markerTint,
        )
    }
    if (display.inFertileWindow) {
        Icon(
            painter = painterResource(LocalSkin.current.icons.fertile),
            contentDescription = null,
            modifier = Modifier.size(iconSize * 0.9f),
            tint = filled ?: MaterialTheme.colorScheme.secondary,
        )
    }
    if (display.hiddenLabelCount > 0) {
        Text(
            text = stringResource(R.string.calendar_day_more_symptoms_short),
            style = MaterialTheme.typography.labelSmall,
            color = dateColor,
            maxLines = 1,
        )
    }
}
