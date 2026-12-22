package com.paper.thaleia.ui.core

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.thaleia.R
import com.paper.thaleia.data.AppSkin
import com.paper.thaleia.domain.CalendarDayDisplay
import com.paper.thaleia.domain.CyclePhase
import com.paper.thaleia.domain.FlowLevel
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
                TextButton(onClick = onPreviousMonth) { Text(previousLabel) }
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onMonthClick)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                )
                IconButton(onClick = onNextMonth) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_drop_down),
                        contentDescription = nextLabel,
                        modifier = Modifier.padding(0.dp),
                    )
                }
                IconButton(onClick = onLegendClick) {
                    Icon(painterResource(infoIcon), contentDescription = legendLabel)
                }
            }
            Text(
                text = stringResource(R.string.calendar_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        AppSkin.BOTANICAL -> Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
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

        AppSkin.MINIMALIST -> Row(
            modifier = modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onPreviousMonth, modifier = Modifier.weight(0.3f)) {
                Text("←", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = monthLabel.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onMonthClick)
                    .padding(vertical = 10.dp),
            )
            IconButton(onClick = onLegendClick) {
                Icon(painterResource(infoIcon), contentDescription = legendLabel, modifier = Modifier.size(20.dp))
            }
            TextButton(onClick = onNextMonth, modifier = Modifier.weight(0.3f)) {
                Text("→", style = MaterialTheme.typography.titleMedium)
            }
        }

        AppSkin.CONTEMPORARY -> Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TextButton(
                onClick = onPreviousMonth,
                modifier = Modifier
                    .border(2.dp, MaterialTheme.colorScheme.onBackground)
                    .background(MaterialTheme.colorScheme.surface),
            ) { Text("←", fontWeight = FontWeight.Black) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(2.dp, MaterialTheme.colorScheme.onBackground)
                    .clickable(onClick = onMonthClick)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            ) {
                val parts = monthLabel.split(" ")
                val monthPart = if (parts.size > 1) parts.dropLast(1).joinToString(" ") else monthLabel
                val yearPart = if (parts.size > 1) parts.last() else ""
                Column {
                    Text(
                        text = monthPart.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    if (yearPart.isNotEmpty()) {
                        Text(
                            text = yearPart,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
            IconButton(
                onClick = onLegendClick,
                modifier = Modifier
                    .size(48.dp)
                    .border(2.dp, MaterialTheme.colorScheme.onBackground)
                    .background(MaterialTheme.colorScheme.tertiary),
            ) {
                Icon(painterResource(infoIcon), contentDescription = legendLabel, modifier = Modifier.size(20.dp))
            }
            TextButton(
                onClick = onNextMonth,
                modifier = Modifier
                    .border(2.dp, MaterialTheme.colorScheme.onBackground)
                    .background(MaterialTheme.colorScheme.surface),
            ) { Text("→", fontWeight = FontWeight.Black) }
        }
    }
}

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
    inRange: Boolean,
    isSelected: Boolean,
    display: CalendarDayDisplay,
    description: String,
    onClick: () -> Unit,
) {
    val skin = LocalAppSkin.current
    val locale = LocalConfiguration.current.locales[0]
    val shape = when (skin) {
        AppSkin.EDITORIAL -> RoundedCornerShape(2.dp)
        AppSkin.BOTANICAL -> RoundedCornerShape(18.dp)
        AppSkin.MINIMALIST -> RoundedCornerShape(0.dp)
        AppSkin.CONTEMPORARY -> RoundedCornerShape(topStart = 0.dp, topEnd = 10.dp, bottomEnd = 0.dp, bottomStart = 10.dp)
    }
    val background = when (skin) {
        AppSkin.EDITORIAL -> when {
            inRange -> MaterialTheme.colorScheme.tertiaryContainer
            isSelected -> MaterialTheme.colorScheme.secondaryContainer
            isHighlighted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            isLogged -> MaterialTheme.colorScheme.primaryContainer
            isPredicted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            phase != null -> phaseColor(phase)
            else -> Color.Transparent
        }
        AppSkin.BOTANICAL -> when {
            inRange -> MaterialTheme.colorScheme.tertiaryContainer
            isSelected -> MaterialTheme.colorScheme.secondaryContainer
            isHighlighted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            isLogged -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
            isPredicted -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
            phase != null -> phaseColor(phase).copy(alpha = 0.7f)
            else -> Color.Transparent
        }
        AppSkin.MINIMALIST -> when {
            inRange -> MaterialTheme.colorScheme.tertiaryContainer
            isSelected -> MaterialTheme.colorScheme.secondaryContainer
            isLogged -> MaterialTheme.colorScheme.onSurface
            isPredicted -> MaterialTheme.colorScheme.surface
            phase != null -> phaseColor(phase).copy(alpha = 0.45f)
            else -> Color.Transparent
        }
        AppSkin.CONTEMPORARY -> when {
            inRange -> MaterialTheme.colorScheme.tertiaryContainer
            isSelected -> MaterialTheme.colorScheme.secondaryContainer
            isHighlighted -> MaterialTheme.colorScheme.secondaryContainer
            isLogged -> MaterialTheme.colorScheme.primaryContainer
            isPredicted -> MaterialTheme.colorScheme.tertiaryContainer
            phase != null -> phaseColor(phase)
            else -> Color.Transparent
        }
    }
    val borderWidth = when (skin) {
        AppSkin.MINIMALIST -> if (inRange || isSelected || isToday || isHighlighted) 2.dp else 1.dp
        AppSkin.CONTEMPORARY -> if (inRange || isSelected || isToday || isHighlighted || isLogged || isPredicted) 2.dp else 1.dp
        else -> if (inRange || isSelected || isToday || isHighlighted) 2.dp else 0.dp
    }
    val borderColor = when {
        inRange -> MaterialTheme.colorScheme.tertiary
        isSelected || isToday -> MaterialTheme.colorScheme.primary
        isHighlighted -> MaterialTheme.colorScheme.secondary
        skin == AppSkin.MINIMALIST -> MaterialTheme.colorScheme.outlineVariant
        skin == AppSkin.CONTEMPORARY -> MaterialTheme.colorScheme.onBackground
        else -> Color.Transparent
    }
    val dateColor = when {
        skin == AppSkin.MINIMALIST && isLogged -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val markerTint = when {
        skin == AppSkin.MINIMALIST && isLogged -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dateLabel = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    val phaseCode = phase?.let { stringResource(it.codeRes()) }

    Box(
        modifier = Modifier
            .padding(if (skin == AppSkin.MINIMALIST) 1.dp else 2.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(background)
            .border(borderWidth, borderColor, shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (showCycleDayNumber && cycleDayNumber != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(2.dp)
                    .size(15.dp)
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
                    .align(Alignment.TopStart)
                    .padding(if (skin == AppSkin.MINIMALIST) 3.dp else 5.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (skin == AppSkin.MINIMALIST) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary),
            )
        } else if (isPredicted) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(if (skin == AppSkin.MINIMALIST) 3.dp else 5.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
        if (phaseCode != null && skin != AppSkin.CONTEMPORARY) {
            Text(
                text = phaseCode,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (skin == AppSkin.MINIMALIST) 8.sp else 9.sp,
                    lineHeight = 10.sp,
                ),
                color = if (skin == AppSkin.MINIMALIST && isLogged) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 3.dp),
            )
        }
        Text(
            text = date.dayOfMonth.toString(),
            style = when (skin) {
                AppSkin.EDITORIAL -> MaterialTheme.typography.bodyLarge
                AppSkin.MINIMALIST -> MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                AppSkin.CONTEMPORARY -> MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black)
                AppSkin.BOTANICAL -> MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (isToday || isLogged) FontWeight.Bold else FontWeight.Normal,
            textDecoration = if (skin == AppSkin.EDITORIAL && isToday) TextDecoration.Underline else null,
            color = dateColor,
            modifier = Modifier.align(Alignment.Center),
        )
        if (display.flow != FlowLevel.NONE ||
            display.hasNote ||
            display.inFertileWindow ||
            display.visibleLabels.isNotEmpty() ||
            display.hiddenLabelCount > 0
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 2.dp, end = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (display.flow != FlowLevel.NONE) {
                    Icon(
                        painter = painterResource(display.flow.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(10.dp),
                        tint = if (skin == AppSkin.MINIMALIST && isLogged) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    )
                }
                if (display.hasNote) {
                    Icon(
                        painter = painterResource(LocalSkin.current.icons.note),
                        contentDescription = null,
                        modifier = Modifier.size(8.dp),
                        tint = markerTint,
                    )
                }
                display.visibleLabels.forEach { label ->
                    Icon(
                        painter = painterResource(label.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(10.dp),
                        tint = markerTint,
                    )
                }
                if (display.inFertileWindow) {
                    Icon(
                        painter = painterResource(LocalSkin.current.icons.fertile),
                        contentDescription = null,
                        modifier = Modifier.size(9.dp),
                        tint = if (skin == AppSkin.MINIMALIST && isLogged) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary,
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
        }
    }
}
